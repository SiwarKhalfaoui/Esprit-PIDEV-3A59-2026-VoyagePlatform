<?php

namespace App\Controller\FrontOffice;

use App\Entity\AccommodationReservation;
use App\Repository\AccommodationRepository;
use App\Repository\AccommodationReservationRepository;
use App\Repository\RoomRepository;
use App\Repository\VoucherCodeRepository;
use Doctrine\ORM\EntityManagerInterface;
use Symfony\Bundle\FrameworkBundle\Controller\AbstractController;
use Symfony\Component\HttpFoundation\JsonResponse;
use Symfony\Component\HttpFoundation\Request;
use Symfony\Component\HttpFoundation\Response;
use Symfony\Component\Routing\Attribute\Route;
use Symfony\Component\Security\Http\Attribute\IsGranted;

#[Route('/reservation')]
class ReservationController extends AbstractController
{
    /* ==========================================================
       SEARCH AVAILABLE ROOMS
       POST: /reservation/search/{accommodationId}
       (Fixes missing reservation_search route)
    ========================================================== */
    #[Route('/search/{accommodationId}', name: 'reservation_search', methods: ['POST'])]
    public function search(
        int $accommodationId,
        Request $request,
        AccommodationRepository $accommodationRepo,
        RoomRepository $roomRepo
    ): Response {
        $accommodation = $accommodationRepo->find($accommodationId);
        if (!$accommodation) {
            throw $this->createNotFoundException('Accommodation not found');
        }

        $checkIn  = (string) $request->request->get('check_in', '');
        $checkOut = (string) $request->request->get('check_out', '');
        $guests   = (int) $request->request->get('guests', 1);
        if ($guests < 1) { $guests = 1; }

        // Validate dates
        try {
            $in  = new \DateTime($checkIn);
            $out = new \DateTime($checkOut);
            if ($out <= $in) {
                throw new \RuntimeException('Invalid date range');
            }
        } catch (\Throwable $e) {
            $this->addFlash('danger', 'Invalid dates.');
            return $this->redirectToRoute('front_accommodation_show', ['slug' => $accommodation->getSlug()]);
        }

        // Minimal room list: isAvailable + capacity
        $rooms = $roomRepo->findBy([
            'accommodation' => $accommodation,
            'isAvailable'   => true,
        ]);

        $availableRooms = array_values(array_filter(
            $rooms,
            fn($r) => (int) $r->getCapacity() >= $guests
        ));

        return $this->render('FrontOffice/accommodation_show.html.twig', [
            'accommodation'  => $accommodation,
            'rooms'          => $availableRooms, // optional
            'amenities'      => $accommodation->getAmenity(),
            'searched'       => true,
            'availableRooms' => $availableRooms,
            'checkIn'        => $checkIn,
            'checkOut'       => $checkOut,
            'guests'         => $guests,
        ]);
    }

    /* ==========================================================
       CONFIRM SUMMARY PAGE
       GET: /reservation/confirm/{roomId}?check_in=...&check_out=...&guests=...
    ========================================================== */
    #[Route('/confirm/{roomId}', name: 'reservation_confirm', methods: ['GET'])]
    #[IsGranted('ROLE_USER')]
    public function confirm(
        int $roomId,
        RoomRepository $roomRepo,
        Request $request
    ): Response {
        $room = $roomRepo->find($roomId);
        if (!$room) {
            throw $this->createNotFoundException('Room not found');
        }

        $checkIn  = (string) $request->query->get('check_in', '');
        $checkOut = (string) $request->query->get('check_out', '');
        $guests   = (int) $request->query->get('guests', 1);
        if ($guests < 1) { $guests = 1; }

        if ($checkIn === '' || $checkOut === '') {
            $this->addFlash('danger', 'Please select dates first.');
            $acc = $room->getAccommodation();
            return $acc && $acc->getSlug()
                ? $this->redirectToRoute('front_accommodation_show', ['slug' => $acc->getSlug()])
                : $this->redirectToRoute('front_accommodation_index');
        }

        try {
            $in  = new \DateTime($checkIn);
            $out = new \DateTime($checkOut);
        } catch (\Throwable $e) {
            $this->addFlash('danger', 'Invalid date format.');
            $acc = $room->getAccommodation();
            return $acc && $acc->getSlug()
                ? $this->redirectToRoute('front_accommodation_show', ['slug' => $acc->getSlug()])
                : $this->redirectToRoute('front_accommodation_index');
        }

        if ($out <= $in) {
            $this->addFlash('danger', 'Check-out must be after check-in.');
            $acc = $room->getAccommodation();
            return $acc && $acc->getSlug()
                ? $this->redirectToRoute('front_accommodation_show', ['slug' => $acc->getSlug()])
                : $this->redirectToRoute('front_accommodation_index');
        }

        $nights = (int) $in->diff($out)->days;
        if ($nights < 1) { $nights = 1; }

        $totalPrice = (float) $room->getPrice() * $nights;

        return $this->render('FrontOffice/reservation/confirm.html.twig', [
            'room'          => $room,
            'accommodation' => $room->getAccommodation(),
            'checkIn'       => $checkIn,
            'checkOut'      => $checkOut,
            'guests'        => $guests,
            'nights'        => $nights,
            'totalPrice'    => $totalPrice,
        ]);
    }

