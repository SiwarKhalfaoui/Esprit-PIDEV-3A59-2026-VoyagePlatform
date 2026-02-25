<?php

namespace App\Controller\FrontOffice;

use App\Repository\DestinationRepository;
use App\Repository\AccommodationRepository;
use App\Repository\RoomRepository;
use Symfony\Bundle\FrameworkBundle\Controller\AbstractController;
use Symfony\Component\HttpFoundation\JsonResponse;
use Symfony\Component\HttpFoundation\Request;
use Symfony\Component\HttpFoundation\Response;
use Symfony\Component\Routing\Annotation\Route;

#[Route('/')]
class FrontDestinationController extends AbstractController
{
    #[Route('/destinations', name: 'front_destinations')]
    public function destinations(DestinationRepository $destinationRepository): Response
    {
        return $this->render('FrontOffice/destinations.html.twig', [
            'destinations' => $destinationRepository->findAll(),
        ]);
    }

    #[Route('/destination/{slug}', name: 'front_destination_show', methods: ['GET'])]
    public function showDestination(
        string $slug,
        DestinationRepository $destinationRepository,
        AccommodationRepository $accommodationRepository
    ): Response {
        $destination = $destinationRepository->findOneBy(['slug' => $slug]);

        if (!$destination) {
            throw $this->createNotFoundException('Destination not found');
        }

        $accommodations = $accommodationRepository->findBy(['destination' => $destination]);

        return $this->render('FrontOffice/destination_show.html.twig', [
            'destination' => $destination,
            'accommodations' => $accommodations,
        ]);
    }

    #[Route('/stay/{slug}', name: 'front_accommodation_show_alt', methods: ['GET', 'POST'])]
    public function showAccommodationAlt(
        string $slug,
        AccommodationRepository $accommodationRepository,
        RoomRepository $roomRepository
    ): Response {
        $accommodation = $accommodationRepository->findOneBy(['slug' => $slug]);

        if (!$accommodation) {
            throw $this->createNotFoundException('Accommodation not found');
        }

        $availableRooms = $roomRepository->findBy([
            'accommodation' => $accommodation,
            'isAvailable' => true
        ]);

        return $this->render('FrontOffice/accommodation_show.html.twig', [
            'accommodation' => $accommodation,
            'rooms' => $availableRooms,
            'amenities' => $accommodation->getAmenity(),
        ]);
    }

    /**
     * ✅ AJAX DESTINATION SEARCH (PAGINATED)
     * GET /ajax/destinations/search?q=par&page=1&limit=12
     *
     * returns:
     * {
     *   destinations: [...],
     *   pagination: { page, limit, total, totalPages }
     * }
     */
    #[Route('/ajax/destinations/search', name: 'front_ajax_destinations_search', methods: ['GET'])]
    public function ajaxSearchDestinations(
        Request $request,
        DestinationRepository $destinationRepository
    ): JsonResponse {
        $query = trim((string) $request->query->get('q', ''));
        $page  = max(1, (int) $request->query->get('page', 1));
        $limit = (int) $request->query->get('limit', 12);
        $limit = max(1, min(50, $limit));

        if ($query === '') {
            return $this->json([
                'destinations' => [],
                'pagination' => [
                    'page' => 1,
                    'limit' => $limit,
                    'total' => 0,
                    'totalPages' => 1,
                ],
            ]);
        }

        $q = '%' . mb_strtolower($query) . '%';

        // ✅ 1) COUNT query (NO limit/offset)
        $countQb = $destinationRepository->createQueryBuilder('d')
            ->select('COUNT(d.id)')
            ->where('LOWER(d.name) LIKE :q OR LOWER(d.country) LIKE :q')
            ->setParameter('q', $q);

        $total = (int) $countQb->getQuery()->getSingleScalarResult();
        $totalPages = (int) max(1, ceil($total / $limit));

        // clamp page
        if ($page > $totalPages) {
            $page = $totalPages;
        }

        // ✅ 2) Results query (WITH limit/offset)
        $qb = $destinationRepository->createQueryBuilder('d')
            ->where('LOWER(d.name) LIKE :q OR LOWER(d.country) LIKE :q')
            ->setParameter('q', $q)
            ->orderBy('d.name', 'ASC')
            ->setFirstResult(($page - 1) * $limit)
            ->setMaxResults($limit);

        $destinations = $qb->getQuery()->getResult();

        $results = [];
        foreach ($destinations as $dest) {
            $desc = $dest->getDescription();
            $results[] = [
                'id' => $dest->getId(),
                'name' => $dest->getName(),
                'country' => $dest->getCountry(),
                'description' => $desc ? mb_substr($desc, 0, 100) . '...' : null,
                'image' => $dest->getImageName() ? '/uploads/destinations/' . $dest->getImageName() : null,
                'url' => $this->generateUrl('front_destination_show', ['slug' => $dest->getSlug()]),
            ];
        }

        return $this->json([
            'destinations' => $results,
            'pagination' => [
                'page' => $page,
                'limit' => $limit,
                'total' => $total,
                'totalPages' => $totalPages,
            ],
        ]);
    }

