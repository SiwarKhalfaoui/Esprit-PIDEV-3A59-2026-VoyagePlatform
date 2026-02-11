<?php

namespace App\Controller\FrontOffice;

use App\Entity\Booking;
use App\Form\FrontOffice\BookingType;
use App\Repository\TransportRepository;
use App\Repository\TransportScheduleRepository;
use App\Service\BookingService;
use Doctrine\ORM\EntityManagerInterface;
use Symfony\Bundle\FrameworkBundle\Controller\AbstractController;
use Symfony\Component\HttpFoundation\Request;
use Symfony\Component\HttpFoundation\Response;
use Symfony\Component\Routing\Attribute\Route;

/**
 * Customer booking controller
 */
#[Route('/front/booking')]
class BookingController extends AbstractController
{
    public function __construct(
        private BookingService $bookingService,
        private TransportScheduleRepository $scheduleRepository,
        private TransportRepository $transportRepository
    ) {}

    /**
     * Process booking submission
     */
    #[Route('/create/{scheduleId}', name: 'front_booking_create', methods: ['POST'])]
    public function create(
        int $scheduleId,
        Request $request,
        EntityManagerInterface $entityManager
    ): Response {
        // Find the selected schedule
        $schedule = $this->scheduleRepository->find($scheduleId);
        
        if (!$schedule) {
            $this->addFlash('error', 'Horaire non trouvé');
            return $this->redirectToRoute('front_transport_list');
        }

        // Create new booking
        $booking = new Booking();
        
        // Create form
        $form = $this->createForm(BookingType::class, $booking);
        $form->handleRequest($request);

        if ($form->isSubmitted() && $form->isValid()) {
            try {
                // Create booking using service (handles validation, seats reservation, etc.)
                $this->bookingService->createBooking($booking, $schedule);

                // Success flash message
                $this->addFlash('success', 'Réservation effectuée avec succès !');

                // Redirect to confirmation page
                return $this->redirectToRoute('front_booking_confirmation', [
                    'reference' => $booking->getBookingReference()
                ]);

            } catch (\RuntimeException $e) {
                // Business logic validation failed
                $this->addFlash('error', $e->getMessage());
                
                return $this->redirectToRoute('front_transport_detail', [
                    'id' => $schedule->getTransport()->getId()
                ]);
            } catch (\Exception $e) {
                // Unexpected error
                $this->addFlash('error', 'Une erreur est survenue lors de la réservation. Veuillez réessayer.');
                
                return $this->redirectToRoute('front_transport_detail', [
                    'id' => $schedule->getTransport()->getId()
                ]);
            }
        }

        // Form validation failed
        foreach ($form->getErrors(true) as $error) {
            $this->addFlash('error', $error->getMessage());
        }

        return $this->redirectToRoute('front_transport_detail', [
            'id' => $schedule->getTransport()->getId()
        ]);
    }

    /**
     * Display booking confirmation page
     */
    #[Route('/confirmation/{reference}', name: 'front_booking_confirmation', methods: ['GET'])]
    public function confirmation(string $reference, EntityManagerInterface $entityManager): Response
    {
        $booking = $entityManager->getRepository(Booking::class)->findOneBy([
            'bookingReference' => $reference
        ]);

        if (!$booking) {
            $this->addFlash('error', 'Réservation non trouvée');
            return $this->redirectToRoute('front_transport_list');
        }

        return $this->render('FrontOffice/booking_confirmation.html.twig', [
            'booking' => $booking,
        ]);
    }

    /**
     * Check booking status by reference (for customers)
     */
    #[Route('/check', name: 'front_booking_check', methods: ['GET', 'POST'])]
    public function checkBooking(Request $request, EntityManagerInterface $entityManager): Response
    {
        $booking = null;
        $reference = $request->request->get('reference') ?? $request->query->get('reference');

        if ($reference) {
            $booking = $entityManager->getRepository(Booking::class)->findOneBy([
                'bookingReference' => strtoupper($reference)
            ]);

            if (!$booking) {
                $this->addFlash('error', 'Aucune réservation trouvée avec cette référence');
            }
        }

        return $this->render('FrontOffice/booking_check.html.twig', [
            'booking' => $booking,
            'reference' => $reference,
        ]);
    }
}