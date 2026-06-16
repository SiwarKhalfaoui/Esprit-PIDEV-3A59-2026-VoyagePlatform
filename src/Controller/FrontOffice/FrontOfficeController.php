<?php

namespace App\Controller\FrontOffice;

use App\Entity\Booking;
use App\Form\FrontOffice\BookingType;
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
        $departure = $request->query->get('departure');
        $arrival = $request->query->get('arrival');
        $date = $request->query->get('date');
        $sortBy = $request->query->get('sort', 'price');
        $order = $request->query->get('order', 'ASC');
        
        // Search transports
        $transports = $repository->searchTransports(
            query: $query,
            type: $type,
            minPrice: $minPrice ? (float)$minPrice : null,
            maxPrice: $maxPrice ? (float)$maxPrice : null,
            sortBy: $sortBy,
            order: $order
        );

        // Get unique cities for filters
        $allTransports = $repository->findAll();
        $departureCities = array_unique(array_map(fn($t) => $t->getDepartureCity(), $allTransports));
        $arrivalCities = array_unique(array_map(fn($t) => $t->getArrivalCity(), $allTransports));
        sort($departureCities);
        sort($arrivalCities);

        return $this->render('FrontOffice/transports.html.twig', [
            'transports' => $transports,
            'currentType' => $type,
            'currentQuery' => $query,
            'currentDeparture' => $departure,
            'currentArrival' => $arrival,
            'currentDate' => $date,
            'currentSort' => $sortBy,
            'minPrice' => $minPrice,
            'maxPrice' => $maxPrice,
            'departureCities' => $departureCities,
            'arrivalCities' => $arrivalCities,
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

        $now = new \DateTime();
        $availableSchedules = $transport->getSchedules()->filter(function($schedule) use ($now) {
            return $schedule->getStatus() === 'scheduled' 
                && $schedule->getAvailableSeats() > 0
                && $schedule->getDepartureDate() > $now;
        });

        // Create booking form (will be used for each schedule)
        $booking = new Booking();
        $bookingForm = $this->createForm(BookingType::class, $booking, [
            'include_schedule' => false // We pass schedule ID via route
        ]);

        // Get weather for destination
        $weather = $weatherService->getWeather($transport->getArrivalCity());

        return $this->render('FrontOffice/transport/detail.html.twig', [
            'transport' => $transport,
            'availableSchedules' => $availableSchedules, // ✅ FIX: Now passed to template
            'bookingForm' => $bookingForm->createView(),
            'weather' => $weather,
        ]);
    }
}
