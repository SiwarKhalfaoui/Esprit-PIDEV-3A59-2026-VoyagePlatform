<?php

namespace App\Entity;

use App\Repository\AccommodationReservationRepository;
use Doctrine\DBAL\Types\Types;
use Doctrine\ORM\Mapping as ORM;

#[ORM\Entity(repositoryClass: AccommodationReservationRepository::class)]
#[ORM\HasLifecycleCallbacks]
class AccommodationReservation
{
    public const STATUS_PENDING   = 'pending';
    public const STATUS_PAID      = 'paid';
    public const STATUS_CONFIRMED = 'confirmed';
    public const STATUS_CANCELLED = 'cancelled';
    public const STATUS_COMPLETED = 'completed';

    public const PAYMENT_CASH    = 'cash';
    public const PAYMENT_VOUCHER = 'voucher';

    #[ORM\Id]
    #[ORM\GeneratedValue]
    #[ORM\Column]
    private ?int $id = null;

    #[ORM\Column(length: 20, unique: true)]
    private ?string $reservationCode = null;

    #[ORM\ManyToOne(inversedBy: 'accommodationReservations')]
    #[ORM\JoinColumn(nullable: false)]
    private ?User $user = null;

    #[ORM\ManyToOne(inversedBy: 'reservations')]
    #[ORM\JoinColumn(nullable: false)]
    private ?Room $room = null;

    #[ORM\Column(type: Types::DATE_MUTABLE)]
    private ?\DateTimeInterface $checkInDate = null;

    #[ORM\Column(type: Types::DATE_MUTABLE)]
    private ?\DateTimeInterface $checkOutDate = null;

    /**
     * ✅ Money stored as DECIMAL in DB, mapped as string in PHP (no float)
     */
    #[ORM\Column(type: Types::DECIMAL, precision: 10, scale: 2)]
    private string $totalPrice = '0.00';

    #[ORM\Column(type: Types::DECIMAL, precision: 10, scale: 2)]
    private string $finalPrice = '0.00';

    #[ORM\Column(length: 20)]
    private string $status = self::STATUS_PENDING;

    #[ORM\Column(length: 20, nullable: true)]
    private ?string $paymentMethod = null;

    #[ORM\ManyToOne]
    private ?VoucherCode $voucherCode = null;

    #[ORM\Column(type: Types::INTEGER)]
    private int $numberOfGuests = 1;

    #[ORM\Column(length: 20, nullable: true)]
    private ?string $guestPhone = null;

    #[ORM\Column(type: Types::TEXT, nullable: true)]
    private ?string $specialRequests = null;

    #[ORM\Column(type: Types::DATETIME_MUTABLE)]
    private ?\DateTimeInterface $createdAt = null;

    #[ORM\Column(type: Types::DATETIME_MUTABLE)]
    private ?\DateTimeInterface $updatedAt = null;

    #[ORM\PrePersist]
    public function setCreatedAtValue(): void
    {
        $this->createdAt = new \DateTime();
        $this->updatedAt = new \DateTime();
        $this->reservationCode = $this->generateReservationCode();

        // If totalPrice not set, calculate it
        if (
            $this->isZeroMoney($this->totalPrice)
            && $this->room !== null
            && $this->checkInDate !== null
            && $this->checkOutDate !== null
        ) {
            $this->calculateTotalPrice();
        }

        // finalPrice defaults to totalPrice
        $this->finalPrice = $this->totalPrice;
    }

    #[ORM\PreUpdate]
    public function setUpdatedAtValue(): void
    {
        $this->updatedAt = new \DateTime();
    }

    private function generateReservationCode(): string
    {
        return 'RES-' . date('Y') . '-' . strtoupper(bin2hex(random_bytes(3)));
    }

    /**
     * Money helpers (string decimal "0.00")
     */
    private function normalizeMoney(float|int|string $value): string
    {
        // Always keep 2 decimals stored as string (ex: "99.90")
        return number_format((float) $value, 2, '.', '');
    }

    private function isZeroMoney(string $value): bool
    {
        // Works with "0", "0.0", "0.00"
        return (float) $value === 0.0;
    }

    public function getId(): ?int
    {
        return $this->id;
    }

    public function getReservationCode(): ?string
    {
        return $this->reservationCode;
    }

    public function setReservationCode(string $reservationCode): static
    {
        $this->reservationCode = $reservationCode;
        return $this;
    }

    public function getUser(): ?User
    {
        return $this->user;
    }

    public function setUser(?User $user): static
    {
        $this->user = $user;
        return $this;
    }

    public function getRoom(): ?Room
    {
        return $this->room;
    }

    public function setRoom(?Room $room): static
    {
        $this->room = $room;
        return $this;
    }

    public function getCheckInDate(): ?\DateTimeInterface
    {
        return $this->checkInDate;
    }

