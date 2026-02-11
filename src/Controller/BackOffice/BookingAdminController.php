<?php

namespace App\Controller\BackOffice;

use App\Entity\Booking;
use App\Repository\BookingRepository;
use App\Repository\TransportRepository;
use App\Service\BookingService;
use Doctrine\ORM\EntityManagerInterface;
use Symfony\Bundle\FrameworkBundle\Controller\AbstractController;
use Symfony\Component\HttpFoundation\Request;
use Symfony\Component\HttpFoundation\Response;
use Symfony\Component\HttpFoundation\StreamedResponse;
use Symfony\Component\Routing\Attribute\Route;

/**
 * Admin booking management controller
 */
#[Route('/booking')]
class BookingAdminController extends AbstractController
{
    public function __construct(
        private BookingService $bookingService,
        private BookingRepository $bookingRepository,
        private TransportRepository $transportRepository
    ) {}

    /**
     * List all bookings with filters
     */
    #[Route('/', name: 'app_booking_index', methods: ['GET'])]
    public function index(Request $request): Response
    {
        // Get filter parameters
        $status = $request->query->get('status');
        $transportId = $request->query->get('transport');
        $customerEmail = $request->query->get('email');
        $startDate = $request->query->get('startDate');
        $endDate = $request->query->get('endDate');
        $sortBy = $request->query->get('sort', 'createdAt');
        $order = $request->query->get('order', 'DESC');

        // Parse dates
        $startDateTime = $startDate ? new \DateTime($startDate) : null;
        $endDateTime = $endDate ? new \DateTime($endDate) : null;

        // Search bookings
        $bookings = $this->bookingRepository->searchBookings(
            status: $status,
            transportId: $transportId ? (int)$transportId : null,
            customerEmail: $customerEmail,
            startDate: $startDateTime,
            endDate: $endDateTime,
            sortBy: $sortBy,
            order: $order
        );

        // Get all transports for filter dropdown
        $transports = $this->transportRepository->findAll();

        return $this->render('BackOffice/booking/index.html.twig', [
            'bookings' => $bookings,
            'transports' => $transports,
            'currentStatus' => $status,
            'currentTransport' => $transportId,
            'currentEmail' => $customerEmail,
            'startDate' => $startDate,
            'endDate' => $endDate,
            'currentSort' => $sortBy,
            'currentOrder' => $order,
        ]);
    }

    /**
     * Dashboard with statistics
     */
    #[Route('/dashboard', name: 'app_booking_dashboard', methods: ['GET'])]
    public function dashboard(): Response
    {
        $stats = $this->bookingRepository->getStatistics();

        return $this->render('BackOffice/booking/dashboard.html.twig', [
            'stats' => $stats,
        ]);
    }

    /**
     * View booking details
     */
    #[Route('/{id}', name: 'app_booking_show', methods: ['GET'])]
    public function show(Booking $booking): Response
    {
        return $this->render('BackOffice/booking/show.html.twig', [
            'booking' => $booking,
        ]);
    }

    /**
     * Confirm a booking
     */
    #[Route('/{id}/confirm', name: 'app_booking_confirm', methods: ['POST'])]
    public function confirm(Request $request, Booking $booking): Response
    {
        if ($this->isCsrfTokenValid('confirm'.$booking->getId(), $request->request->get('_token'))) {
            try {
                $this->bookingService->confirmBooking($booking);
                $this->addFlash('success', 'Réservation confirmée avec succès !');
            } catch (\RuntimeException $e) {
                $this->addFlash('error', $e->getMessage());
            }
        }

        return $this->redirectToRoute('app_booking_show', ['id' => $booking->getId()]);
    }

    /**
     * Cancel a booking
     */
    #[Route('/{id}/cancel', name: 'app_booking_cancel', methods: ['POST'])]
    public function cancel(Request $request, Booking $booking): Response
    {
        if ($this->isCsrfTokenValid('cancel'.$booking->getId(), $request->request->get('_token'))) {
            try {
                $this->bookingService->cancelBooking($booking);
                $this->addFlash('success', 'Réservation annulée avec succès ! Les places ont été libérées.');
            } catch (\RuntimeException $e) {
                $this->addFlash('error', $e->getMessage());
            }
        }

        return $this->redirectToRoute('app_booking_show', ['id' => $booking->getId()]);
    }

    /**
     * Mark booking as completed
     */
    #[Route('/{id}/complete', name: 'app_booking_complete', methods: ['POST'])]
    public function complete(Request $request, Booking $booking): Response
    {
        if ($this->isCsrfTokenValid('complete'.$booking->getId(), $request->request->get('_token'))) {
            try {
                $this->bookingService->completeBooking($booking);
                $this->addFlash('success', 'Réservation marquée comme terminée !');
            } catch (\Exception $e) {
                $this->addFlash('error', 'Erreur lors de la mise à jour: ' . $e->getMessage());
            }
        }

        return $this->redirectToRoute('app_booking_show', ['id' => $booking->getId()]);
    }

    /**
     * Delete a booking
     */
    #[Route('/{id}', name: 'app_booking_delete', methods: ['POST'])]
    public function delete(Request $request, Booking $booking, EntityManagerInterface $entityManager): Response
    {
        if ($this->isCsrfTokenValid('delete'.$booking->getId(), $request->request->get('_token'))) {
            // Release seats before deleting
            if (in_array($booking->getStatus(), ['pending', 'confirmed'])) {
                $this->bookingService->releaseSeats($booking);
            }

            $entityManager->remove($booking);
            $entityManager->flush();

            $this->addFlash('success', 'Réservation supprimée avec succès !');
        }

        return $this->redirectToRoute('app_booking_index', [], Response::HTTP_SEE_OTHER);
    }

    /**
     * Export bookings to CSV
     */
    #[Route('/export/csv', name: 'app_booking_export_csv', methods: ['GET'])]
    public function exportCsv(Request $request): Response
    {
        $bookings = $this->bookingRepository->findAll();

        $response = new StreamedResponse();
        $response->setCallback(function () use ($bookings) {
            $handle = fopen('php://output', 'w+');

            // UTF-8 BOM for Excel compatibility
            fputs($handle, "\xEF\xBB\xBF");

            // Header row
            fputcsv($handle, [
                'Référence',
                'Client',
                'Email',
                'Téléphone',
                'Transport',
                'Trajet',
                'Date voyage',
                'Heure départ',
                'Passagers',
                'Prix total (€)',
                'Statut',
                'Créé le'
            ], ';');

            // Data rows
            foreach ($bookings as $booking) {
                fputcsv($handle, [
                    $booking->getBookingReference(),
                    $booking->getCustomerName(),
                    $booking->getCustomerEmail(),
                    $booking->getCustomerPhone(),
                    $booking->getTransport()->getCompanyName(),
                    $booking->getTransport()->getDepartureCity() . ' → ' . $booking->getTransport()->getArrivalCity(),
                    $booking->getSchedule()->getDepartureDate()->format('d/m/Y'),
                    $booking->getSchedule()->getDepartureTime()->format('H:i'),
                    $booking->getNumberOfPassengers(),
                    $booking->getTotalPrice(),
                    $booking->getStatusLabel(),
                    $booking->getCreatedAt()->format('d/m/Y H:i')
                ], ';');
            }

            fclose($handle);
        });

        $response->headers->set('Content-Type', 'text/csv; charset=utf-8');
        $response->headers->set('Content-Disposition', 'attachment; filename="reservations_' . date('Y-m-d_His') . '.csv"');

        return $response;
    }
}