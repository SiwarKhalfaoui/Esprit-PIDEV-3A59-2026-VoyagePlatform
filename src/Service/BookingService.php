<?php

namespace App\Service;

use App\Entity\Booking;
use App\Entity\TransportSchedule;
use App\Repository\BookingRepository;
use Doctrine\ORM\EntityManagerInterface;
use Symfony\Component\DependencyInjection\Attribute\Autowire;
use Symfony\Component\Mailer\MailerInterface;
use Symfony\Component\Mime\Email;
use Twig\Environment;

class BookingService
{
    public function __construct(
        private EntityManagerInterface $entityManager,
        private BookingRepository $bookingRepository,
        private MailerInterface $mailer,
        private Environment $twig,
        #[Autowire('%env(STRIPE_SECRET_KEY)%')]
        private string $stripeSecretKey
    ) {}

    /**
     * Create a pending booking and reserve seats.
     * Payment is handled separately via Stripe.
     */
    public function createBooking(Booking $booking, TransportSchedule $schedule): Booking
    {
        $this->validateScheduleAvailability($schedule, $booking->getNumberOfPassengers());

        $booking->setSchedule($schedule);
        $booking->setTransport($schedule->getTransport());

        $totalPrice = floatval($schedule->getTransport()->getPrice()) * $booking->getNumberOfPassengers();
        $booking->setTotalPrice((string)$totalPrice);
        $booking->setBookingReference($this->generateBookingReference());
        $booking->setStatus('pending');

        $this->reserveSeats($schedule, $booking->getNumberOfPassengers());

        $this->entityManager->persist($booking);
        $this->entityManager->flush();

        return $booking;
    }

    /**
     * Create a Stripe Checkout Session and return the redirect URL.
     */
    public function createStripeCheckoutSession(
        Booking $booking,
        string $successUrl,
        string $cancelUrl
    ): string {
        \Stripe\Stripe::setApiKey($this->stripeSecretKey);

        $transport = $booking->getTransport();
        $schedule  = $booking->getSchedule();

        $session = \Stripe\Checkout\Session::create([
            'payment_method_types' => ['card'],
            'line_items' => [[
                'price_data' => [
                    'currency' => 'eur',
                    'product_data' => [
                        'name' => sprintf(
                            '%s : %s → %s',
                            $transport->getCompanyName(),
                            $transport->getDepartureCity(),
                            $transport->getArrivalCity()
                        ),
                        'description' => sprintf(
                            '%d passager(s) — départ le %s à %s',
                            $booking->getNumberOfPassengers(),
                            $schedule->getDepartureDate()->format('d/m/Y'),
                            $schedule->getDepartureTime()->format('H:i')
                        ),
                    ],
                    'unit_amount' => (int)(floatval($booking->getTotalPrice()) * 100),
                ],
                'quantity' => 1,
            ]],
            'mode'        => 'payment',
            'success_url' => $successUrl . '?session_id={CHECKOUT_SESSION_ID}',
            'cancel_url'  => $cancelUrl,
            'metadata'    => [
                'booking_reference' => $booking->getBookingReference(),
            ],
            'customer_email' => $booking->getCustomerEmail(),
        ]);

        // Store session ID on the booking for reference
        $booking->setStripeSessionId($session->id);
        $this->entityManager->flush();

        return $session->url;
    }

    /**
     * Auto-confirm booking after successful Stripe payment.
     */
    public function confirmBookingAfterPayment(Booking $booking, ?string $sessionId = null): void
    {
        $booking->setStatus('confirmed');
        $booking->setPaidAt(new \DateTimeImmutable());

        if ($sessionId) {
            $booking->setStripeSessionId($sessionId);
        }

        $this->entityManager->flush();

        try {
            $this->sendConfirmationEmail($booking);
        } catch (\Exception $e) {
            error_log('Email failed: ' . $e->getMessage());
        }
    }

    /**
     * Manual admin confirm (kept for edge cases).
     */
    public function confirmBooking(Booking $booking): void
    {
        if (!$booking->isConfirmable()) {
            throw new \RuntimeException('Cette réservation ne peut pas être confirmée');
        }
        $booking->setStatus('confirmed');
        $this->entityManager->flush();
    }

    /**
     * Cancel a booking and release seats.
     */
    public function cancelBooking(Booking $booking): void
    {
        if (!$booking->isCancellable()) {
            throw new \RuntimeException('Cette réservation ne peut pas être annulée');
        }
        $booking->setStatus('cancelled');
        $this->releaseSeats($booking);
        $this->entityManager->flush();
    }

    /**
     * Mark as completed.
     */
    public function completeBooking(Booking $booking): void
    {
        $booking->setStatus('completed');
        $this->entityManager->flush();
    }

    public function releaseSeats(Booking $booking): void
    {
        $schedule = $booking->getSchedule();
        $schedule->setAvailableSeats($schedule->getAvailableSeats() + $booking->getNumberOfPassengers());
        $this->entityManager->persist($schedule);
        $this->entityManager->flush();
    }

    private function validateScheduleAvailability(TransportSchedule $schedule, int $requestedPassengers): void
    {
        if ($schedule->getStatus() !== 'scheduled') {
            throw new \RuntimeException(sprintf('Cet horaire n\'est pas disponible (statut: %s)', $schedule->getStatusLabel()));
        }

        if ($schedule->getDepartureDate() <= new \DateTime()) {
            throw new \RuntimeException('Cet horaire est déjà passé');
        }

        if ($schedule->getAvailableSeats() < $requestedPassengers) {
            throw new \RuntimeException(sprintf('Pas assez de places disponibles. Il ne reste que %d place(s)', $schedule->getAvailableSeats()));
        }

        $totalBooked = $this->bookingRepository->getTotalPassengersForSchedule($schedule->getId());
        $remainingSeats = $schedule->getAvailableSeats() - $totalBooked;

        if ($remainingSeats < $requestedPassengers) {
            throw new \RuntimeException(sprintf('Il ne reste plus que %d place(s) disponible(s)', $remainingSeats));
        }
    }

    private function reserveSeats(TransportSchedule $schedule, int $numberOfPassengers): void
    {
        $schedule->setAvailableSeats($schedule->getAvailableSeats() - $numberOfPassengers);
        $this->entityManager->persist($schedule);
    }

    private function generateBookingReference(): string
    {
        $date = (new \DateTime())->format('Ymd');
        $randomPart = strtoupper(substr(md5(uniqid()), 0, 4));
        $reference = sprintf('TRX-%s-%s', $date, $randomPart);

        $attempts = 0;
        while ($this->bookingRepository->findOneBy(['bookingReference' => $reference]) && $attempts < 10) {
            $randomPart = strtoupper(substr(md5(uniqid()), 0, 4));
            $reference = sprintf('TRX-%s-%s', $date, $randomPart);
            $attempts++;
        }

        return $reference;
    }

    private function sendConfirmationEmail(Booking $booking): void
    {
        $email = (new Email())
            ->from('noreply@direngine.com')
            ->to($booking->getCustomerEmail())
            ->subject('✅ Réservation confirmée - ' . $booking->getBookingReference())
            ->html($this->twig->render('emails/booking_traveler_confirmation.html.twig', [
                'booking' => $booking,
            ]));

        $this->mailer->send($email);
    }
}