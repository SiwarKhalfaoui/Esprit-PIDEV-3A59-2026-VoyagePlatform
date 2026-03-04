<?php

namespace App\Controller;

use App\Repository\TripRepository;
use App\Service\AiClient;
use Psr\Log\LoggerInterface;
use Symfony\Bundle\FrameworkBundle\Controller\AbstractController;
use Symfony\Component\HttpFoundation\JsonResponse;
use Symfony\Component\HttpFoundation\Request;
use Symfony\Component\Routing\Attribute\Route;

#[Route('/api/ai')]
class AiController extends AbstractController
{
    public function __construct(
        private AiClient $ai,
        private LoggerInterface $logger
    ) {}

    #[Route('/generate-description', name: 'api_ai_generate_description', methods: ['POST'])]
    public function generateDescription(Request $request): JsonResponse
    {
        $payload = json_decode($request->getContent(), true) ?: [];

        $destination = (string) ($payload['destination'] ?? '');
        $priceTnd    = isset($payload['price']) ? (float) $payload['price'] : null;

        $start = !empty($payload['startDate']) ? new \DateTimeImmutable($payload['startDate']) : null;
        $end   = !empty($payload['endDate'])   ? new \DateTimeImmutable($payload['endDate'])   : null;

        // Simple guards
        if ($destination === '' && !$start && !$end && $priceTnd === null) {
            return $this->json(['ok' => false, 'description' => null, 'error' => 'Missing context'], 400);
        }

        try {
            $desc = $this->ai->generateTripDescription($destination, $start, $end, $priceTnd);

            return $this->json([
                'ok'          => $desc !== null,
                'description' => $desc,
            ]);
        } catch (\Throwable $e) {
            $this->logger->error('AI generateDescription failed', ['error' => $e->getMessage()]);
            return $this->json(['ok' => false, 'description' => null], 500);
        }
    }

    #[Route('/recommend', name: 'api_ai_recommend', methods: ['POST'])]
    public function recommend(Request $request, TripRepository $repo): JsonResponse
    {
        $payload = json_decode($request->getContent(), true) ?: [];
        $ask     = (string) ($payload['ask'] ?? 'Je cherche un voyage.');

        try {
            // Load a bounded set of trips; you can pre-filter by dates/price before asking the model
            $items = $repo->findBy([], ['startDate' => 'ASC'], 50);

            $trips = array_map(static function ($t) {
                return [
                    'id'          => $t->getId(),
                    'destination' => $t->getDestination(),
                    'price'       => $t->getPrice(),
                    'startDate'   => $t->getStartDate()?->format('Y-m-d'),
                    'endDate'     => $t->getEndDate()?->format('Y-m-d'),
                    'description' => $t->getDescription(),
                ];
            }, $items);

            $answer = $this->ai->recommendFromCatalog($trips, $ask);

            return $this->json([
                'ok'     => $answer !== null,
                'answer' => $answer,
            ]);
        } catch (\Throwable $e) {
            $this->logger->error('AI recommend failed', ['error' => $e->getMessage()]);
            return $this->json(['ok' => false, 'answer' => null], 500);
        }
    }
}