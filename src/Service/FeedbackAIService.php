<?php

namespace App\Service;

use Symfony\Contracts\HttpClient\HttpClientInterface;
use Symfony\Contracts\HttpClient\Exception\ClientExceptionInterface;
use Symfony\Contracts\HttpClient\Exception\ServerExceptionInterface;
use Symfony\Contracts\HttpClient\Exception\TransportExceptionInterface;
use Psr\Log\LoggerInterface;

class FeedbackAIService
{
    private ?LoggerInterface $logger;

    public function __construct(
        private HttpClientInterface $client,
        private string $apiKey,
        LoggerInterface $logger
    ) {
        $this->logger = $logger;
    }

    public function analyzeSentiment(string $text): string
    {
        if (trim($text) === '') {
            return 'neutral';
        }

        $url = 'https://api.openai.com/v1/chat/completions';
        $maxAttempts = 4;
        $attempt = 0;
        $waitSeconds = 1;

        while ($attempt < $maxAttempts) {
            try {
                $response = $this->client->request('POST', $url, [
                    'headers' => [
                        'Authorization' => 'Bearer ' . $this->apiKey,
                        'Content-Type'  => 'application/json',
                    ],
                    'json' => [
                        'model' => 'gpt-4.1-mini',
                        'messages' => [
                            [
                                'role' => 'system',
                                'content' => 'You analyze sentiment. Answer only: positive, neutral, or negative.'
                            ],
                            [
                                'role' => 'user',
                                'content' => $text
                            ],
                        ],
                    ],
                ]);

                // Safely get the body without throwing on 4xx/5xx
                $body = $response->getContent(false);

                // Try to parse JSON; if malformed, fall back
                $data = json_decode($body, true);

                if (!is_array($data) || empty($data['choices'][0]['message']['content'])) {
                    return 'neutral';
                }

                $raw = $data['choices'][0]['message']['content'];
                $normalized = mb_strtolower(trim($raw));

                $this->logger?->debug('FeedbackAIService parsed sentiment', [
                    'input' => $text,
                    'raw' => $raw,
                    'normalized' => $normalized,
                ]);

                // Extract canonical sentiment word if model returned a sentence
                if (preg_match('/\b(positive|neutral|negative)\b/ui', $normalized, $m)) {
                    return $m[1];
                }

                // As a fallback, look for common synonyms in the model output
                if (preg_match('/\b(posi|good|happy|great|amazing|love)\w*\b/ui', $normalized)) {
                    return 'positive';
                }
                if (preg_match('/\b(negat|bad|sad|terrible|awful|disappoint|hate)\w*\b/ui', $normalized)) {
                    return 'negative';
                }

                // Final fallback: simple keyword heuristic directly on the input text
                $textLower = mb_strtolower($text);
                if (preg_match('/\b(amazing|love|great|excellent|wonderful|loved)\w*\b/ui', $textLower)) {
                    $this->logger?->debug('FeedbackAIService heuristic detected positive from input', ['input'=>$text]);
                    return 'positive';
                }
                if (preg_match('/\b(terrible|disappoint|awful|hate|horrible|bad)\w*\b/ui', $textLower)) {
                    $this->logger?->debug('FeedbackAIService heuristic detected negative from input', ['input'=>$text]);
                    return 'negative';
                }

                $this->logger?->debug('FeedbackAIService falling back to neutral', ['input'=>$text]);
                return 'neutral';

            } catch (ClientExceptionInterface $e) {
                // 4xx - likely rate limit or client error
                $attempt++;

                // If rate limited, respect Retry-After header when present
                try {
                    $headers = $e->getResponse() ? $e->getResponse()->getHeaders(false) : [];
                } catch (\Throwable $nested) {
                    $headers = [];
                }

                $retryAfter = $headers['retry-after'][0] ?? null;
                $sleep = is_numeric($retryAfter) ? (float) $retryAfter : $waitSeconds;
                usleep((int) ($sleep * 1_000_000));
                $waitSeconds *= 2;

                // If we've exhausted attempts, return neutral
                if ($attempt >= $maxAttempts) {
                    return 'neutral';
                }

                continue;

            } catch (ServerExceptionInterface|TransportExceptionInterface $e) {
                // Server/transport issue - backoff and retry
                $attempt++;
                usleep((int) ($waitSeconds * 1_000_000));
                $waitSeconds *= 2;

                if ($attempt >= $maxAttempts) {
                    return 'neutral';
                }

                continue;

            } catch (\Throwable $e) {
                // Unexpected error — return safe fallback
                return 'neutral';
            }
        }

        return 'neutral';
    }
}