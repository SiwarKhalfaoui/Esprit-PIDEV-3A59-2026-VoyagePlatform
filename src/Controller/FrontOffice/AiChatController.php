<?php

namespace App\Controller\FrontOffice;

use App\Repository\AccommodationReservationRepository;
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
        Request $request,
        AiTravelAssistant $ai,
        TravelSearchService $search,
        AccommodationReservationRepository $reservationRepo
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

            // ── System prompt ───────────────────────────────────────────────
            $system = <<<SYS
You are a friendly travel assistant on a travel booking website.

SCOPE:
- You ONLY help with destinations, accommodations, and room availability from this website's database.
- If unrelated to travel, respond EXACTLY: OUT_OF_SCOPE

RULES:
- Use tools when available.
- If tools are not used, do not invent data.

OUTPUT FORMAT — respond ONLY with JSON, no markdown, no code fences:
{
  "message": "short friendly message (do NOT list results; cards will show them)",
  "followUp": "a short follow-up question or suggestion, or null"
}
SYS;

            // ── Tools (OpenAI format) ─────────────────────────────────────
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
                [
                    'type'     => 'function',
                    'function' => [
                        'name'        => 'check_room_availability',
                        'description' => 'Check room availability for specific dates at an accommodation.',
                        'parameters'  => [
                            'type'       => 'object',
                            'properties' => [
                                'accommodationName' => ['type' => 'string'],
                                'checkIn'  => ['type' => 'string', 'description' => 'YYYY-MM-DD'],
                                'checkOut' => ['type' => 'string', 'description' => 'YYYY-MM-DD'],
                                'guests'   => ['type' => 'integer', 'default' => 1],
                            ],
                            'required' => ['accommodationName', 'checkIn', 'checkOut'],
                        ],
                    ],
                ],
            ];

            // ── Heuristic intent detection (for fallback + optional forcing) ──
            $lower = mb_strtolower($userMessage);

            $looksLikeAvailability =
                str_contains($lower, 'available')
                || str_contains($lower, 'availability')
                || str_contains($lower, 'book')
                || str_contains($lower, 'reserve')
                || str_contains($lower, 'check availability')
                || (bool)preg_match('/\d{4}-\d{2}-\d{2}/', $userMessage);

            // ✅ FIX: treat "accomodation" typo + "any type" + "where to stay" as accommodations
            $looksLikeAccommodation =
                !$looksLikeAvailability && (
                    str_contains($lower, 'hotel')
                    || str_contains($lower, 'hostel')
                    || str_contains($lower, 'apartment')
                    || str_contains($lower, 'appartement')
                    || str_contains($lower, 'villa')
                    || str_contains($lower, 'resort')
                    || str_contains($lower, 'stay')
                    || str_contains($lower, 'sleep')
                    || str_contains($lower, 'price')
                    || str_contains($lower, 'budget')
                    || str_contains($lower, '€')
                    || str_contains($lower, 'accommodation')
                    || str_contains($lower, 'accomodation')
                    || str_contains($lower, 'accommodations')
                    || str_contains($lower, 'hebergement')
                    || str_contains($lower, 'hébergement')
                    || str_contains($lower, 'place to stay')
                    || str_contains($lower, 'where to stay')
                    || (bool)preg_match('/\b(any type|any|whatever)\b/u', $lower)
                    || (bool)preg_match('/\b(under|max|moins|cheaper|cheap|yes|oui|yep|sure|show me)\b/u', $lower)
                );

            // ✅ FIX: block generic accommodation words from being interpreted as a destination
            $blockedAsDestination = (bool)preg_match(
                '/\b(accommodation|accomodation|accommodations|hotel|hostel|apartment|villa|resort|stay|sleep|any type|any|price|budget|available|availability|book|reserve)\b/u',
                $lower
            );

            $looksLikeDestination =
                !$looksLikeAccommodation && !$looksLikeAvailability && !$blockedAsDestination && (
                    str_contains($lower, 'destination')
                    || str_contains($lower, 'country')
                    || str_contains($lower, 'city')
                    || str_contains($lower, 'visit')
                    || str_contains($lower, 'travel')
                    || str_contains($lower, 'go to')
                    || str_contains($lower, 'trip')
                    // only if it looks like a place name and is short
                    || (mb_strlen($userMessage) <= 35 && (bool)preg_match('/^[\p{L}\s\-]{2,35}$/u', $userMessage))
                );

            // Optional force tool
            $forcedTool = null;
            if ($looksLikeAvailability) {
                $forcedTool = ['type' => 'function', 'function' => ['name' => 'check_room_availability']];
            } elseif ($looksLikeAccommodation) {
                $forcedTool = ['type' => 'function', 'function' => ['name' => 'search_accommodations']];
            } elseif ($looksLikeDestination) {
                $forcedTool = ['type' => 'function', 'function' => ['name' => 'search_destinations']];
            }

            // ── Build messages with history ────────────────────────────────
            $messages = [['role' => 'system', 'content' => $system]];
            foreach (array_slice($conversation, -10) as $turn) {
                if (isset($turn['role'], $turn['content']) && in_array($turn['role'], ['user', 'assistant'], true)) {
                    $messages[] = ['role' => $turn['role'], 'content' => (string)$turn['content']];
                }
            }
            $messages[] = ['role' => 'user', 'content' => $userMessage];

            // ── First AI call ──────────────────────────────────────────────
            $resp   = $ai->chat($messages, $tools, $forcedTool, false);
            $choice = $resp['choices'][0]['message'] ?? [];
            $content = trim((string)($choice['content'] ?? ''));

            if ($content === 'OUT_OF_SCOPE') {
                return $this->json([
                    'message'    => "I can only help with destinations and accommodations on this website.",
                    'cards'      => [],
                    'outOfScope' => true,
                ]);
            }

            $toolCalls  = is_array($choice['tool_calls'] ?? null) ? $choice['tool_calls'] : [];
            $dbCards    = [];
            $toolUsed   = null;
            $totalFound = 0;

            // ───────────────────────────────────────────────────────────────
            // ✅ FALLBACK: If model didn't tool-call, DO THE DB SEARCH OURSELVES
            // ───────────────────────────────────────────────────────────────
            if (empty($toolCalls)) {

                if ($looksLikeAvailability) {
                    preg_match_all('/\d{4}-\d{2}-\d{2}/', $userMessage, $m);
                    $dates = $m[0];
                    

                    $checkIn  = $dates[0] ?? null;
                    $checkOut = $dates[1] ?? null;

                    $accNameGuess = trim(preg_replace('/\d{4}-\d{2}-\d{2}/', '', $userMessage));

                    if (!$checkIn || !$checkOut || $accNameGuess === '') {
                        return $this->json([
                            'message' => "To check availability, tell me the accommodation name + dates like 2026-03-15 to 2026-03-20.",
                            'cards'   => [],
                            'followUp' => null,
                        ]);
                    }

                    $toolUsed = 'check_room_availability';
                    $accommodations = $search->searchAccommodations($accNameGuess, null, null, null, 1);

                    if (empty($accommodations)) {
                        return $this->json([
                            'message' => "I couldn't find that accommodation in our database. Try a different name.",
                            'cards'   => [],
                            'followUp' => null,
                        ]);
                    }

                    $accommodation = $accommodations[0];
                    $availableRooms = [];

                    $checkInDate  = new \DateTime($checkIn);
                    $checkOutDate = new \DateTime($checkOut);
                    $guests = 1;

                    foreach ($accommodation['rooms'] ?? [] as $room) {
                        if (($room['isAvailable'] ?? false) && ($room['capacity'] ?? 0) >= $guests) {
                            if ($reservationRepo->isRoomAvailable($room['id'], $checkInDate, $checkOutDate)) {
                                $nights = $checkInDate->diff($checkOutDate)->days;
                                $totalPrice = $nights * (float)$room['price'];

                                $availableRooms[] = [
                                    'roomNumber' => $room['roomnumber'],
                                    'capacity'   => $room['capacity'],
                                    'totalPrice' => $totalPrice,
                                    'nights'     => $nights,
                                ];
                            }
                        }
                    }

                    $totalFound = count($availableRooms);

                    $dbCards = array_map(fn($room) => [
                        'id'          => $accommodation['id'],
                        'name'        => $accommodation['name'] . ' - Room ' . $room['roomNumber'],
                        'kind'        => 'room',
                        'type'        => 'Room (' . $room['capacity'] . ' guests)',
                        'description' => $room['nights'] . ' nights',
                        'country'     => null,
                        'destination' => $accommodation['destination']['name'] ?? null,
                        'price'       => $room['totalPrice'],
                        'slug'        => $accommodation['slug'] ?? null,
                        'checkIn'     => $checkIn,
                        'checkOut'    => $checkOut,
                        'guests'      => $guests,
                    ], array_slice($availableRooms, 0, 4));

                    $message = $totalFound > 0 ? "I found available rooms for those dates." : "No rooms available for those dates.";
                    return $this->json([
                        'message'      => $message,
                        'cards'        => $dbCards,
                        'followUp'     => null,
                        'seeMoreUrl'   => null,
                        'seeMoreLabel' => null,
                    ]);
                }

                if ($looksLikeAccommodation) {
                    $toolUsed = 'search_accommodations';

                    // ✅ Smart "in <place>" extraction to target destinationName
                    $destinationName = null;
                    if (preg_match('/\b(in|à|a)\s+([\p{L}\s\-]{2,60})$/iu', $userMessage, $mm)) {
                        $destinationName = trim($mm[2]);
                    }

                    $toolResult = $search->searchAccommodations(
                        $userMessage,
                        null,
                        $destinationName,
                        null,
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
                        'slug'        => $a['slug'] ?? null,
                    ], array_slice($toolResult, 0, 4));

                    $message = $totalFound > 0 ? "Here are some accommodations I found." : "I couldn’t find matching accommodations.";
                    return $this->json([
                        'message'      => $message,
                        'cards'        => $dbCards,
                        'followUp'     => $totalFound > 0 ? "Want to check dates for any of these? Send: HotelName 2026-03-15 2026-03-20" : "Try a city/country like: hotel in Tunis, villa in Sidi Bou Said…",
                        'seeMoreUrl'   => null,
                        'seeMoreLabel' => null,
                    ]);
                }

                // default destination fallback
                $toolUsed = 'search_destinations';
                $toolResult = $search->searchDestinations($userMessage, null, 10);
                $totalFound = count($toolResult);

                $dbCards = array_map(fn($d) => [
                    'id'          => $d['id'],
                    'name'        => $d['name'],
                    'kind'        => 'destination',
                    'type'        => 'Destination',
                    'description' => $d['description'] ?? null,
                    'country'     => $d['country'],
                    'destination' => null,
                    'price'       => null,
                    'slug'        => $d['slug'] ?? null,
                ], array_slice($toolResult, 0, 4));

                $message = $totalFound > 0 ? "I found destinations that match your request." : "I couldn’t find a matching destination.";
                return $this->json([
                    'message'      => $message,
                    'cards'        => $dbCards,
                    'followUp'     => $totalFound > 0 ? "Do you want accommodations there?" : "Try another country/city.",
                    'seeMoreUrl'   => $totalFound > 4 ? '/destinations' : null,
                    'seeMoreLabel' => $totalFound > 4 ? 'See all destinations →' : null,
                ]);
            }

            // ── Tool execution (when tool_calls exist) ─────────────────────
            $messagesForTools = $messages;
            $messagesForTools[] = $choice;

            $loops = 0;
            while (!empty($toolCalls) && $loops < 3) {
                $loops++;

                foreach ($toolCalls as $call) {
                    $fn = $call['function']['name'] ?? '';
                    $args = json_decode($call['function']['arguments'] ?? '{}', true);
                    if (!is_array($args)) $args = [];

                    $toolResult = [];

                    if ($fn === 'search_destinations') {
                        $toolUsed = 'search_destinations';
                        $q = $args['q'] ?? null;
                        $country = $args['country'] ?? null;

                        if (empty($country) && is_string($q) && !str_contains(trim($q), ' ')) {
                            $country = $q;
                            $q = null;
                        }

                        $toolResult = $search->searchDestinations($q, $country, 10);
                        $totalFound = count($toolResult);

                        $dbCards = array_map(fn($d) => [
                            'id'          => $d['id'],
                            'name'        => $d['name'],
                            'kind'        => 'destination',
                            'type'        => 'Destination',
                            'description' => $d['description'] ?? null,
                            'country'     => $d['country'],
                            'destination' => null,
                            'price'       => null,
                            'slug'        => $d['slug'] ?? null,
                        ], array_slice($toolResult, 0, 4));

                    } elseif ($fn === 'search_accommodations') {
                        $toolUsed = 'search_accommodations';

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
                            'slug'        => $a['slug'] ?? null,
                        ], array_slice($toolResult, 0, 4));

                    } elseif ($fn === 'check_room_availability') {
                        $toolUsed = 'check_room_availability';

                        $accommodationName = $args['accommodationName'] ?? null;
                        $checkIn  = $args['checkIn'] ?? null;
                        $checkOut = $args['checkOut'] ?? null;
                        $guests   = isset($args['guests']) ? (int)$args['guests'] : 1;

                        if (!$accommodationName || !$checkIn || !$checkOut) {
                            $toolResult = ['error' => 'Missing required parameters'];
                        } else {
                            $checkInDate  = new \DateTime($checkIn);
                            $checkOutDate = new \DateTime($checkOut);

                            $accommodations = $search->searchAccommodations($accommodationName, null, null, null, 1);

                            if (empty($accommodations)) {
                                $toolResult = ['error' => 'Accommodation not found'];
                            } else {
                                $accommodation = $accommodations[0];
                                $availableRooms = [];

                                foreach ($accommodation['rooms'] ?? [] as $room) {
                                    if (($room['isAvailable'] ?? false) && ($room['capacity'] ?? 0) >= $guests) {
                                        if ($reservationRepo->isRoomAvailable($room['id'], $checkInDate, $checkOutDate)) {
                                            $nights = $checkInDate->diff($checkOutDate)->days;
                                            $totalPrice = $nights * (float)$room['price'];

                                            $availableRooms[] = [
                                                'roomNumber' => $room['roomnumber'],
                                                'capacity'   => $room['capacity'],
                                                'totalPrice' => $totalPrice,
                                                'nights'     => $nights,
                                            ];
                                        }
                                    }
                                }

                                $toolResult = [
                                    'accommodationName' => $accommodation['name'],
                                    'checkIn' => $checkIn,
                                    'checkOut' => $checkOut,
                                    'guests' => $guests,
                                    'availableRooms' => $availableRooms,
                                    'totalAvailable' => count($availableRooms),
                                ];

                                $totalFound = count($availableRooms);

                                $dbCards = array_map(fn($room) => [
                                    'id'          => $accommodation['id'],
                                    'name'        => $accommodation['name'] . ' - Room ' . $room['roomNumber'],
                                    'kind'        => 'room',
                                    'type'        => 'Room (' . $room['capacity'] . ' guests)',
                                    'description' => $room['nights'] . ' nights',
                                    'country'     => null,
                                    'destination' => $accommodation['destination']['name'] ?? null,
                                    'price'       => $room['totalPrice'],
                                    'slug'        => $accommodation['slug'] ?? null,
                                    'checkIn'     => $checkIn,
                                    'checkOut'    => $checkOut,
                                    'guests'      => $guests,
                                ], array_slice($availableRooms, 0, 4));
                            }
                        }

                    } else {
                        $toolResult = ['error' => 'Unknown tool'];
                    }

                    $messagesForTools[] = [
                        'role'         => 'tool',
                        'tool_call_id' => $call['id'] ?? '',
                        'content'      => json_encode($toolResult, JSON_UNESCAPED_UNICODE),
                    ];
                }

                // Ask AI for final summary text (tools disabled)
                $resp2 = $ai->chat($messagesForTools, [], null, true);
                $choice2 = $resp2['choices'][0]['message'] ?? [];
                $toolCalls = is_array($choice2['tool_calls'] ?? null) ? $choice2['tool_calls'] : [];
                $choice = $choice2;

                if (!empty($toolCalls)) {
                    $messagesForTools[] = $choice;
                }
            }

            // ── Parse final AI JSON safely ─────────────────────────────────
            $finalContent = trim((string)($choice['content'] ?? ''));
            $finalContent = preg_replace('/^```(?:json)?\s*/i', '', $finalContent);
            $finalContent = preg_replace('/\s*```$/', '', $finalContent);
            $finalContent = trim($finalContent);

            $aiJson = json_decode($finalContent, true);
            $message = is_array($aiJson) && isset($aiJson['message']) ? (string)$aiJson['message'] : ($finalContent ?: "Here's what I found!");
            $followUp = is_array($aiJson) ? ($aiJson['followUp'] ?? null) : null;

            $hasMore = $totalFound > 4;
            $seeMoreUrl = null;
            $seeMoreLabel = null;

            if ($hasMore) {
                if ($toolUsed === 'search_destinations') {
                    $seeMoreUrl = '/destinations';
                    $seeMoreLabel = 'See all destinations →';
                } elseif ($toolUsed === 'search_accommodations') {
                    if (!empty($dbCards) && isset($dbCards[0]['destination'])) {
                        $destName = $dbCards[0]['destination'];
                        $destResults = $search->searchDestinations($destName, null, 1);
                        if (!empty($destResults) && isset($destResults[0]['slug'])) {
                            $seeMoreUrl = '/destination/' . $destResults[0]['slug'];
                            $seeMoreLabel = 'See all accommodations in ' . $destName . ' →';
                        }
                    }
                    if (!$seeMoreUrl) {
                        $seeMoreUrl = '/destinations';
                        $seeMoreLabel = 'Browse all →';
                    }
                } elseif ($toolUsed === 'check_room_availability' && !empty($dbCards)) {
                    $firstCard = $dbCards[0];
                    if (isset($firstCard['slug'], $firstCard['checkIn'], $firstCard['checkOut'], $firstCard['guests'])) {
                        $seeMoreUrl = '/accommodation/' . $firstCard['slug'] .
                            '?check_in=' . $firstCard['checkIn'] .
                            '&check_out=' . $firstCard['checkOut'] .
                            '&guests=' . $firstCard['guests'];
                        $seeMoreLabel = 'View accommodation details →';
                    }
                }
            }

            return $this->json([
                'message'      => $message,
                'cards'        => $dbCards,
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