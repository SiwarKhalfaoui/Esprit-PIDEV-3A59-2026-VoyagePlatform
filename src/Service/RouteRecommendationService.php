<?php

namespace App\Service;

use App\Repository\TransportRepository;
use OpenAI;

/**
 * AI-powered departure station & route recommender.
 * Uses Groq (free) with llama-3.3-70b model.
 */
class RouteRecommendationService
{
    public function __construct(
        private TransportRepository $transportRepository,
        private string $groqApiKey
    ) {}

    public function recommend(string $userDestination): array
    {
        $allTransports = $this->transportRepository->findAll();

        if (empty($allTransports)) {
            return $this->emptyResult($userDestination);
        }

        $networkData = [];

        foreach ($allTransports as $transport) {
            $networkData[] = [
                'id'       => $transport->getId(),
                'type'     => $transport->getType(),
                'company'  => $transport->getCompanyName(),
                'from'     => $transport->getDepartureCity(),
                'to'       => $transport->getArrivalCity(),
                'price'    => floatval($transport->getPrice()),
                'duration' => $transport->getDurationFormatted(),
                'seats'    => $transport->getAvailableSeats(),
            ];
        }

        if (empty($networkData)) {
            return $this->emptyResult($userDestination);
        }

        $networkJson = json_encode($networkData, JSON_UNESCAPED_UNICODE);

        try {
            // Use Groq's OpenAI-compatible API (100% free)
            $client = OpenAI::factory()
                ->withBaseUri('https://api.groq.com/openai/v1')
                ->withApiKey($this->groqApiKey)
                ->make();

            $response = $client->chat()->create([
                'model'       => 'llama-3.3-70b-versatile',
                'temperature' => 0.2,
                'messages'    => [
                    [
                        'role'    => 'system',
                        'content' =>
                            'You are a transport route planning AI for a travel platform. ' .
                            'You analyze a transport network and recommend optimal routes to reach a destination. ' .
                            'You understand geography (especially Tunisia and France) and can reason about connections. ' .
                            'A "connecting route" means: take transport A from city X to city Y, then transport B from city Y to city Z. ' .
                            'ALWAYS respond with valid JSON only. No markdown, no explanation outside JSON. ' .
                            'Response format: {' .
                            '"recommendedDeparture": "best city to depart from",' .
                            '"directRoutes": [{"transportId": 1, "from": "city", "to": "city", "type": "bus", "company": "name", "price": 50.0, "reason": "explanation"}],' .
                            '"connectingRoutes": [{"leg1": {"transportId": 1, "from": "city", "to": "city", "company": "name", "price": 50.0}, "leg2": {"transportId": 2, "from": "city", "to": "city", "company": "name", "price": 50.0}, "totalPrice": 100.0, "connectionCity": "city", "reason": "explanation"}],' .
                            '"aiAnalysis": "2-3 sentences in French explaining the best option",' .
                            '"alternativeDestinations": ["city1", "city2"],' .
                            '"confidence": "High",' .
                            '"destinationFound": true' .
                            '}'
                    ],
                    [
                        'role'    => 'user',
                        'content' => sprintf(
                            'User wants to reach: "%s"' . "\n\n" .
                            'Available transport network (JSON):' . "\n" . '%s' . "\n\n" .
                            'Instructions: ' .
                            '1) Find direct routes where "to" matches or is near the destination. ' .
                            '2) Find connecting routes: if transport A goes to city X, and transport B goes from city X to destination, that is a valid connection. ' .
                            '3) Recommend the best departure city. ' .
                            '4) If destination not found, suggest closest available cities. ' .
                            'Return ONLY valid JSON, no other text.',
                            $userDestination,
                            $networkJson
                        )
                    ]
                ]
            ]);

            $content = $response->choices[0]->message->content;
            $content = preg_replace('/```json\s*|\s*```/', '', $content);
            $content = trim($content);

            $start = strpos($content, '{');
            $end   = strrpos($content, '}');
            if ($start !== false && $end !== false) {
                $content = substr($content, $start, $end - $start + 1);
            }

            $data = json_decode($content, true);

            if (!$data) {
                return $this->emptyResult($userDestination);
            }

            return [
                'destination'             => $userDestination,
                'directRoutes'            => $data['directRoutes'] ?? [],
                'connectingRoutes'        => $data['connectingRoutes'] ?? [],
                'recommendedDeparture'    => $data['recommendedDeparture'] ?? '',
                'aiAnalysis'              => $data['aiAnalysis'] ?? '',
                'alternativeDestinations' => $data['alternativeDestinations'] ?? [],
                'confidence'              => $data['confidence'] ?? 'Medium',
                'destinationFound'        => $data['destinationFound'] ?? false,
                'networkSize'             => count($networkData),
                'aiPowered'               => true,
            ];

        } catch (\Exception $e) {
            return $this->emptyResult($userDestination);
        }
    }

    private function emptyResult(string $destination): array
    {
        return [
            'destination'             => $destination,
            'directRoutes'            => [],
            'connectingRoutes'        => [],
            'recommendedDeparture'    => '',
            'aiAnalysis'              => 'Aucune correspondance trouvée pour cette destination.',
            'alternativeDestinations' => [],
            'confidence'              => 'Low',
            'destinationFound'        => false,
            'networkSize'             => 0,
            'aiPowered'               => false,
        ];
    }
}