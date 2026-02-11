<?php

namespace App\Controller\FrontOffice;

use App\Repository\TransportRepository;
use App\Service\WeatherService;
use Symfony\Bundle\FrameworkBundle\Controller\AbstractController;
use Symfony\Component\HttpFoundation\Request;
use Symfony\Component\HttpFoundation\Response;
use Symfony\Component\Routing\Attribute\Route;

/**
 * Front Office Controller - Customer-facing pages
 */
#[Route('/front')]
class FrontOfficeController extends AbstractController
{
    #[Route('/transports', name: 'front_transport_list', methods: ['GET'])]
    public function listTransports(Request $request, TransportRepository $repository): Response
    {
        $type = $request->query->get('type');
        $query = $request->query->get('q');
        $minPrice = $request->query->get('minPrice');
        $maxPrice = $request->query->get('maxPrice');
        
        $transports = $repository->searchTransports(
            query: $query,
            type: $type,
            minPrice: $minPrice ? (float)$minPrice : null,
            maxPrice: $maxPrice ? (float)$maxPrice : null,
            sortBy: 'price',
            order: 'ASC'
        );

        return $this->render('FrontOffice/transports.html.twig', [
            'transports' => $transports,
            'currentType' => $type,
            'currentQuery' => $query,
        ]);
    }

    #[Route('/transports/{id}', name: 'front_transport_detail', methods: ['GET'])]
    public function detailTransport(
        int $id, 
        TransportRepository $repository,
        WeatherService $weatherService
    ): Response {
        $transport = $repository->find($id);
        
        if (!$transport) {
            throw $this->createNotFoundException('Transport non trouvé');
        }

        // Get weather for destination
        $weather = $weatherService->getWeather($transport->getArrivalCity());

        return $this->render('FrontOffice/transport_detail.html.twig', [
            'transport' => $transport,
            'weather' => $weather,
        ]);
    }
}
