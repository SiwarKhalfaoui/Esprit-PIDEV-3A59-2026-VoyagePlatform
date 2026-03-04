<?php

namespace App\Entity;

use App\Repository\ReservationRepository;
use Doctrine\DBAL\Types\Types;
use Doctrine\ORM\Mapping as ORM;

#[ORM\Entity(repositoryClass: ReservationRepository::class)]
class Reservation
{
    #[ORM\Id]
    #[ORM\GeneratedValue]
    #[ORM\Column]
    private ?int $id = null;

    #[ORM\ManyToOne]
    #[ORM\JoinColumn(nullable: false)]
    private ?Trip $Trip = null;

    #[ORM\ManyToOne]
    #[ORM\JoinColumn(nullable: false)]
    private ?User $user = null;

    #[ORM\Column]
    private ?\DateTimeImmutable $dateReservation = null;

    #[ORM\Column(length: 20)]
    private ?string $status = null;

    #[ORM\Column]
    private ?int $nbPersons = null;

    /**
     * ✅ FIX: money stored as DECIMAL instead of float
     */
    #[ORM\Column(type: Types::DECIMAL, precision: 10, scale: 2)]
    private string $totalPrice = '0.00';

    #[ORM\Column(length: 20)]
    private ?string $paymentMethod = null;

    /**
     * Normalize money value
     */
    private function normalizeMoney(float|int|string $value): string
    {
        return number_format((float)$value, 2, '.', '');
    }

    public function getId(): ?int
    {
        return $this->id;
    }

    public function getTrip(): ?Trip
    {
        return $this->Trip;
    }

    public function setTrip(?Trip $Trip): static
    {
        $this->Trip = $Trip;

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

    public function getDateReservation(): ?\DateTimeImmutable
    {
        return $this->dateReservation;
    }

    public function setDateReservation(\DateTimeImmutable $dateReservation): static
    {
        $this->dateReservation = $dateReservation;

        return $this;
    }

    public function getStatus(): ?string
    {
        return $this->status;
    }

    public function setStatus(string $status): static
    {
        $this->status = $status;

        return $this;
    }

    public function getNbPersons(): ?int
    {
        return $this->nbPersons;
    }

    public function setNbPersons(int $nbPersons): static
    {
        $this->nbPersons = $nbPersons;

        return $this;
    }

    /**
     * ✅ Return price as string
     */
    public function getTotalPrice(): string
    {
        return $this->totalPrice;
    }

    /**
     * ✅ Set price safely
     */
    public function setTotalPrice(string|float|int $totalPrice): static
    {
        $this->totalPrice = $this->normalizeMoney($totalPrice);

        return $this;
    }

    /**
     * Optional helper for display
     */
    public function getTotalPriceAsFloat(): float
    {
        return (float) $this->totalPrice;
    }

    public function getPaymentMethod(): ?string
    {
        return $this->paymentMethod;
    }

    public function setPaymentMethod(string $paymentMethod): static
    {
        $this->paymentMethod = $paymentMethod;

        return $this;
    }
}