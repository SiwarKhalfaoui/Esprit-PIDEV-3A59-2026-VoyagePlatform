<?php

namespace App\Service;

use Symfony\Contracts\HttpClient\HttpClientInterface;

class ContentModerationService
{
    private string $apiKey;
    private HttpClientInterface $client;

    public function __construct(string $apiKey, HttpClientInterface $client)
    {
        $this->apiKey = $apiKey;
        $this->client = $client;
    }

    public function containsBadContent(string $text): bool
    {
        if (trim($text) === '') {
            return false;
        }

        $url = 'https://api.openai.com/v1/moderations';
        $maxAttempts = 3;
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
                        'model' => 'omni-moderation-latest',
                        'input' => $text,
                    ],
                ]);

                $status = $response->getStatusCode();

                // Handle rate limiting
                if ($status === 429) {
                    $headers = $response->getHeaders(false);
                    $retryAfter = null;
                    if (!empty($headers['retry-after'][0])) {
                        $retryAfter = $headers['retry-after'][0];
                    }

                    $sleep = is_numeric($retryAfter) ? (float) $retryAfter : $waitSeconds;
                    usleep((int) ($sleep * 1_000_000));
                    $waitSeconds *= 2;
                    $attempt++;
                    continue;
                }

                // Retry on server errors
                if ($status >= 500) {
                    usleep((int) ($waitSeconds * 1_000_000));
                    $waitSeconds *= 2;
                    $attempt++;
                    continue;
                }

                $data = $response->toArray();
                $flagged = $data['results'][0]['flagged'] ?? false;

                if ($flagged) {
                    return true;
                }

                // If API says content is clean, run local fallback profanity check
                return $this->profanityFallback($text);

            } catch (\Symfony\Contracts\HttpClient\Exception\TransportExceptionInterface $e) {
                // Network/transport error - backoff and retry
                usleep((int) ($waitSeconds * 1_000_000));
                $waitSeconds *= 2;
                $attempt++;
                continue;
            } catch (\Throwable $e) {
                // Unexpected error - break and fall through to safe default
                break;
            }
        }

        // If we couldn't reach the moderation API after retries, use local fallback.
        return $this->profanityFallback($text);
    }

    private function profanityFallback(string $text): bool
    {
        $textLower = mb_strtolower($text);

        // Basic list — extend as needed
        $badWords = [
            'shit', 'sh*t', 'fuck', 'f**k', 'bitch', 'stupid', 'damn', 'asshole', 'idiot'
        ];

        foreach ($badWords as $word) {
            // Create a tolerant regex: treat '*' as wildcard, allow non-word chars between letters
            $pattern = '/' . str_replace('\*', '.*', preg_quote($word, '/')) . '/ui';

            if (preg_match($pattern, $textLower)) {
                return true;
            }
        }

        return false;
    }

    public function isClean(string $text): bool
    {
        return !$this->containsBadContent($text);
    }
}