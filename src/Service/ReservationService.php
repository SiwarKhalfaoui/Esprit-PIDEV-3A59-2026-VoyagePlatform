<?php

namespace App\Service;

use App\Entity\AccommodationReservation;
use App\Entity\Room;
use App\Entity\User;
use App\Entity\VoucherCode;
use App\Repository\VoucherCodeRepository;
use Doctrine\ORM\EntityManagerInterface;

class ReservationService
{
    public function __construct(
        private EntityManagerInterface $em,
        private VoucherCodeRepository $voucherRepo
    ) {}

    /**
     * Calculate total price (nights × room price)
     */
    public function calculateTotalPrice(Room $room, \DateTimeInterface $checkIn, \DateTimeInterface $checkOut): float
    {
        if ($checkOut <= $checkIn) {
            throw new \RuntimeException('Check-out must be after check-in.');
        }

        $nights = max(1, (int) $checkIn->diff($checkOut)->days);
        $pricePerNight = (float) $room->getPrice();

        return round($nights * $pricePerNight, 2);
    }

    /**
     * Validate date range
     */
    public function validateDates(\DateTimeInterface $checkIn, \DateTimeInterface $checkOut): void
    {
        if ($checkOut <= $checkIn) {
            throw new \RuntimeException('Check-out date must be after check-in date.');
        }
    }

    /**
     * Apply voucher if valid
     * Returns true if voucher was applied, false if invalid/not found
     */
    public function applyVoucher(AccommodationReservation $reservation, string $voucherCode): bool
    {
        if (empty($voucherCode)) {
            return false;
        }

        $voucher = $this->voucherRepo->findOneBy(['code' => strtoupper($voucherCode)]);

        if (!$voucher || !$voucher->isValid()) {
            return false;
        }

        $reservation->applyVoucher($voucher);
        return true;
    }

    /**
     * Create reservation with all fields set
     */
    public function createReservation(
        Room $room,
        User $user,
        \DateTimeInterface $checkIn,
        \DateTimeInterface $checkOut,
        int $numberOfGuests,
        string $paymentMethod = AccommodationReservation::PAYMENT_CASH,
        ?string $guestPhone = null,
        ?string $specialRequests = null,
        ?string $voucherCode = null
    ): AccommodationReservation {
        // Validate inputs
        $this->validateDates($checkIn, $checkOut);
        if ($numberOfGuests < 1) {
            $numberOfGuests = 1;
        }

        // Calculate price
        $totalPrice = $this->calculateTotalPrice($room, $checkIn, $checkOut);

        // Create reservation
        $reservation = new AccommodationReservation();
        $reservation->setUser($user);
        $reservation->setRoom($room);
        $reservation->setCheckInDate($checkIn);
        $reservation->setCheckOutDate($checkOut);
        $reservation->setNumberOfGuests($numberOfGuests);
        $reservation->setGuestPhone($guestPhone !== '' && $guestPhone !== null ? $guestPhone : null);
        $reservation->setSpecialRequests($specialRequests !== '' && $specialRequests !== null ? $specialRequests : null);
        $reservation->setPaymentMethod($paymentMethod);
        $reservation->setTotalPrice((string) $totalPrice);
        $reservation->setFinalPrice((string) $totalPrice);

        // Apply voucher if payment method is voucher
        if ($paymentMethod === AccommodationReservation::PAYMENT_VOUCHER) {
            $voucherApplied = $this->applyVoucher($reservation, (string) $voucherCode);
            if ($voucherApplied) {
                $reservation->setStatus(AccommodationReservation::STATUS_CONFIRMED);
            } else {
                // Voucher invalid: fallback to cash payment
                $reservation->setPaymentMethod(AccommodationReservation::PAYMENT_CASH);
                $reservation->setStatus(AccommodationReservation::STATUS_PENDING);
                $reservation->setFinalPrice((string) $totalPrice);
            }
        } else {
            $reservation->setStatus(AccommodationReservation::STATUS_PENDING);
        }

        // Persist and flush
        $this->em->persist($reservation);
        $this->em->flush();

        return $reservation;
    }

    /**
     * Check if a reservation can be cancelled
     */
    public function canCancel(AccommodationReservation $reservation): bool
    {
        $status = $reservation->getStatus();

        // Can only cancel pending, paid, or confirmed
        if (!in_array($status, [
            AccommodationReservation::STATUS_PENDING,
            AccommodationReservation::STATUS_PAID,
            AccommodationReservation::STATUS_CONFIRMED
        ], true)) {
            return false;
        }

        // Check if check-in is at least 10 days away
        $checkInDate = $reservation->getCheckInDate();
        $today = new \DateTime('today');

        if ($checkInDate <= $today) {
            return false;
        }

        $daysUntilCheckIn = $today->diff($checkInDate)->days;

        return $daysUntilCheckIn >= 10;
    }

    /**
     * Get cancellation info (deadline, refund percentage, amount)
     */
    public function getCancellationInfo(AccommodationReservation $reservation): array|null
    {
        if (!$this->canCancel($reservation)) {
            return null;
        }

        $checkInDate = $reservation->getCheckInDate();
        $today = new \DateTime('today');
        $daysUntilCheckIn = $today->diff($checkInDate)->days;

        $cancelDeadline = (clone $checkInDate)->modify('-10 days');
        $refundPercentage = 70;
        $refundAmount = (float) $reservation->getFinalPrice() * ($refundPercentage / 100);

        return [
            'canCancel' => true,
            'daysUntilCheckIn' => $daysUntilCheckIn,
            'cancelDeadline' => $cancelDeadline,
            'refundPercentage' => $refundPercentage,
            'refundAmount' => round($refundAmount, 2),
            'isPaid' => in_array($reservation->getStatus(), [
                AccommodationReservation::STATUS_PAID,
                AccommodationReservation::STATUS_CONFIRMED
            ], true),
        ];
    }

    /**
     * Cancel a reservation
     */
    public function cancelReservation(AccommodationReservation $reservation): void
    {
        if (!$this->canCancel($reservation)) {
            throw new \RuntimeException('This reservation cannot be cancelled.');
        }

        $reservation->setStatus(AccommodationReservation::STATUS_CANCELLED);
        $this->em->flush();
    }

    /**
     * Get number of nights
     */
    public function getNumberOfNights(\DateTimeInterface $checkIn, \DateTimeInterface $checkOut): int
    {
        return max(1, (int) $checkIn->diff($checkOut)->days);
    }
}
