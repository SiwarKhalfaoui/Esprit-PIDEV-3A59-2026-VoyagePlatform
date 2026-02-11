<?php

namespace App\Controller\BackOffice;

use App\Entity\Destination;
use App\Entity\Accommodation;
use App\Entity\Room;
use App\Entity\Amenity;
use App\Entity\AccommodationAmenity;

use App\Form\DestinationType;
use App\Form\AccommodationType;
use App\Form\RoomType;
use App\Form\AmenityType;
use App\Form\AccommodationAmenityType;
use App\Form\AccommodationAmenitiesManageType;

use App\Repository\DestinationRepository;
use App\Repository\AccommodationRepository;
use App\Repository\RoomRepository;
use App\Repository\AmenityRepository;
use App\Repository\AccommodationAmenityRepository;

use Doctrine\ORM\EntityManagerInterface;
use Symfony\Bundle\FrameworkBundle\Controller\AbstractController;
use Symfony\Component\HttpFoundation\Request;
use Symfony\Component\HttpFoundation\Response;
use Symfony\Component\Routing\Annotation\Route;

#[Route('/dest')]
class DestinationController extends AbstractController
{
    /* ======================= DESTINATIONS ======================= */

    #[Route('/destinations', name: 'dest_destinations_index')]
    public function destinationsIndex(DestinationRepository $repo): Response
    {
        return $this->render('back_office/destinations/index.html.twig', [
            'destinations' => $repo->findAll(),
        ]);
    }

    #[Route('/destinations/new', name: 'dest_destinations_new')]
    public function destinationsNew(Request $request, EntityManagerInterface $em): Response
    {
        $destination = new Destination();
        $form = $this->createForm(DestinationType::class, $destination);
        $form->handleRequest($request);

        if ($form->isSubmitted() && $form->isValid()) {
            $em->persist($destination);
            $em->flush();

            return $this->redirectToRoute('dest_destinations_index');
        }

        return $this->render('back_office/destinations/new.html.twig', [
            'form' => $form->createView(),
        ]);
    }

    #[Route('/destinations/{id}', name: 'dest_destinations_show')]
    public function destinationsShow(Destination $destination): Response
    {
        return $this->render('back_office/destinations/show.html.twig', [
            'destination' => $destination,
        ]);
    }

    #[Route('/destinations/{id}/edit', name: 'dest_destinations_edit')]
    public function destinationsEdit(Request $request, Destination $destination, EntityManagerInterface $em): Response
    {
        $form = $this->createForm(DestinationType::class, $destination);
        $form->handleRequest($request);

        if ($form->isSubmitted() && $form->isValid()) {
            $em->flush();
            return $this->redirectToRoute('dest_destinations_index');
        }

        return $this->render('back_office/destinations/edit.html.twig', [
            'form' => $form->createView(),
            'destination' => $destination,
        ]);
    }

    #[Route('/destinations/{id}/delete', name: 'dest_destinations_delete', methods: ['POST'])]
    public function destinationsDelete(Request $request, Destination $destination, EntityManagerInterface $em): Response
    {
        if ($this->isCsrfTokenValid('delete'.$destination->getId(), $request->get('_token'))) {
            $em->remove($destination);
            $em->flush();
        }
        return $this->redirectToRoute('dest_destinations_index');
    }

    /* ======================= ACCOMMODATIONS ======================= */

    #[Route('/accommodations', name: 'dest_accommodations_index')]
    public function accommodationsIndex(AccommodationRepository $repo): Response
    {
        return $this->render('back_office/accommodations/index.html.twig', [
            'accommodations' => $repo->findAll(),
        ]);
    }

    #[Route('/accommodations/new', name: 'dest_accommodations_new')]
    public function accommodationsNew(Request $request, EntityManagerInterface $em): Response
    {
        $accommodation = new Accommodation();
        $form = $this->createForm(AccommodationType::class, $accommodation);
        $form->handleRequest($request);

        if ($form->isSubmitted() && $form->isValid()) {
            $em->persist($accommodation);
            $em->flush();

            return $this->redirectToRoute('dest_accommodations_index');
        }

        return $this->render('back_office/accommodations/new.html.twig', [
            'form' => $form->createView(),
        ]);
    }

    #[Route('/accommodations/{id}', name: 'dest_accommodations_show')]
    public function accommodationsShow(Accommodation $accommodation): Response
    {
        return $this->render('back_office/accommodations/show.html.twig', [
            'accommodation' => $accommodation,
        ]);
    }

    #[Route('/accommodations/{id}/edit', name: 'dest_accommodations_edit')]
    public function accommodationsEdit(Request $request, Accommodation $accommodation, EntityManagerInterface $em): Response
    {
        $form = $this->createForm(AccommodationType::class, $accommodation);
        $form->handleRequest($request);

        if ($form->isSubmitted() && $form->isValid()) {
            $em->flush();
            return $this->redirectToRoute('dest_accommodations_index');
        }

        return $this->render('back_office/accommodations/edit.html.twig', [
            'form' => $form->createView(),
            'accommodation' => $accommodation,
        ]);
    }

