<?php

namespace App\Service;

use App\Entity\User;
use Symfony\Contracts\Cache\CacheInterface;
use Symfony\Contracts\Cache\ItemInterface;
use Symfony\Contracts\HttpClient\HttpClientInterface;

/**
 * Génère un court résumé d'un utilisateur via l'API OpenAI (pour la gestion des utilisateurs).
 * Le résumé est mis en cache 1 h par utilisateur pour limiter les appels API (éviter HTTP 429).
 */
class UserSummaryAiService
{
    private const OPENAI_URL = 'https://api.openai.com/v1/chat/completions';
    private const CACHE_TTL = 3600; // 1 heure

    public function __construct(
        private HttpClientInterface $httpClient,
        private CacheInterface $cache,
        private string $openaiApiKey = '',
    ) {
    }

    /**
     * @return array{summary: ?string, error: ?string}
     */
    public function getSummary(User $user): array
    {
        $key = trim($this->openaiApiKey);
        if ($key === '' || str_starts_with($key, 'your_') || !str_starts_with($key, 'sk-')) {
            return ['summary' => null, 'error' => 'Clé API absente ou invalide (doit commencer par sk-).'];
        }

        $cacheKey = 'user_ai_summary_' . $user->getId();
        try {
            $cached = $this->cache->get($cacheKey, function (ItemInterface $item) use ($user, $key) {
                $item->expiresAfter(self::CACHE_TTL);
                $result = $this->callOpenAi($user, $key);
                if ($result['error'] !== null) {
                    throw new \RuntimeException($result['error']);
                }
                return $result['summary'] ?? '';
            });
            return ['summary' => $cached !== '' ? $cached : null, 'error' => null];
        } catch (\Throwable $e) {
            return ['summary' => null, 'error' => $e->getMessage()];
        }
    }

    /**
     * @return array{summary: ?string, error: ?string}
     */
    private function callOpenAi(User $user, string $key): array
    {
        $prompt = sprintf(
            "En une seule phrase courte (max 15 mots), résume ce profil utilisateur pour un administrateur : %s %s, email %s, rôles : %s. Réponds uniquement par la phrase, sans préambule.",
            $user->getFirstName(),
            $user->getLastName(),
            $user->getEmail(),
            implode(', ', $user->getRoles())
        );

        try {
            $response = $this->httpClient->request('POST', self::OPENAI_URL, [
                'headers' => [
                    'Authorization' => 'Bearer ' . $key,
                    'Content-Type' => 'application/json',
                ],
                'json' => [
                    'model' => 'gpt-3.5-turbo',
                    'messages' => [
                        ['role' => 'user', 'content' => $prompt],
                    ],
                    'max_tokens' => 80,
                ],
                'timeout' => 15,
            ]);

            $data = $response->toArray();
            $content = $data['choices'][0]['message']['content'] ?? null;
            $summary = $content ? trim($content) : null;

            return ['summary' => $summary, 'error' => null];
        } catch (\Throwable $e) {
            $message = $e->getMessage();
            if (method_exists($e, 'getResponse') && $e->getResponse()) {
                $message .= ' (HTTP ' . $e->getResponse()->getStatusCode() . ')';
            }
            return ['summary' => null, 'error' => $message];
        }
    }
}