    /* ==========================================================
       CREATE RESERVATION (replaces reservation_book)
       POST: /reservation/create
       - matches your entity setters exactly
    ========================================================== */
    #[Route('/create', name: 'reservation_create', methods: ['POST'])]
    #[IsGranted('ROLE_USER')]
    public function createReservation(
        Request $request,
        RoomRepository $roomRepo,
        EntityManagerInterface $em,
        VoucherCodeRepository $voucherRepo // if you don't have vouchers, remove this argument + voucher part below
    ): Response {
        $roomId   = (int) $request->request->get('room_id', 0);
        $checkIn  = (string) $request->request->get('check_in', '');
        $checkOut = (string) $request->request->get('check_out', '');
        $guests   = (int) $request->request->get('guests', 1);
        if ($guests < 1) { $guests = 1; }

        $paymentMethod   = (string) $request->request->get('payment_method', AccommodationReservation::PAYMENT_CASH);
        $guestPhone      = (string) $request->request->get('phone', ''); // twig field name = phone
        $specialRequests = (string) $request->request->get('special_requests', '');
        $voucherInput    = strtoupper(trim((string) $request->request->get('voucher_code', '')));

        $room = $roomRepo->find($roomId);
        if (!$room) {
            throw $this->createNotFoundException('Room not found');
        }

        try {
            $in  = new \DateTime($checkIn);
            $out = new \DateTime($checkOut);
            if ($out <= $in) {
                throw new \RuntimeException('Invalid date range');
            }
        } catch (\Throwable $e) {
            $this->addFlash('danger', 'Invalid dates.');
            return $this->redirectToRoute('reservation_confirm', [
                'roomId'    => $roomId,
                'check_in'  => $checkIn,
                'check_out' => $checkOut,
                'guests'    => $guests,
            ]);
        }

        // Nights computed (entity also computes via getNumberOfNights, but we need totalPrice now)
        $nights = (int) $in->diff($out)->days;
        if ($nights < 1) { $nights = 1; }

        $total = (float) $room->getPrice() * $nights;

        $r = new AccommodationReservation();
        $user = $this->getUser();
        if (!$user instanceof \App\Entity\User) {
            throw $this->createAccessDeniedException();
        }
        $r->setUser($user);
        $r->setRoom($room);
        $r->setCheckInDate($in);
        $r->setCheckOutDate($out);
        $r->setNumberOfGuests($guests);
        $r->setGuestPhone($guestPhone !== '' ? $guestPhone : null);
        $r->setSpecialRequests($specialRequests !== '' ? $specialRequests : null);
        $r->setPaymentMethod($paymentMethod);
        $r->setTotalPrice((string) $total);
        $r->setFinalPrice((string) $total);

        // Voucher only if payment = voucher and code provided
        if ($paymentMethod === AccommodationReservation::PAYMENT_VOUCHER && $voucherInput !== '') {
            // Your entity expects VoucherCode object and applies discount
            $voucher = $voucherRepo->findOneBy(['code' => $voucherInput]);
            if ($voucher && $voucher->isValid()) {
                $r->applyVoucher($voucher);
                $r->setStatus(AccommodationReservation::STATUS_CONFIRMED);
            } else {
                $this->addFlash('warning', 'Invalid voucher code. Reservation will be pending (pay at property).');
                $r->setPaymentMethod(AccommodationReservation::PAYMENT_CASH);
                $r->setStatus(AccommodationReservation::STATUS_PENDING);
                $r->setFinalPrice($r->getTotalPrice());
            }
        } else {
            $r->setStatus(AccommodationReservation::STATUS_PENDING);
        }

        // reservationCode is auto-generated in PrePersist, no need to setReservationCode()

        $em->persist($r);
        $em->flush();

        return $this->redirectToRoute('reservation_success', ['id' => $r->getId()]);
    }