    public function setCheckInDate(\DateTimeInterface $checkInDate): static
    {
        $this->checkInDate = $checkInDate;
        return $this;
    }

    public function getCheckOutDate(): ?\DateTimeInterface
    {
        return $this->checkOutDate;
    }

    public function setCheckOutDate(\DateTimeInterface $checkOutDate): static
    {
        $this->checkOutDate = $checkOutDate;
        return $this;
    }

    /**
     * ✅ Money getters/setters as string (no float)
     */
    public function getTotalPrice(): string
    {
        return $this->totalPrice;
    }

    public function setTotalPrice(string $totalPrice): static
    {
        $this->totalPrice = $this->normalizeMoney($totalPrice);
        return $this;
    }

    public function getFinalPrice(): string
    {
        return $this->finalPrice;
    }

    public function setFinalPrice(string $finalPrice): static
    {
        $this->finalPrice = $this->normalizeMoney($finalPrice);
        return $this;
    }

    /**
     * ✅ Optional helpers for Twig display
     */
    public function getTotalPriceFormatted(): string
    {
        return $this->totalPrice; // already formatted "X.YY"
    }

    public function getFinalPriceFormatted(): string
    {
        return $this->finalPrice; // already formatted "X.YY"
    }

    public function applyVoucher(VoucherCode $voucher): void
    {
        if ($voucher->isValid()) {
            $this->voucherCode = $voucher;

            // If voucher value is float or string, normalize it
            $voucherValue = (float) $voucher->getValue();
            $total        = (float) $this->totalPrice;

            $this->finalPrice = $this->normalizeMoney(max(0, $total - $voucherValue));
        }
    }

    public function getStatus(): string
    {
        return $this->status;
    }

    public function setStatus(string $status): static
    {
        if (!in_array($status, [
            self::STATUS_PENDING,
            self::STATUS_PAID,
            self::STATUS_CONFIRMED,
            self::STATUS_CANCELLED,
            self::STATUS_COMPLETED
        ], true)) {
            throw new \InvalidArgumentException("Invalid status");
        }

        $this->status = $status;
        return $this;
    }

    public function getPaymentMethod(): ?string
    {
        return $this->paymentMethod;
    }

    public function setPaymentMethod(?string $paymentMethod): static
    {
        $this->paymentMethod = $paymentMethod;
        return $this;
    }

    public function getVoucherCode(): ?VoucherCode
    {
        return $this->voucherCode;
    }

    public function setVoucherCode(?VoucherCode $voucherCode): static
    {
        $this->voucherCode = $voucherCode;
        return $this;
    }

    public function getNumberOfGuests(): int
    {
        return $this->numberOfGuests;
    }

    public function setNumberOfGuests(int $numberOfGuests): static
    {
        $this->numberOfGuests = $numberOfGuests;
        return $this;
    }

    public function getGuestPhone(): ?string
    {
        return $this->guestPhone;
    }

    public function setGuestPhone(?string $guestPhone): static
    {
        $this->guestPhone = $guestPhone;
        return $this;
    }

    public function getSpecialRequests(): ?string
    {
        return $this->specialRequests;
    }

    public function setSpecialRequests(?string $specialRequests): static
    {
        $this->specialRequests = $specialRequests;
        return $this;
    }

    public function getCreatedAt(): ?\DateTimeInterface
    {
        return $this->createdAt;
    }

    public function setCreatedAt(\DateTimeInterface $createdAt): static
    {
        $this->createdAt = $createdAt;
        return $this;
    }

    public function getUpdatedAt(): ?\DateTimeInterface
    {
        return $this->updatedAt;
    }

    public function setUpdatedAt(\DateTimeInterface $updatedAt): static
    {
        $this->updatedAt = $updatedAt;
        return $this;
    }

    /**
     * ✅ Calculates totalPrice as decimal string with 2 decimals
     *
     * IMPORTANT:
     * - Assumes Room::getPrice() returns a number (float/int/string) representing currency units (ex: 99.99)
     */
    public function calculateTotalPrice(): void
    {
        if ($this->checkInDate && $this->checkOutDate && $this->room) {
            $nights = $this->checkInDate->diff($this->checkOutDate)->days;

            $pricePerNight = (float) $this->room->getPrice();
            $total = $nights * $pricePerNight;

            $this->totalPrice = $this->normalizeMoney($total);

            // If you want finalPrice always follow total when recalculating:
            if ($this->voucherCode === null) {
                $this->finalPrice = $this->totalPrice;
            }
        }
    }

    public function getNumberOfNights(): int
    {
        if ($this->checkInDate && $this->checkOutDate) {
            return $this->checkInDate->diff($this->checkOutDate)->days;
        }
        return 0;
    }

    public function overlaps(\DateTimeInterface $checkIn, \DateTimeInterface $checkOut): bool
    {
        return $this->checkInDate < $checkOut && $checkIn < $this->checkOutDate;
    }
}