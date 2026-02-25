<?php

namespace App\Controller\FrontOffice;

use App\Service\AiTravelAssistant;
use App\Service\TravelSearchService;
use Symfony\Bundle\FrameworkBundle\Controller\AbstractController;
use Symfony\Component\HttpFoundation\JsonResponse;
use Symfony\Component\HttpFoundation\Request;
use Symfony\Component\HttpFoundation\Response;
use Symfony\Component\Routing\Annotation\Route;

class AiChatController extends AbstractController
{
    #[Route('/ai', name: 'front_ai_page', methods: ['GET'])]
    public function page(): Response
    {
        return $this->render('FrontOffice/ai_chat.html.twig');
    }

    #[Route('/ai/debug', name: 'front_ai_debug', methods: ['GET'])]
    public function debug(TravelSearchService $search): JsonResponse
    {
        return $this->json([
            'destinations_all'   => $search->searchDestinations(null, null, 20),
            'accommodations_all' => $search->searchAccommodations(null, null, null, null, 20),
        ]);
    }

    #[Route('/ai/chat', name: 'front_ai_chat', methods: ['POST'])]
    public function chat(
        Request             $request,
        AiTravelAssistant   $ai,
        TravelSearchService $search
    ): JsonResponse {
        try {
            $data = json_decode($request->getContent(), true);
            if (!is_array($data)) $data = [];

            $userMessage  = trim((string)($data['message'] ?? ''));
            $conversation = is_array($data['conversation'] ?? null) ? $data['conversation'] : [];

            if ($userMessage === '') {
                return $this->json([
                    'message' => "Tell me what you're looking for — a country, city, budget, or accommodation type.",
                    'cards'   => [],
                ], 400);
            }

            // ── System prompt: AI only writes text, PHP builds cards ───────
            $system = <<<SYS
You are a friendly travel assistant on a travel booking website.

SCOPE:
- You ONLY help with destinations and accommodations from this website's database.
- If unrelated to travel, respond EXACTLY: OUT_OF_SCOPE

CONVERSATION FLOW:
1. User asks about a country/city → call search_destinations → after getting results, ask if they want accommodations there.
2. User says yes or picks a destination → call search_accommodations.
3. Be warm, short, and conversational.

TOOL RULES:
- ALWAYS call a tool for any travel query before responding.
- search_destinations → country, city, destination queries.
- search_accommodations → hotel, villa, apartment, hostel, price, budget, "yes", "sure", "show me".
- Never skip the tool call. Never invent data.

OUTPUT FORMAT — respond ONLY with this exact JSON, no markdown, no code fences:
{
  "message": "short friendly message (do NOT list the results, PHP will show cards)",
  "followUp": "a short follow-up question or suggestion, or null",
  "toolUsed": "search_destinations OR search_accommodations OR null",
  "hasMore": true or false
}

IMPORTANT: Never include destination or accommodation names/details in your message. Just summarize naturally e.g. "I found 3 destinations in France!" or "Here are some hotels in Tunis!". PHP will display the actual results as cards.
SYS;

            $tools = [
                [
                    'type'     => 'function',
                    'function' => [
                        'name'        => 'search_destinations',
                        'description' => 'Search destinations by name or country.',
                        'parameters'  => [
                            'type'       => 'object',
                            'properties' => [
                                'q'       => ['type' => 'string'],
                                'country' => ['type' => 'string'],
                                'limit'   => ['type' => 'integer', 'default' => 4],
                            ],
                            'required' => [],
                        ],
                    ],
                ],
                [
                    'type'     => 'function',
                    'function' => [
                        'name'        => 'search_accommodations',
                        'description' => 'Search accommodations by type, destination name, or max price.',
                        'parameters'  => [
                            'type'       => 'object',
                            'properties' => [
                                'q'               => ['type' => 'string'],
                                'type'            => ['type' => 'string'],
                                'destinationName' => ['type' => 'string'],
                                'maxPrice'        => ['type' => 'number'],
                                'limit'           => ['type' => 'integer', 'default' => 4],
                            ],
                            'required' => [],
                        ],
                    ],
                ],
            ];

            // ── Heuristic forced tool ──────────────────────────────────────
            $lower = mb_strtolower($userMessage);

            $looksLikeAccommodation =
                str_contains($lower, 'hotel')
                || str_contains($lower, 'hostel')
                || str_contains($lower, 'apartment')
                || str_contains($lower, 'appartement')
                || str_contains($lower, 'villa')
                || str_contains($lower, 'resort')
                || str_contains($lower, 'accommodation')
                || str_contains($lower, 'hébergement')
                || str_contains($lower, 'stay')
                || str_contains($lower, 'sleep')
                || str_contains($lower, 'price')
                || str_contains($lower, 'budget')
                || str_contains($lower, '€')
                || (bool)preg_match('/\b(under|max|moins|cheaper|cheap|yes|oui|yep|sure|of course|show me)\b/u', $lower);

            $looksLikeDestination =
                !$looksLikeAccommodation && (
                    str_contains($lower, 'destination')
                    || str_contains($lower, 'country')
                    || str_contains($lower, 'city')
                    || str_contains($lower, 'visit')
                    || str_contains($lower, 'travel')
                    || str_contains($lower, 'go to')
                    || str_contains($lower, 'trip')
                    || !str_contains(trim($lower), ' ')
                );

            $forcedTool = null;
            if ($looksLikeAccommodation) {
                $forcedTool = ['type' => 'function', 'function' => ['name' => 'search_accommodations']];
            } elseif ($looksLikeDestination) {
                $forcedTool = ['type' => 'function', 'function' => ['name' => 'search_destinations']];
            }

            // ── Build messages with history ────────────────────────────────
            $messages = [['role' => 'system', 'content' => $system]];
            foreach ($conversation as $turn) {
                if (isset($turn['role'], $turn['content'])) {
                    $messages[] = ['role' => $turn['role'], 'content' => (string)$turn['content']];
                }
            }
            $messages[] = ['role' => 'user', 'content' => $userMessage];

            // ── First AI call ──────────────────────────────────────────────
            $resp   = $ai->chat($messages, $tools, $forcedTool, false);
            $choice = $resp['choices'][0]['message'] ?? [];

            if (isset($choice['content']) && trim((string)$choice['content']) === 'OUT_OF_SCOPE') {
                return $this->json([
                    'message'    => "I can only help with destinations and accommodations on this website.",
                    'cards'      => [],
                    'outOfScope' => true,
                ]);
            }

            // ── Tool execution — PHP runs the real DB queries ──────────────
            $toolCalls  = $choice['tool_calls'] ?? [];
            $dbCards    = [];   // real cards from DB
            $toolUsed   = null;
            $totalFound = 0;
            $loops      = 0;

            while (!empty($toolCalls) && $loops < 3) {
                $loops++;
                $messages[] = $choice;

                foreach ($toolCalls as $call) {
                    $fn   = $call['function']['name'] ?? '';
                    $args = json_decode($call['function']['arguments'] ?? '{}', true);
                    if (!is_array($args)) $args = [];

                    $toolResult = [];

                    if ($fn === 'search_destinations') {
                        $toolUsed = 'search_destinations';
                        $q        = $args['q'] ?? null;
                        $country  = $args['country'] ?? null;

                        if (empty($country) && is_string($q) && !str_contains(trim($q), ' ')) {
                            $country = $q;
                            $q       = null;
                        }

                        // Fetch with higher limit to detect "has more"
                        $toolResult = $search->searchDestinations($q, $country, 10);
                        $totalFound = count($toolResult);

                        // Build real cards with URLs — max 4 shown
                        $dbCards = array_map(fn($d) => [
                            'id'          => $d['id'],
                            'name'        => $d['name'],
                            'kind'        => 'destination',
                            'type'        => 'Destination',
                            'description' => $d['description'] ?? null,
                            'country'     => $d['country'],
                            'destination' => null,
                            'price'       => null,
                            'url'         => '/destination/' . $d['id'],
                        ], array_slice($toolResult, 0, 4));

                    } elseif ($fn === 'search_accommodations') {
                        $toolUsed   = 'search_accommodations';
                        $toolResult = $search->searchAccommodations(
                            $args['q']               ?? null,
                            $args['type']            ?? null,
                            $args['destinationName'] ?? null,
                            isset($args['maxPrice']) && is_numeric($args['maxPrice']) ? (float)$args['maxPrice'] : null,
                            10
                        );
                        $totalFound = count($toolResult);

                        $dbCards = array_map(fn($a) => [
                            'id'          => $a['id'],
                            'name'        => $a['name'],
                            'kind'        => 'accommodation',
                            'type'        => $a['type'],
                            'description' => $a['address'] ?? null,
                            'country'     => null,
                            'destination' => $a['destination']['name'] ?? null,
                            'price'       => $a['price'],
                            'url'         => '/accommodation/' . $a['id'],
                        ], array_slice($toolResult, 0, 4));

                    } else {
                        $toolResult = ['error' => 'Unknown tool'];
                    }

                    $messages[] = [
                        'role'         => 'tool',
                        'tool_call_id' => $call['id'],
                        'content'      => json_encode(array_slice($toolResult, 0, 4), JSON_UNESCAPED_UNICODE),
                    ];
                }

                // Second AI call — just get message text + followUp
                $resp   = $ai->chat($messages, [], null, true);
                $choice = $resp['choices'][0]['message'] ?? [];
                $toolCalls = $choice['tool_calls'] ?? [];
            }

            // ── Parse AI text response ─────────────────────────────────────
            $finalContent = trim((string)($choice['content'] ?? ''));
            $finalContent = preg_replace('/^```(?:json)?\s*/i', '', $finalContent);
            $finalContent = preg_replace('/\s*```$/', '', $finalContent);
            $finalContent = trim($finalContent);

            $aiJson  = json_decode($finalContent, true);
            $message = $aiJson['message']  ?? ($finalContent ?: "Here's what I found!");
            $followUp = $aiJson['followUp'] ?? null;
            $hasMore  = $totalFound > 4;

            // ── Build see more URL ─────────────────────────────────────────
            $seeMoreUrl   = null;
            $seeMoreLabel = null;

            if ($hasMore) {
                if ($toolUsed === 'search_destinations') {
                    $seeMoreUrl   = '/destinations';
                    $seeMoreLabel = 'See all destinations →';
                } elseif ($toolUsed === 'search_accommodations') {
                    // Link to destination page if we know which destination
                    if (!empty($dbCards) && isset($dbCards[0]['destination'])) {
                        // find destination id from first card
                        $destName = $dbCards[0]['destination'];
                        $destResults = $search->searchDestinations($destName, null, 1);
                        if (!empty($destResults)) {
                            $seeMoreUrl   = '/destination/' . $destResults[0]['id'];
                            $seeMoreLabel = 'See all accommodations in ' . $destName . ' →';
                        }
                    }
                    if (!$seeMoreUrl) {
                        $seeMoreUrl   = '/destinations';
                        $seeMoreLabel = 'Browse all →';
                    }
                }
            }

            return $this->json([
                'message'      => $message,
                'cards'        => $dbCards,         // ONLY real DB data
                'followUp'     => $followUp,
                'seeMoreUrl'   => $seeMoreUrl,
                'seeMoreLabel' => $seeMoreLabel,
            ]);

        } catch (\Throwable $e) {
            return $this->json([
                'message' => 'Backend error: ' . $e->getMessage(),
                'cards'   => [],
            ], 500);
        }
    }
}