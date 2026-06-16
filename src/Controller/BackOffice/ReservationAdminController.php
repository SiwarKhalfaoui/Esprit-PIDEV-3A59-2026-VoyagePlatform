<?php

namespace App\Controller\BackOffice;

use App\Repository\AccommodationReservationRepository;
use App\Repository\AccommodationRepository;
use App\Repository\UserRepository;
use Knp\Component\Pager\PaginatorInterface;
use Symfony\Bundle\FrameworkBundle\Controller\AbstractController;
use Symfony\Component\HttpFoundation\JsonResponse;
use Symfony\Component\HttpFoundation\Request;
use Symfony\Component\HttpFoundation\Response;
use Symfony\Component\Routing\Attribute\Route;

#[Route('/admin/reservations')]
class ReservationAdminController extends AbstractController
{
    #[Route('/', name: 'admin_reservations_index', methods: ['GET'])]
    public function index(
        Request $request,
        AccommodationReservationRepository $reservationRepo,
        AccommodationRepository $accommodationRepo,
        UserRepository $userRepo,
        PaginatorInterface $paginator
    ): Response {
        $q             = $request->query->get('q', '');
        $status        = $request->query->get('status', '');
        $accommodationId = $request->query->get('accommodation_id', '');
        $destinationId = $request->query->get('destination_id', '');
        $userId        = $request->query->get('user_id', '');
        $order         = $request->query->get('order', 'newest');

        $qb = $reservationRepo->createQueryBuilder('r')
            ->leftJoin('r.room', 'room')
            ->leftJoin('room.accommodation', 'acc')
            ->leftJoin('acc.destination', 'dest')
            ->leftJoin('r.user', 'u')
            ->addSelect('room', 'acc', 'dest', 'u');

        // Search by reservation code or user email/name (FIXED: nom/prenom instead of lastname/firstname)
        if ($q) {
            $qb->andWhere(
                $qb->expr()->orX(
                    $qb->expr()->like('r.reservationCode', ':q'),
                    $qb->expr()->like('u.email', ':q'),
                    $qb->expr()->like('u.prenom', ':q'),
                    $qb->expr()->like('u.nom', ':q'),
                    $qb->expr()->like('acc.name', ':q')
                )
            )->setParameter('q', '%' . $q . '%');
        }

        if ($status) {
            $qb->andWhere('r.status = :status')->setParameter('status', $status);
        }

        if ($accommodationId) {
            $qb->andWhere('acc.id = :accId')->setParameter('accId', $accommodationId);
        }

        if ($destinationId) {
            $qb->andWhere('dest.id = :destId')->setParameter('destId', $destinationId);
        }

        if ($userId) {
            $qb->andWhere('u.id = :userId')->setParameter('userId', $userId);
        }

        match ($order) {
            'oldest'     => $qb->orderBy('r.createdAt', 'ASC'),
            'checkin'    => $qb->orderBy('r.checkInDate', 'ASC'),
            'price_asc'  => $qb->orderBy('r.finalPrice', 'ASC'),
            'price_desc' => $qb->orderBy('r.finalPrice', 'DESC'),
            default      => $qb->orderBy('r.createdAt', 'DESC'),
        };

        $pagination = $paginator->paginate(
            $qb->getQuery(),
            $request->query->getInt('page', 1),
            10
        );

        return $this->render('back_office/reservations/index.html.twig', [
            'pagination'      => $pagination,
            'q'               => $q,
            'status'          => $status,
            'order'           => $order,
            'accommodationId' => $accommodationId,
            'destinationId'   => $destinationId,
            'userId'          => $userId,
            'accommodations'  => $accommodationRepo->findAll(),
            'statuses'        => ['pending', 'paid', 'confirmed', 'cancelled', 'completed'],
        ]);
    }

    // ✅ NEW: AJAX Search for Reservations
    #[Route('/search-ajax', name: 'admin_reservations_search_ajax', methods: ['GET'])]
    public function searchAjax(
        Request $request,
        AccommodationReservationRepository $reservationRepo
    ): JsonResponse {
        $query = trim($request->query->get('q', ''));

        if (empty($query)) {
            return $this->json([]);
        }

        $qb = $reservationRepo->createQueryBuilder('r')
            ->leftJoin('r.room', 'room')
            ->leftJoin('room.accommodation', 'acc')
            ->leftJoin('acc.destination', 'dest')
            ->leftJoin('r.user', 'u')
            ->addSelect('room', 'acc', 'dest', 'u');

        // Search by reservation code, user info, or accommodation name (FIXED: nom/prenom)
        $qb->andWhere(
            $qb->expr()->orX(
                $qb->expr()->like('r.reservationCode', ':q'),
                $qb->expr()->like('u.email', ':q'),
                $qb->expr()->like('u.prenom', ':q'),
                $qb->expr()->like('u.nom', ':q'),
                $qb->expr()->like('acc.name', ':q')
            )
        )->setParameter('q', '%' . $query . '%');

        $qb->orderBy('r.createdAt', 'DESC')
           ->setMaxResults(10);

        $reservations = $qb->getQuery()->getResult();

        $results = [];
        foreach ($reservations as $res) {
            $user = $res->getUser();
            $room = $res->getRoom();
            $accommodation = $room ? $room->getAccommodation() : null;
            $destination = $accommodation ? $accommodation->getDestination() : null;

            $results[] = [
                'id' => $res->getId(),
                'reservationCode' => $res->getReservationCode(),
                'status' => $res->getStatus(),
                'finalPrice' => $res->getFinalPrice(),
                'createdAt' => $res->getCreatedAt() ? $res->getCreatedAt()->format('d/m/Y H:i') : null,
                'checkInDate' => $res->getCheckInDate() ? $res->getCheckInDate()->format('d/m/Y') : null,
                'checkOutDate' => $res->getCheckOutDate() ? $res->getCheckOutDate()->format('d/m/Y') : null,
                'user' => $user ? [
                    'id' => $user->getId(),
                    'email' => $user->getEmail(),
                    'prenom' => $user->getPrenom(),
                    'nom' => $user->getNom(),
                    'fullName' => trim($user->getPrenom() . ' ' . $user->getNom()),
                ] : null,
                'accommodation' => $accommodation ? [
                    'id' => $accommodation->getId(),
                    'name' => $accommodation->getName(),
                    'type' => $accommodation->getType(),
                ] : null,
                'destination' => $destination ? [
                    'id' => $destination->getId(),
                    'name' => $destination->getName(),
                ] : null,
                'url' => $this->generateUrl('admin_reservations_show', ['id' => $res->getId()]),
            ];
        }

        return $this->json($results);
    }

    #[Route('/{id}', name: 'admin_reservations_show', methods: ['GET'])]
    public function show(
        int $id,
        AccommodationReservationRepository $reservationRepo
    ): Response {
        $reservation = $reservationRepo->find($id);

        if (!$reservation) {
            throw $this->createNotFoundException('Reservation not found');
        }

        return $this->render('back_office/reservations/show.html.twig', [
            'reservation' => $reservation,
        ]);
    }
}