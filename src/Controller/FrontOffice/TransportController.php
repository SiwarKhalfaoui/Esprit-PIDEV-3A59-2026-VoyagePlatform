<?php

namespace App\Controller\FrontOffice;

use App\Entity\Booking;
use App\Entity\Transport;
use App\Form\FrontOffice\BookingType;
use App\Repository\TransportRepository;
use App\Service\WeatherService;
use Symfony\Bundle\FrameworkBundle\Controller\AbstractController;
use Symfony\Component\HttpFoundation\Request;
use Symfony\Component\HttpFoundation\Response;
use Symfony\Component\Routing\Attribute\Route;

#[Route('/transports')]
class TransportController extends AbstractController
{
    /**
     * Main transport search page with advanced filtering
     */
    #[Route('/', name: 'front_transport_list', methods: ['GET'])]
    public function list(Request $request, TransportRepository $transportRepository): Response
    {
        // Get all filter parameters
        $query = $request->query->get('q');
        $type = $request->query->get('type');
        $departureCity = $request->query->get('departure');
        $arrivalCity = $request->query->get('arrival');
        $minPrice = $request->query->get('minPrice');
        $maxPrice = $request->query->get('maxPrice');
        $sortBy = $request->query->get('sort', 'price');
        $order = $request->query->get('order', 'ASC');
        $date = $request->query->get('date');

        // Apply advanced search
        if ($date) {
            // If date is specified, find transports with schedules on that date
            $searchDate = new \DateTime($date);
            $transports = $transportRepository->findByDateRange($searchDate, $searchDate);
        } else {
            // Use advanced search
            $transports = $transportRepository->searchTransports(
                query: $query,
                type: $type,
                minPrice: $minPrice ? (float)$minPrice : null,
                maxPrice: $maxPrice ? (float)$maxPrice : null,
                sortBy: $sortBy,
                order: $order
            );
        }

        // Filter by departure/arrival cities if specified
        if ($departureCity || $arrivalCity) {
            $transports = array_filter($transports, function($transport) use ($departureCity, $arrivalCity) {
                $matchDeparture = !$departureCity || stripos($transport->getDepartureCity(), $departureCity) !== false;
                $matchArrival = !$arrivalCity || stripos($transport->getArrivalCity(), $arrivalCity) !== false;
                return $matchDeparture && $matchArrival;
            });
        }

        // Get unique cities for filter dropdowns
        $allTransports = $transportRepository->findAll();
        $departureCities = array_unique(array_map(fn($t) => $t->getDepartureCity(), $allTransports));
        $arrivalCities = array_unique(array_map(fn($t) => $t->getArrivalCity(), $allTransports));
        sort($departureCities);
        sort($arrivalCities);

        return $this->render('FrontOffice/transport/list.html.twig', [
            'transports' => $transports,
            'currentQuery' => $query,
            'currentType' => $type,
            'currentDeparture' => $departureCity,
            'currentArrival' => $arrivalCity,
            'currentSort' => $sortBy,
            'currentOrder' => $order,
            'minPrice' => $minPrice,
            'maxPrice' => $maxPrice,
            'currentDate' => $date,
            'departureCities' => $departureCities,
            'arrivalCities' => $arrivalCities,
        ]);
    }

    /**
     * Transport detail page with schedules and weather
     */
    #[Route('/{id}', name: 'front_transport_detail', methods: ['GET'])]
public function detail(Transport $transport, WeatherService $weatherService): Response
{
    // Get weather for arrival city
    $weather = $weatherService->getWeather($transport->getArrivalCity());

    // Get available schedules (only scheduled, future dates, and available seats)
    $today = new \DateTime('today');
    $availableSchedules = [];
    
    foreach ($transport->getSchedules() as $schedule) {
        // Convert departure date to DateTime for comparison
        $scheduleDate = \DateTime::createFromInterface($schedule->getDepartureDate());
        $scheduleDate->setTime(0, 0, 0);
        
        // Filter: scheduled status, future date, and available seats
        if ($schedule->getStatus() === 'scheduled' 
            && $scheduleDate >= $today
            && $schedule->getAvailableSeats() > 0) {
            $availableSchedules[] = $schedule;
        }
    }

    // Create booking form
    $booking = new Booking();
    $bookingForm = $this->createForm(BookingType::class, $booking, [
        'include_schedule' => false
    ]);

    return $this->render('FrontOffice/transport/detail.html.twig', [
        'transport' => $transport,
        'weather' => $weather,
        'availableSchedules' => $availableSchedules,
        'bookingForm' => $bookingForm->createView(),
    ]);
}

    /**
     * Search transports by route (departure -> arrival)
     */
    #[Route('/search/route', name: 'front_transport_search_route', methods: ['POST'])]
    public function searchRoute(Request $request, TransportRepository $transportRepository): Response
    {
        $departure = $request->request->get('departure');
        $arrival = $request->request->get('arrival');
        $date = $request->request->get('date');
        $type = $request->request->get('type');

        // Redirect to list with query parameters
        return $this->redirectToRoute('front_transport_list', [
            'departure' => $departure,
            'arrival' => $arrival,
            'date' => $date,
            'type' => $type,
        ]);
    }
}