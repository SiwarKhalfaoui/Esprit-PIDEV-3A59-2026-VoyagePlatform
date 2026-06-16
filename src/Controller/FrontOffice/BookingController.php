<?php

namespace App\Controller\FrontOffice;

use App\Entity\Booking;
use App\Form\FrontOffice\BookingType;
use App\Repository\BookingRepository;
use App\Repository\TransportScheduleRepository;
use App\Service\BookingService;
use App\Service\PdfTicketService;
use Symfony\Bundle\FrameworkBundle\Controller\AbstractController;
use Symfony\Component\HttpFoundation\Request;
use Symfony\Component\HttpFoundation\Response;
use Symfony\Component\Routing\Attribute\Route;
use Symfony\Component\Routing\Generator\UrlGeneratorInterface;

#[Route('/front/booking')]
class BookingController extends AbstractController
{
    public function __construct(
        private BookingService $bookingService,
        private BookingRepository $bookingRepository
    ) {}

    /**
     * Receives the booking form POST, creates the booking, redirects to Stripe.
     */
    #[Route('/create/{scheduleId}', name: 'front_booking_create', methods: ['POST'])]
    public function create(
        int $scheduleId,
        Request $request,
        TransportScheduleRepository $scheduleRepository
    ): Response {
        $schedule = $scheduleRepository->find($scheduleId);

        if (!$schedule) {
            $this->addFlash('error', 'Horaire introuvable.');
            return $this->redirectToRoute('front_transport_list');
        }

        // Read POST data directly — works regardless of form name prefix
        $data = $request->request->all();

        // Support both prefixed (booking[field]) and non-prefixed submissions
        $formData = $data['booking'] ?? $data;

        $customerName       = trim($formData['customerName'] ?? '');
        $customerEmail      = trim($formData['customerEmail'] ?? '');
        $customerPhone      = trim($formData['customerPhone'] ?? '');
        $numberOfPassengers = (int)($formData['numberOfPassengers'] ?? 1);
        $specialRequests    = trim($formData['specialRequests'] ?? '');

        // Manual validation
        $errors = [];
        if (strlen($customerName) < 3) {
            $errors[] = 'Le nom doit contenir au moins 3 caractères.';
        }
        if (!filter_var($customerEmail, FILTER_VALIDATE_EMAIL)) {
            $errors[] = 'L\'adresse email est invalide.';
        }
        if (empty($customerPhone)) {
            $errors[] = 'Le numéro de téléphone est obligatoire.';
        }
        if ($numberOfPassengers < 1 || $numberOfPassengers > 50) {
            $errors[] = 'Le nombre de passagers doit être entre 1 et 50.';
        }

        if (!empty($errors)) {
            foreach ($errors as $error) {
                $this->addFlash('error', $error);
            }
            return $this->redirectToRoute('front_transport_detail', ['id' => $schedule->getTransport()->getId()]);
        }

        try {
            $booking = new Booking();
            $booking->setCustomerName($customerName);
            $booking->setCustomerEmail($customerEmail);
            $booking->setCustomerPhone($customerPhone);
            $booking->setNumberOfPassengers($numberOfPassengers);
            $booking->setSpecialRequests($specialRequests ?: null);

            // 1. Create pending booking + reserve seats
            $booking = $this->bookingService->createBooking($booking, $schedule);

            // 2. Create Stripe Checkout Session
            $successUrl = $this->generateUrl(
                'front_booking_payment_success',
                ['ref' => $booking->getBookingReference()],
                UrlGeneratorInterface::ABSOLUTE_URL
            );
            $cancelUrl = $this->generateUrl(
                'front_booking_payment_cancel',
                ['ref' => $booking->getBookingReference()],
                UrlGeneratorInterface::ABSOLUTE_URL
            );

            $stripeUrl = $this->bookingService->createStripeCheckoutSession($booking, $successUrl, $cancelUrl);

            // 3. Redirect to Stripe hosted payment page
            return $this->redirect($stripeUrl);

        } catch (\Exception $e) {
            $this->addFlash('error', 'Erreur: ' . $e->getMessage());
            return $this->redirectToRoute('front_transport_detail', ['id' => $schedule->getTransport()->getId()]);
        }
    }

    /**
     * Stripe redirects here after successful payment.
     */
    #[Route('/payment/success/{ref}', name: 'front_booking_payment_success', methods: ['GET'])]
    public function paymentSuccess(string $ref, Request $request): Response
    {
        $booking = $this->bookingRepository->findOneBy(['bookingReference' => $ref]);

        if (!$booking) {
            throw $this->createNotFoundException('Réservation introuvable');
        }

        // Auto-confirm if still pending (payment just succeeded)
        if ($booking->getStatus() === 'pending') {
            $sessionId = $request->query->get('session_id');
            $this->bookingService->confirmBookingAfterPayment($booking, $sessionId);
        }

        return $this->render('FrontOffice/booking/success.html.twig', [
            'booking' => $booking,
        ]);
    }

    /**
     * Stripe redirects here if the user cancels payment.
     */
    #[Route('/payment/cancel/{ref}', name: 'front_booking_payment_cancel', methods: ['GET'])]
    public function paymentCancel(string $ref): Response
    {
        $booking = $this->bookingRepository->findOneBy(['bookingReference' => $ref]);

        if ($booking && $booking->getStatus() === 'pending') {
            $this->bookingService->cancelBooking($booking);
            $this->addFlash('warning', 'Paiement annulé. Votre réservation a été annulée et les places ont été libérées.');
        }

        $transportId = $booking?->getTransport()->getId();
        return $this->redirectToRoute('front_transport_detail', ['id' => $transportId ?? 1]);
    }

    /**
     * Download PDF ticket (only for confirmed/completed bookings).
     */
    #[Route('/ticket/{ref}', name: 'front_booking_ticket', methods: ['GET'])]
    public function downloadTicket(string $ref, PdfTicketService $pdfTicketService): Response
    {
        $booking = $this->bookingRepository->findOneBy(['bookingReference' => $ref]);

        if (!$booking || !in_array($booking->getStatus(), ['confirmed', 'completed'])) {
            $this->addFlash('error', 'Ticket non disponible. Votre réservation doit être confirmée.');
            return $this->redirectToRoute('front_transport_list');
        }

        $pdfContent = $pdfTicketService->generateTicket($booking);

        return new Response($pdfContent, 200, [
            'Content-Type'        => 'application/pdf',
            'Content-Disposition' => sprintf('inline; filename="ticket-%s.pdf"', $booking->getBookingReference()),
        ]);
    }

    /**
     * AI Price Suggestion API endpoint (called via AJAX from detail page).
     */
    #[Route('/api/price-suggestion/{scheduleId}', name: 'front_booking_price_suggestion', methods: ['GET'])]
    public function priceSuggestion(
        int $scheduleId,
        TransportScheduleRepository $scheduleRepository,
        \App\Service\PriceSuggestionService $priceSuggestionService
    ): Response {
        $schedule = $scheduleRepository->find($scheduleId);

        if (!$schedule) {
            return $this->json(['error' => 'Horaire introuvable'], 404);
        }

        $suggestion = $priceSuggestionService->suggest($schedule);

        return $this->json($suggestion);
    }
}