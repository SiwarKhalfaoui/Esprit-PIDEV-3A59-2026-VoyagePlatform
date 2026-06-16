<?php

namespace App\Service;

use Symfony\Contracts\HttpClient\HttpClientInterface;
use Psr\Log\LoggerInterface;

/**
 * Client IA unifié (Azure OpenAI ou OpenAI), via Chat Completions.
 */
class AiClient
{
    public function __construct(
        private HttpClientInterface $http,
        private LoggerInterface $logger,
        private string $provider = 'openai',               // lu depuis services.yaml si tu veux, sinon .env
        private ?string $openaiBase = null,
        private ?string $openaiKey = null,
        private ?string $openaiModel = null,
        private ?string $azureEndpoint = null,
        private ?string $azureKey = null,
        private ?string $azureDeployment = null,
        private ?string $azureApiVersion = null,
    ) {}

    public static function fromEnv(HttpClientInterface $http, LoggerInterface $logger): self
    {
        return new self(
            $http,
            $logger,
            $_ENV['AI_PROVIDER'] ?? 'openai',
            $_ENV['OPENAI_BASE'] ?? 'https://api.openai.com/v1',
            $_ENV['OPENAI_API_KEY'] ?? null,
            $_ENV['OPENAI_MODEL'] ?? 'gpt-4o-mini',
            $_ENV['AZURE_OPENAI_ENDPOINT'] ?? null,
            $_ENV['AZURE_OPENAI_API_KEY'] ?? null,
            $_ENV['AZURE_OPENAI_DEPLOYMENT'] ?? null,
            $_ENV['AZURE_OPENAI_API_VERSION'] ?? '2024-08-01-preview'
        );
    }

    /**
     * Appel chat completions simple.
     * @param array<array{role:string, content:string}> $messages
     */
    public function chat(array $messages, float $temperature = 0.7, int $maxTokens = 600): ?string
    {
        try {
            if ($this->provider === 'azure') {
                $url = sprintf(
                    '%s/openai/deployments/%s/chat/completions?api-version=%s',
                    rtrim((string)$this->azureEndpoint, '/'),
                    $this->azureDeployment,
                    $this->azureApiVersion
                );
                $headers = [
                    'Content-Type' => 'application/json',
                    'api-key' => (string)$this->azureKey,
                ];
                $payload = [
                    'messages' => $messages,
                    'temperature' => $temperature,
                    'max_tokens' => $maxTokens,
                ];
            } else {
                // openai
                $url = rtrim((string)$this->openaiBase, '/').'/chat/completions';
                $headers = [
                    'Content-Type' => 'application/json',
                    'Authorization' => 'Bearer '.(string)$this->openaiKey,
                ];
                $payload = [
                    'model' => $this->openaiModel ?? 'gpt-4o-mini',
                    'messages' => $messages,
                    'temperature' => $temperature,
                    'max_tokens' => $maxTokens,
                ];
            }

            $resp = $this->http->request('POST', $url, [
                'headers' => $headers,
                'json' => $payload,
                'timeout' => 20,
                // Décommente en DEV si souci de certificats :
                // 'verify_peer' => false,
            ]);

            if ($resp->getStatusCode() !== 200) {
                $this->logger->warning('AI non-200', ['status' => $resp->getStatusCode(), 'body' => $resp->getContent(false)]);
                return null;
            }
            $data = $resp->toArray(false);

            // OpenAI/Azure renvoient choices[0].message.content
            $content = $data['choices'][0]['message']['content'] ?? null;
            return is_string($content) ? $content : null;
        } catch (\Throwable $e) {
            $this->logger->error('AI error', ['error' => $e->getMessage()]);
            return null;
        }
    }

    /** Génère une description marketing FR courte pour un voyage. */
    public function generateTripDescription(string $destination, ?\DateTimeInterface $start, ?\DateTimeInterface $end, ?float $priceTnd): ?string
    {
        $days = null;
        if ($start && $end) {
            $days = max(1, (int)$end->diff($start)->format('%a'));
        }

        $sys = "Tu es un rédacteur marketing de voyages. Écris en français, ton chaleureux, clair et convaincant.";
        $usr = sprintf(
            "Destination: %s\nDates: %s\nDurée (jours): %s\nBudget (DT): %s\nConsignes: 1 paragraphe, 80-120 mots, sans emojis, sans mentions techniques.",
            $destination ?: 'N/A',
            ($start?->format('Y-m-d')).' → '.($end?->format('Y-m-d')),
            $days ?: 'N/A',
            $priceTnd !== null ? number_format($priceTnd, 2, ',', ' ') : 'N/A'
        );

        return $this->chat([
            ['role' => 'system', 'content' => $sys],
            ['role' => 'user', 'content' => $usr],
        ], 0.8, 280);
    }

    /** Retourne une liste de critères textuels pour filtrer (budget, durée, type). */
    public function recommendFromCatalog(array $trips, string $ask): ?string
    {
        $catalog = json_encode(array_map(function($t) {
            // $t est un tableau normalisé avec les champs utiles (id, destination, price, startDate, endDate, description)
            return $t;
        }, $trips), JSON_UNESCAPED_UNICODE);

        $sys = "Tu es un conseiller voyages. Réponds en français, liste concise avec puces. Propose 3-5 options max.";
        $usr = "Question client: ".$ask."\n\nCatalogue (JSON): ".$catalog."\nConsignes: référence l'id, nomme la destination, mentionne dates et prix, et explique en 1 phrase pourquoi c'est pertinent.";

        return $this->chat([
            ['role' => 'system', 'content' => $sys],
            ['role' => 'user', 'content' => $usr],
        ], 0.7, 500);
    }
}