    #[Route('/accommodations/{id}/delete', name: 'dest_accommodations_delete', methods: ['POST'])]
    public function accommodationsDelete(Request $request, Accommodation $accommodation, EntityManagerInterface $em): Response
    {
        if ($this->isCsrfTokenValid('delete'.$accommodation->getId(), $request->get('_token'))) {
            $em->remove($accommodation);
            $em->flush();
        }
        return $this->redirectToRoute('dest_accommodations_index');
    }

    /**
     * ✅ NEW: Manage amenities for ONE accommodation (checkboxes)
     * URL: /dest/accommodations/{id}/amenities
     */
    #[Route('/accommodations/{id}/amenities', name: 'dest_accommodations_manage_amenities')]
    public function manageAmenities(
        Request $request,
        Accommodation $accommodation,
        AmenityRepository $amenityRepo,
        AccommodationAmenityRepository $aaRepo,
        EntityManagerInterface $em
    ): Response {
        // all amenities (for checkbox list)
        $allAmenities = $amenityRepo->findAll();

        // current selected amenity IDs
        $existingLinks = $aaRepo->findBy(['accommodation' => $accommodation]);
        $selectedAmenities = [];
        foreach ($existingLinks as $link) {
            if ($link->getAmenity()) {
                $selectedAmenities[] = $link->getAmenity();
            }
        }

        // build the form with preselected amenities
        $form = $this->createForm(AccommodationAmenitiesManageType::class, [
            'amenities' => $selectedAmenities,
        ]);
        $form->handleRequest($request);

        if ($form->isSubmitted() && $form->isValid()) {
            /** @var Amenity[] $newSelected */
            $newSelected = $form->get('amenities')->getData() ?? [];

            // convert to id arrays
            $newIds = array_map(fn(Amenity $a) => $a->getId(), $newSelected);
            $oldIds = array_map(fn(AccommodationAmenity $aa) => $aa->getAmenity()->getId(), $existingLinks);

            // 1) remove unchecked
            foreach ($existingLinks as $link) {
                $amenityId = $link->getAmenity()?->getId();
                if ($amenityId && !in_array($amenityId, $newIds, true)) {
                    $em->remove($link);
                }
            }

            // 2) add newly checked
            foreach ($newSelected as $amenity) {
                if (!in_array($amenity->getId(), $oldIds, true)) {
                    $link = new AccommodationAmenity();
                    $link->setAccommodation($accommodation);
                    $link->setAmenity($amenity);
                    $em->persist($link);
                }
            }

            $em->flush();
            $this->addFlash('success', 'Amenities updated successfully.');

            return $this->redirectToRoute('dest_accommodations_show', ['id' => $accommodation->getId()]);
        }

        return $this->render('back_office/accommodations/manage_amenities.html.twig', [
            'accommodation' => $accommodation,
            'form' => $form->createView(),
            'allAmenities' => $allAmenities,
        ]);
    }

    /* ======================= ROOMS ======================= */

    #[Route('/rooms', name: 'dest_rooms_index')]
    public function roomsIndex(RoomRepository $repo): Response
    {
        return $this->render('back_office/rooms/index.html.twig', [
            'rooms' => $repo->findAll(),
        ]);
    }

    #[Route('/rooms/new', name: 'dest_rooms_new')]
    public function roomsNew(Request $request, EntityManagerInterface $em): Response
    {
        $room = new Room();
        $form = $this->createForm(RoomType::class, $room);
        $form->handleRequest($request);

        if ($form->isSubmitted() && $form->isValid()) {
            $em->persist($room);
            $em->flush();
            return $this->redirectToRoute('dest_rooms_index');
        }

        return $this->render('back_office/rooms/new.html.twig', [
            'form' => $form->createView(),
        ]);
    }

    #[Route('/rooms/{id}', name: 'dest_rooms_show')]
    public function roomsShow(Room $room): Response
    {
        return $this->render('back_office/rooms/show.html.twig', [
            'room' => $room,
        ]);
    }

    #[Route('/rooms/{id}/edit', name: 'dest_rooms_edit')]
    public function roomsEdit(Request $request, Room $room, EntityManagerInterface $em): Response
    {
        $form = $this->createForm(RoomType::class, $room);
        $form->handleRequest($request);

        if ($form->isSubmitted() && $form->isValid()) {
            $em->flush();
            return $this->redirectToRoute('dest_rooms_index');
        }

        return $this->render('back_office/rooms/edit.html.twig', [
            'form' => $form->createView(),
            'room' => $room,
        ]);
    }

    #[Route('/rooms/{id}/delete', name: 'dest_rooms_delete', methods: ['POST'])]
    public function roomsDelete(Request $request, Room $room, EntityManagerInterface $em): Response
    {
        if ($this->isCsrfTokenValid('delete'.$room->getId(), $request->get('_token'))) {
            $em->remove($room);
            $em->flush();
        }
        return $this->redirectToRoute('dest_rooms_index');
    }

