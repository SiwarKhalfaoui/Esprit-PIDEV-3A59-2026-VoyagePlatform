<?php

namespace App\Controller\FrontOffice;

use App\Repository\AccommodationRepository;
use App\Repository\AccommodationReservationRepository;
use Symfony\Bundle\FrameworkBundle\Controller\AbstractController;
use Symfony\Component\HttpFoundation\Request;
use Symfony\Component\HttpFoundation\Response;
use Symfony\Component\Routing\Attribute\Route;

#[Route('/accommodation')]
class AccommodationFrontController extends AbstractController
{
    #[Route('/', name: 'front_accommodation_index', methods: ['GET'])]
    public function index(Request $request, AccommodationRepository $accommodationRepository): Response
    {
        $searchQuery = $request->query->get('q');

        if ($searchQuery) {
            $accommodations = $accommodationRepository->findBySearchQuery($searchQuery);
        } else {
            $accommodations = $accommodationRepository->findAll();
        }

        return $this->render('FrontOffice/accommodation/index.html.twig', [
            'accommodations' => $accommodations,
            'search_query'   => $searchQuery,
        ]);
    }

    // ✅ CANONICAL SHOW PAGE (slug) => /accommodation/{slug}
    #[Route('/{slug}', name: 'front_accommodation_show', methods: ['GET'])]
    public function show(
        string $slug,
        AccommodationRepository $accommodationRepository,
        AccommodationReservationRepository $reservationRepository,
        Request $request
    ): Response {
        $accommodation = $accommodationRepository->findOneBy(['slug' => $slug]);

        if (!$accommodation) {
            throw $this->createNotFoundException('Accommodation not found');
        }

        $checkIn  = $request->query->get('check_in');
        $checkOut = $request->query->get('check_out');
        $guests   = (int) $request->query->get('guests', 1);

        $rooms = [];

        if ($checkIn && $checkOut) {
            try {
                $checkInDate  = new \DateTime($checkIn);
                $checkOutDate = new \DateTime($checkOut);

                if ($checkOutDate <= $checkInDate) {
                    $this->addFlash('error', 'Check-out date must be after check-in date.');
                } else {
                    foreach ($accommodation->getRooms() as $room) {
                        if ($room->isAvailable() && $room->getCapacity() >= $guests) {
                            if ($reservationRepository->isRoomAvailable($room->getId(), $checkInDate, $checkOutDate)) {
                                $rooms[] = $room;
                            }
                        }
                    }

                    if (empty($rooms)) {
                        $this->addFlash('warning', 'No rooms available for the selected dates.');
                    }
                }
            } catch (\Exception $e) {
                $this->addFlash('error', 'Invalid date format.');
                $checkIn  = null;
                $checkOut = null;
            }
        } else {
            $rooms = $accommodation->getRooms()->filter(function ($room) {
                return $room->isAvailable();
            })->toArray();
        }

        return $this->render('FrontOffice/accommodation_show.html.twig', [
            'accommodation' => $accommodation,
            'rooms'         => $rooms,
            'amenities'     => $accommodation->getAmenity(),
            'check_in'      => $checkIn,
            'check_out'     => $checkOut,
            'guests'        => $guests,
        ]);
    }
}