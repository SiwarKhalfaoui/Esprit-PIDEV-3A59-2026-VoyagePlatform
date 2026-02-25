<?php

namespace App\Service;

use Symfony\Contracts\HttpClient\HttpClientInterface;

class AiTravelAssistant
{
    public function __construct(
        private HttpClientInterface $httpClient,
        private string $openaiApiKey,
        private string $openaiModel = 'gpt-4o-mini'
    ) {}

    public function chat(array $messages, array $tools = [], ?array $toolChoice = null, bool $forceJson = false): array
    {
        $payload = [
            'model'       => $this->openaiModel,
            'messages'    => $messages,
            'temperature' => 0.2,
        ];

        if (!empty($tools)) {
            $payload['tools'] = $tools;

            if ($toolChoice !== null) {
                $payload['tool_choice'] = $toolChoice;
            } else {
                $payload['tool_choice'] = 'auto';
            }
        }

        // Only force JSON on calls WITHOUT tools (OpenAI doesn't allow both)
        if ($forceJson && empty($tools)) {
            $payload['response_format'] = ['type' => 'json_object'];
        }

        $res = $this->httpClient->request('POST', 'https://api.groq.com/openai/v1/chat/completions', [
            'headers' => [
                'Authorization' => 'Bearer ' . $this->openaiApiKey,
                'Content-Type'  => 'application/json',
            ],
            'json' => $payload,
        ]);

        $statusCode = $res->getStatusCode();
        $body       = $res->toArray(false); // false = don't throw on error

        // Surface OpenAI errors clearly
        if ($statusCode !== 200) {
            $errorMsg = $body['error']['message'] ?? json_encode($body);
            throw new \RuntimeException('OpenAI API error (HTTP ' . $statusCode . '): ' . $errorMsg);
        }

        return $body;
    }
}