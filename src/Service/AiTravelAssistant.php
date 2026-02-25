<?php

namespace App\Service;

use Symfony\Contracts\HttpClient\HttpClientInterface;

class AiTravelAssistant
{
    private string $apiKey;
    private string $apiUrl;
    private string $model;

    public function __construct(
    private HttpClientInterface $httpClient,
    string $openaiApiKey,
    string $openaiModel,
    string $groqBaseUrl = 'https://api.groq.com/openai/v1'
) {
    $this->apiKey = $openaiApiKey;
    $this->model  = $openaiModel ?: 'llama-3.3-70b-versatile';
    $this->apiUrl = rtrim($groqBaseUrl, '/') . '/chat/completions';
}

    /**
     * OpenAI-compatible Chat Completions (Groq)
     */
    public function chat(
        array $messages,
        array $tools = [],
        ?array $forcedTool = null,
        bool $disableTools = false
    ): array {
        $payload = [
            'model'       => $this->model,
            'messages'    => $messages,
            'temperature' => 0.4,
        ];

        // Add tools if provided and not disabled
        if (!empty($tools) && !$disableTools) {
            $payload['tools'] = $tools;
            // helps tool calling reliability
            $payload['tool_choice'] = $forcedTool ?? 'auto';
        }

        // Force specific tool call
        if ($forcedTool !== null && !$disableTools) {
            $payload['tool_choice'] = $forcedTool;
        }

        // If disabled tools: remove tool_choice/tools
        if ($disableTools) {
            unset($payload['tools'], $payload['tool_choice']);
        }

        try {
            $response = $this->httpClient->request('POST', $this->apiUrl, [
                'headers' => [
                    'Content-Type'  => 'application/json',
                    'Authorization' => 'Bearer ' . $this->apiKey,
                ],
                'json'    => $payload,
                'timeout' => 60,
            ]);

            return $response->toArray(false);
        } catch (\Throwable $e) {
            throw new \RuntimeException('AI API Error: ' . $e->getMessage(), 0, $e);
        }
    }
}