    /* ==========================================================
       SUCCESS PAGE
       GET: /reservation/success/{id}
       Renders: success.html.twig (as YOU said)
    ========================================================== */
    #[Route('/success/{id}', name: 'reservation_success', methods: ['GET'])]
    #[IsGranted('ROLE_USER')]
    public function success(
        int $id,
        AccommodationReservationRepository $repo
    ): Response {
        $reservation = $repo->find($id);

        if (!$reservation || $reservation->getUser() !== $this->getUser()) {
            throw $this->createNotFoundException('Reservation not found');
        }

        return $this->render('FrontOffice/reservation/success.html.twig', [
            'reservation' => $reservation,
        ]);
    }

    /* ==========================================
       MY RESERVATIONS LIST
    ========================================== */
    #[Route('/my-reservations', name: 'reservation_my_list', methods: ['GET'])]
    #[IsGranted('ROLE_USER')]
    public function myReservations(
        AccommodationReservationRepository $reservationRepo,
        Request $request
    ): Response {
        $user = $this->getUser();

        $status = $request->query->get('status', '');
        $upcoming = $request->query->get('upcoming', '');

        $qb = $reservationRepo->createQueryBuilder('r')
            ->leftJoin('r.room', 'room')
            ->leftJoin('room.accommodation', 'acc')
            ->leftJoin('acc.destination', 'dest')
            ->addSelect('room', 'acc', 'dest')
            ->where('r.user = :user')
            ->setParameter('user', $user)
            ->orderBy('r.createdAt', 'DESC');

        if ($status) {
            $qb->andWhere('r.status = :status')->setParameter('status', $status);
        }

        if ($upcoming === '1') {
            $qb->andWhere('r.checkInDate >= :today')
               ->setParameter('today', new \DateTime('today'))
               ->andWhere('r.status != :cancelled')
               ->setParameter('cancelled', AccommodationReservation::STATUS_CANCELLED);
        }

        $reservations = $qb->getQuery()->getResult();

        $stats = [
            'total' => count($reservations),
            'upcoming' => count(array_filter($reservations, fn($r) =>
                $r->getCheckInDate() >= new \DateTime('today') &&
                $r->getStatus() !== AccommodationReservation::STATUS_CANCELLED
            )),
            'completed' => count(array_filter($reservations, fn($r) =>
                $r->getStatus() === AccommodationReservation::STATUS_COMPLETED
            )),
            'cancelled' => count(array_filter($reservations, fn($r) =>
                $r->getStatus() === AccommodationReservation::STATUS_CANCELLED
            )),
        ];

        return $this->render('FrontOffice/reservation/my_reservations.html.twig', [
            'reservations' => $reservations,
            'stats' => $stats,
            'filter_status' => $status,
            'filter_upcoming' => $upcoming,
        ]);
    }

    /* ==========================================
       CANCEL RESERVATION
    ========================================== */
    #[Route('/{id}/cancel', name: 'reservation_cancel', methods: ['POST'])]
    #[IsGranted('ROLE_USER')]
    public function cancelReservation(
        int $id,
        AccommodationReservationRepository $reservationRepo,
        EntityManagerInterface $em
    ): Response {
        $reservation = $reservationRepo->find($id);

        if (!$reservation || $reservation->getUser() !== $this->getUser()) {
            throw $this->createNotFoundException('Reservation not found');
        }

        if ($reservation->getStatus() === AccommodationReservation::STATUS_CANCELLED) {
            $this->addFlash('warning', 'This reservation is already cancelled.');
            return $this->redirectToRoute('reservation_my_list');
        }

        if ($reservation->getStatus() === AccommodationReservation::STATUS_COMPLETED) {
            $this->addFlash('danger', 'Cannot cancel a completed reservation.');
            return $this->redirectToRoute('reservation_my_list');
        }

        $checkInDate = $reservation->getCheckInDate();
        $today = new \DateTime('today');
        $daysUntilCheckIn = $today->diff($checkInDate)->days;

        if ($checkInDate <= $today) {
            $this->addFlash('danger', 'Cannot cancel a reservation that has already started or passed.');
            return $this->redirectToRoute('reservation_my_list');
        }

        if ($daysUntilCheckIn < 10) {
            $this->addFlash('danger', sprintf(
                'Cancellation is only allowed up to 10 days before check-in. Your check-in is in %d days.',
                $daysUntilCheckIn
            ));
            return $this->redirectToRoute('reservation_my_list');
        }

        $reservation->setStatus(AccommodationReservation::STATUS_CANCELLED);
        $em->flush();

        $this->addFlash('success', 'Reservation cancelled successfully.');
        return $this->redirectToRoute('reservation_my_list');
    }

