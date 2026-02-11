<?php

namespace App\Controller\FrontOffice;

use App\Entity\Destination;
use App\Entity\Accommodation;
use App\Repository\DestinationRepository;
use App\Repository\AccommodationRepository;
use App\Repository\RoomRepository;

use Symfony\Bundle\FrameworkBundle\Controller\AbstractController;
use Symfony\Component\HttpFoundation\Response;
use Symfony\Component\Routing\Annotation\Route;

#[Route('/')]
class FrontDestinationController extends AbstractController
{
    /* ==========================================
       1️⃣ SHOW ALL DESTINATIONS
       URL: /destinations
    ========================================== */
    #[Route('/destinations', name: 'front_destinations')]
    public function destinations(DestinationRepository $destinationRepository): Response
    {
        return $this->render('FrontOffice/destinations.html.twig', [
            'destinations' => $destinationRepository->findAll(),
        ]);
    }

    /* ==========================================
       2️⃣ SHOW ONE DESTINATION + ITS ACCOMMODATIONS
       URL: /destination/{id}
    ========================================== */
    #[Route('/destination/{id}', name: 'front_destination_show')]
    public function showDestination(
        Destination $destination,
        AccommodationRepository $accommodationRepository
    ): Response {

        $accommodations = $accommodationRepository->findBy([
            'destination' => $destination
        ]);

        return $this->render('front_office/destinations/show.html.twig', [
            'destination' => $destination,
            'accommodations' => $accommodations,
        ]);
    }

    /* ==========================================
       3️⃣ SHOW ONE ACCOMMODATION
          - Description
          - Available Rooms
          - Amenities
       URL: /accommodation/{id}
    ========================================== */
    #[Route('/accommodation/{id}', name: 'front_accommodation_show')]
    public function showAccommodation(
        Accommodation $accommodation,
        RoomRepository $roomRepository
    ): Response {

        $availableRooms = $roomRepository->findBy([
            'accommodation' => $accommodation,
            'isAvailable' => true
        ]);

        return $this->render('front_office/accommodations/show.html.twig', [
            'accommodation' => $accommodation,
            'rooms' => $availableRooms,
            'amenities' => $accommodation->getAmenity(), // AccommodationAmenity relation
        ]);
    }
}
