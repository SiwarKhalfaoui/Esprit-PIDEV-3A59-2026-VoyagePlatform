<?php

namespace App\Service;

use App\Entity\User;
use Symfony\Contracts\HttpClient\HttpClientInterface;
use Psr\Log\LoggerInterface;

/**
 * Génère un court résumé d'un utilisateur via OpenAI (back-office).
 */
class UserSummaryAiService
{
    public function __construct(
        private HttpClientInterface $httpClient,
        private string $apiKey,
        private LoggerInterface $logger
    ) {
    }

    public function getSummary(User $user): ?string
    {
        if ($this->apiKey === '' || $this->apiKey === '0') {
            return null;
        }

        $payload = [
            'model' => 'gpt-4o-mini',
            'messages' => [
                [
                    'role' => 'system',
                    'content' => 'Tu es un assistant. Réponds en une seule phrase courte et professionnelle en français (résumé du profil utilisateur).',
                ],
                [
                    'role' => 'user',
                    'content' => sprintf(
                        "Résume ce profil en une phrase : prénom %s, nom %s, email %s, téléphone %s, rôle(s) %s.",
                        $user->getPrenom() ?? '-',
                        $user->getNom() ?? '-',
                        $user->getEmail() ?? '-',
                        $user->getTel() ?? 'non renseigné',
                        implode(', ', $user->getRoles())
                    ),
                ],
            ],
            'max_tokens' => 80,
        ];

        try {
            $response = $this->httpClient->request('POST', 'https://api.openai.com/v1/chat/completions', [
                'headers' => [
                    'Authorization' => 'Bearer ' . $this->apiKey,
                    'Content-Type' => 'application/json',
                ],
                'json' => $payload,
            ]);
            $data = $response->toArray();
            $content = $data['choices'][0]['message']['content'] ?? null;
            return $content ? trim($content) : null;
        } catch (\Throwable $e) {
            $this->logger->warning('UserSummaryAiService: {msg}', ['msg' => $e->getMessage()]);
            return null;
        }
    }
}