    /* ==========================================
       VIEW RESERVATION DETAILS
    ========================================== */
    #[Route('/{id}', name: 'reservation_view', methods: ['GET'], requirements: ['id' => '\\d+'])]
    #[IsGranted('ROLE_USER')]
    public function viewReservation(
        int $id,
        AccommodationReservationRepository $reservationRepo
    ): Response {
        $reservation = $reservationRepo->find($id);

        if (!$reservation || $reservation->getUser() !== $this->getUser()) {
            throw $this->createNotFoundException('Reservation not found');
        }

        $canCancel = false;
        $cancelDeadline = null;
        $refundInfo = null;

        if (in_array($reservation->getStatus(), [
            AccommodationReservation::STATUS_PENDING,
            AccommodationReservation::STATUS_PAID,
            AccommodationReservation::STATUS_CONFIRMED
        ], true)) {
            $checkInDate = $reservation->getCheckInDate();
            $today = new \DateTime('today');
            $daysUntilCheckIn = $today->diff($checkInDate)->days;

            if ($checkInDate > $today && $daysUntilCheckIn >= 10) {
                $canCancel = true;
                $cancelDeadline = (clone $checkInDate)->modify('-10 days');
                $refundInfo = ['percentage' => 70, 'amount' => ($reservation->getFinalPrice() * 0.7), 'isPaid' => true];
            }
        }

        return $this->render('FrontOffice/reservation/view.html.twig', [
            'reservation' => $reservation,
            'canCancel' => $canCancel,
            'cancelDeadline' => $cancelDeadline,
            'refundInfo' => $refundInfo,
            'nights' => $reservation->getNumberOfNights(),
        ]);
    }

    /* ==========================================
       AJAX FILTER RESERVATIONS
    ========================================== */
    #[Route('/ajax/filter', name: 'reservation_ajax_filter', methods: ['GET'])]
    #[IsGranted('ROLE_USER')]
    public function ajaxFilterReservations(
        Request $request,
        AccommodationReservationRepository $reservationRepo
    ): JsonResponse {
        $user = $this->getUser();
        $status = $request->query->get('status', '');

        $qb = $reservationRepo->createQueryBuilder('r')
            ->leftJoin('r.room', 'room')
            ->leftJoin('room.accommodation', 'acc')
            ->leftJoin('acc.destination', 'dest')
            ->addSelect('room', 'acc', 'dest')
            ->where('r.user = :user')
            ->setParameter('user', $user)
            ->orderBy('r.createdAt', 'DESC');

        if ($status) {
            $qb->andWhere('r.status = :status')->setParameter('status', $status);
        }

        $reservations = $qb->setMaxResults(50)->getQuery()->getResult();

        $results = [];
        foreach ($reservations as $res) {
            $room = $res->getRoom();
            $accommodation = $room ? $room->getAccommodation() : null;
            $destination = $accommodation ? $accommodation->getDestination() : null;

            $results[] = [
                'id' => $res->getId(),
                'code' => $res->getReservationCode(),
                'status' => $res->getStatus(),
                'statusLabel' => ucfirst($res->getStatus()),
                'checkIn' => $res->getCheckInDate()?->format('d M Y'),
                'checkOut' => $res->getCheckOutDate()?->format('d M Y'),
                'nights' => $res->getNumberOfNights(),
                'finalPrice' => $res->getFinalPrice(),
                'accommodation' => $accommodation ? [
                    'name' => $accommodation->getName(),
                    'image' => $accommodation->getImageName() ? '/uploads/accommodations/' . $accommodation->getImageName() : null,
                ] : null,
                'destination' => $destination ? $destination->getName() : null,
                'url' => $this->generateUrl('reservation_view', ['id' => $res->getId()]),
                'cancelUrl' => $this->generateUrl('reservation_cancel', ['id' => $res->getId()]),
            ];
        }

        return $this->json($results);
    }
}