    #[Route('/ajax/accommodations/search', name: 'front_ajax_accommodations_search', methods: ['GET'])]
    public function ajaxSearchAccommodations(
        Request $request,
        AccommodationRepository $accommodationRepository
    ): JsonResponse {
        $query = trim((string) $request->query->get('q', ''));

        if ($query === '') {
            return $this->json([]);
        }

        $accommodations = $accommodationRepository->createQueryBuilder('a')
            ->leftJoin('a.destination', 'd')
            ->addSelect('d')
            ->where('LOWER(a.name) LIKE :q OR LOWER(a.type) LIKE :q OR LOWER(a.address) LIKE :q OR LOWER(d.name) LIKE :q')
            ->setParameter('q', '%' . mb_strtolower($query) . '%')
            ->setMaxResults(10)
            ->getQuery()
            ->getResult();

        $results = [];
        foreach ($accommodations as $acc) {
            $destination = $acc->getDestination();

            $results[] = [
                'id' => $acc->getId(),
                'name' => $acc->getName(),
                'type' => $acc->getType(),
                'price' => $acc->getPrice(),
                'address' => $acc->getAddress(),
                'destination' => $destination ? $destination->getName() : null,
                'image' => $acc->getImageName() ? '/uploads/accommodations/' . $acc->getImageName() : null,
                'url' => $this->generateUrl('front_accommodation_show', ['slug' => $acc->getSlug()]),
            ];
        }

        return $this->json($results);
    }

    #[Route('/ajax/search', name: 'front_ajax_global_search', methods: ['GET'])]
    public function ajaxGlobalSearch(
        Request $request,
        DestinationRepository $destinationRepository,
        AccommodationRepository $accommodationRepository
    ): JsonResponse {
        $query = trim((string) $request->query->get('q', ''));

        if ($query === '') {
            return $this->json(['destinations' => [], 'accommodations' => []]);
        }

        $destinations = $destinationRepository->createQueryBuilder('d')
            ->where('LOWER(d.name) LIKE :q OR LOWER(d.country) LIKE :q')
            ->setParameter('q', '%' . mb_strtolower($query) . '%')
            ->setMaxResults(5)
            ->getQuery()
            ->getResult();

        $destResults = [];
        foreach ($destinations as $dest) {
            $destResults[] = [
                'id' => $dest->getId(),
                'name' => $dest->getName(),
                'country' => $dest->getCountry(),
                'type' => 'destination',
                'image' => $dest->getImageName() ? '/uploads/destinations/' . $dest->getImageName() : null,
                'url' => $this->generateUrl('front_destination_show', ['slug' => $dest->getSlug()]),
            ];
        }

        $accommodations = $accommodationRepository->createQueryBuilder('a')
            ->leftJoin('a.destination', 'd')
            ->addSelect('d')
            ->where('LOWER(a.name) LIKE :q OR LOWER(a.type) LIKE :q OR LOWER(d.name) LIKE :q')
            ->setParameter('q', '%' . mb_strtolower($query) . '%')
            ->setMaxResults(5)
            ->getQuery()
            ->getResult();

        $accResults = [];
        foreach ($accommodations as $acc) {
            $destination = $acc->getDestination();

            $accResults[] = [
                'id' => $acc->getId(),
                'name' => $acc->getName(),
                'type' => 'accommodation',
                'destination' => $destination ? $destination->getName() : null,
                'image' => $acc->getImageName() ? '/uploads/accommodations/' . $acc->getImageName() : null,
                'url' => $this->generateUrl('front_accommodation_show', ['slug' => $acc->getSlug()]),
            ];
        }

        return $this->json([
            'destinations' => $destResults,
            'accommodations' => $accResults,
            'total' => count($destResults) + count($accResults),
        ]);
    }
}