    /* ======================= AMENITIES ======================= */

    #[Route('/amenities', name: 'dest_amenities_index')]
    public function amenitiesIndex(AmenityRepository $repo): Response
    {
        return $this->render('back_office/amenities/index.html.twig', [
            'amenities' => $repo->findAll(),
        ]);
    }

    #[Route('/amenities/new', name: 'dest_amenities_new')]
    public function amenitiesNew(Request $request, EntityManagerInterface $em): Response
    {
        $amenity = new Amenity();
        $form = $this->createForm(AmenityType::class, $amenity);
        $form->handleRequest($request);

        if ($form->isSubmitted() && $form->isValid()) {
            $em->persist($amenity);
            $em->flush();
            return $this->redirectToRoute('dest_amenities_index');
        }

        return $this->render('back_office/amenities/new.html.twig', [
            'form' => $form->createView(),
        ]);
    }

    #[Route('/amenities/{id}', name: 'dest_amenities_show')]
    public function amenitiesShow(Amenity $amenity): Response
    {
        return $this->render('back_office/amenities/show.html.twig', [
            'amenity' => $amenity,
        ]);
    }

    #[Route('/amenities/{id}/edit', name: 'dest_amenities_edit')]
    public function amenitiesEdit(Request $request, Amenity $amenity, EntityManagerInterface $em): Response
    {
        $form = $this->createForm(AmenityType::class, $amenity);
        $form->handleRequest($request);

        if ($form->isSubmitted() && $form->isValid()) {
            $em->flush();
            return $this->redirectToRoute('dest_amenities_index');
        }

        return $this->render('back_office/amenities/edit.html.twig', [
            'form' => $form->createView(),
            'amenity' => $amenity,
        ]);
    }

    #[Route('/amenities/{id}/delete', name: 'dest_amenities_delete', methods: ['POST'])]
    public function amenitiesDelete(Request $request, Amenity $amenity, EntityManagerInterface $em): Response
    {
        if ($this->isCsrfTokenValid('delete'.$amenity->getId(), $request->get('_token'))) {
            $em->remove($amenity);
            $em->flush();
        }
        return $this->redirectToRoute('dest_amenities_index');
    }

    /* ======================= ACCOMMODATION AMENITIES (OLD CRUD KEEP) ======================= */

    #[Route('/accommodation-amenities', name: 'dest_accommodation_amenities_index')]
    public function accommodationAmenitiesIndex(AccommodationRepository $repo): Response
    {
    return $this->render('back_office/accommodation_amenities/index.html.twig', [
        'accommodations' => $repo->findAll(),
    ]);
    }


    #[Route('/accommodation-amenities/new', name: 'dest_accommodation_amenities_new')]
    public function accommodationAmenitiesNew(Request $request, EntityManagerInterface $em): Response
    {
        $aa = new AccommodationAmenity();
        $form = $this->createForm(AccommodationAmenityType::class, $aa);
        $form->handleRequest($request);

        if ($form->isSubmitted() && $form->isValid()) {
            $em->persist($aa);
            $em->flush();
            return $this->redirectToRoute('dest_accommodation_amenities_index');
        }

        return $this->render('back_office/accommodation_amenities/new.html.twig', [
            'form' => $form->createView(),
        ]);
    }

    #[Route('/accommodation-amenities/{id}', name: 'dest_accommodation_amenities_show')]
    public function accommodationAmenitiesShow(AccommodationAmenity $aa): Response
    {
        return $this->render('back_office/accommodation_amenities/show.html.twig', [
            'accommodation_amenity' => $aa,
        ]);
    }

    #[Route('/accommodation-amenities/{id}/edit', name: 'dest_accommodation_amenities_edit')]
    public function accommodationAmenitiesEdit(Request $request, AccommodationAmenity $aa, EntityManagerInterface $em): Response
    {
        $form = $this->createForm(AccommodationAmenityType::class, $aa);
        $form->handleRequest($request);

        if ($form->isSubmitted() && $form->isValid()) {
            $em->flush();
            return $this->redirectToRoute('dest_accommodation_amenities_index');
        }

        return $this->render('back_office/accommodation_amenities/edit.html.twig', [
            'form' => $form->createView(),
            'accommodation_amenity' => $aa,
        ]);
    }

    #[Route('/accommodation-amenities/{id}/delete', name: 'dest_accommodation_amenities_delete', methods: ['POST'])]
    public function accommodationAmenitiesDelete(Request $request, AccommodationAmenity $aa, EntityManagerInterface $em): Response
    {
        if ($this->isCsrfTokenValid('delete'.$aa->getId(), $request->get('_token'))) {
            $em->remove($aa);
            $em->flush();
        }
        return $this->redirectToRoute('dest_accommodation_amenities_index');
    }
}
