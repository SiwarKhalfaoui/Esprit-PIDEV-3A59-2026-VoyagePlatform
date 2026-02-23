<?php

namespace App\Service;

use App\Entity\Booking;
use App\Entity\TransportSchedule;
use App\Repository\BookingRepository;
use Doctrine\ORM\EntityManagerInterface;
use Symfony\Component\Mailer\MailerInterface;
use Symfony\Component\Mime\Email;
use Twig\Environment;

/**
 * Service for handling booking business logic
 */
class BookingService
{
    public function __construct(
        private EntityManagerInterface $entityManager,
        private BookingRepository $bookingRepository,
        private MailerInterface $mailer,
        private Environment $twig
    ) {}

    /**
     * Create a new booking with validation and capacity management
     * 
     * @throws \RuntimeException if validation fails
     */
    public function createBooking(
        Booking $booking,
        TransportSchedule $schedule
    ): Booking {
        // 1. Validate schedule availability
        $this->validateScheduleAvailability($schedule, $booking->getNumberOfPassengers());

        // 2. Set relationships
        $booking->setSchedule($schedule);
        $booking->setTransport($schedule->getTransport());

        // 3. Calculate total price
        $transportPrice = floatval($schedule->getTransport()->getPrice());
        $totalPrice = $transportPrice * $booking->getNumberOfPassengers();
        $booking->setTotalPrice((string)$totalPrice);

        // 4. Generate unique booking reference
        $booking->setBookingReference($this->generateBookingReference());

        // 5. Set initial status
        $booking->setStatus('pending');

        // 6. Reserve seats (decrement available seats)
        $this->reserveSeats($schedule, $booking->getNumberOfPassengers());

        // 7. Persist booking
        $this->entityManager->persist($booking);
        $this->entityManager->flush();

        // 8. Send confirmation email (async in production)
        try {
            $this->sendConfirmationEmail($booking);
        } catch (\Exception $e) {
            // Log error but don't fail the booking
            // In production, use a message queue for email sending
            error_log('Failed to send booking confirmation email: ' . $e->getMessage());
        }

        return $booking;
    }

    /**
     * Validate if schedule has enough capacity
     * 
     * @throws \RuntimeException if validation fails
     */
    private function validateScheduleAvailability(
        TransportSchedule $schedule,
        int $requestedPassengers
    ): void {
        // Check schedule status
        if ($schedule->getStatus() !== 'scheduled') {
            throw new \RuntimeException(
                sprintf('Cet horaire n\'est pas disponible (statut: %s)', $schedule->getStatusLabel())
            );
        }

        // Check if schedule date is in the future
        if ($schedule->getDepartureDate() <= new \DateTime()) {
            throw new \RuntimeException('Cet horaire est déjà passé');
        }

        // Check available seats
        if ($schedule->getAvailableSeats() < $requestedPassengers) {
            throw new \RuntimeException(
                sprintf(
                    'Pas assez de places disponibles. Il ne reste que %d place(s) pour cet horaire',
                    $schedule->getAvailableSeats()
                )
            );
        }

        // Double-check with existing bookings (prevent race conditions)
        $totalBooked = $this->bookingRepository->getTotalPassengersForSchedule($schedule->getId());
        $remainingSeats = $schedule->getAvailableSeats() - $totalBooked;

        if ($remainingSeats < $requestedPassengers) {
            throw new \RuntimeException(
                sprintf(
                    'Une autre réservation vient d\'être effectuée. Il ne reste plus que %d place(s)',
                    $remainingSeats
                )
            );
        }
    }

    /**
     * Reserve seats by decrementing available seats on the schedule
     */
    private function reserveSeats(TransportSchedule $schedule, int $numberOfPassengers): void
    {
        $currentSeats = $schedule->getAvailableSeats();
        $newAvailableSeats = $currentSeats - $numberOfPassengers;
        
        $schedule->setAvailableSeats($newAvailableSeats);
        $this->entityManager->persist($schedule);
    }

    /**
     * Release seats (when booking is cancelled)
     */
    public function releaseSeats(Booking $booking): void
    {
        $schedule = $booking->getSchedule();
        $currentSeats = $schedule->getAvailableSeats();
        $newAvailableSeats = $currentSeats + $booking->getNumberOfPassengers();
        
        $schedule->setAvailableSeats($newAvailableSeats);
        $this->entityManager->persist($schedule);
        $this->entityManager->flush();
    }

    /**
     * Generate unique booking reference
     * Format: TRX-YYYYMMDD-XXXX (e.g., TRX-20260210-A7B2)
     */
    private function generateBookingReference(): string
    {
        $date = (new \DateTime())->format('Ymd');
        $randomPart = strtoupper(substr(md5(uniqid()), 0, 4));
        
        $reference = sprintf('TRX-%s-%s', $date, $randomPart);

        // Ensure uniqueness (very rare collision)
        $attempts = 0;
        while ($this->bookingRepository->findOneBy(['bookingReference' => $reference]) && $attempts < 10) {
            $randomPart = strtoupper(substr(md5(uniqid()), 0, 4));
            $reference = sprintf('TRX-%s-%s', $date, $randomPart);
            $attempts++;
        }

        return $reference;
    }

    /**
     * Send booking confirmation email
     */
    private function sendConfirmationEmail(Booking $booking): void
    {
        $email = (new Email())
            ->from('noreply@direngine.com')
            ->to($booking->getCustomerEmail())
            ->subject('Confirmation de réservation - ' . $booking->getBookingReference())
            ->html($this->twig->render('emails/booking_confirmation.html.twig', [
                'booking' => $booking,
            ]));

        $this->mailer->send($email);
    }

    /**
     * Confirm a booking (change status from pending to confirmed)
     */
    public function confirmBooking(Booking $booking): void
    {
        if (!$booking->isConfirmable()) {
            throw new \RuntimeException('Cette réservation ne peut pas être confirmée');
        }

        $booking->setStatus('confirmed');
        $this->entityManager->persist($booking);
        $this->entityManager->flush();
    }

    /**
     * Cancel a booking and release seats
     */
    public function cancelBooking(Booking $booking): void
    {
        if (!$booking->isCancellable()) {
            throw new \RuntimeException('Cette réservation ne peut pas être annulée');
        }

        $booking->setStatus('cancelled');
        $this->releaseSeats($booking);
        
        $this->entityManager->persist($booking);
        $this->entityManager->flush();
    }

    /**
     * Mark booking as completed (after travel date has passed)
     */
    public function completeBooking(Booking $booking): void
    {
        $booking->setStatus('completed');
        $this->entityManager->persist($booking);
        $this->entityManager->flush();
    }
}