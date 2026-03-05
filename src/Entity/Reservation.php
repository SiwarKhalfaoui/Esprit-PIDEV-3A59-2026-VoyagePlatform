<?php

namespace App\Entity;

use App\Repository\ReservationRepository;
use Doctrine\DBAL\Types\Types;
use Doctrine\ORM\Mapping as ORM;
use Symfony\Component\Validator\Constraints as Assert;
use Symfony\Component\Validator\Context\ExecutionContextInterface;

#[ORM\Entity(repositoryClass: ReservationRepository::class)]
class Reservation
{
    #[ORM\Id]
    #[ORM\GeneratedValue]
    #[ORM\Column]
    private ?int $id = null;

    #[ORM\ManyToOne]
    #[ORM\JoinColumn(nullable: false)]
    #[Assert\NotNull(message: "Veuillez choisir un voyage.")]
    private ?Trip $Trip = null;

    #[ORM\ManyToOne]
    #[ORM\JoinColumn(nullable: false)]
    private ?User $user = null;

    #[ORM\Column]
    private ?\DateTimeImmutable $dateReservation = null;

    #[ORM\Column(length: 20)]
    private ?string $status = null;

    #[ORM\Column]
    #[Assert\NotNull(message: "Veuillez indiquer un nombre.")]
    #[Assert\Positive(message: "Le nombre doit être supérieur à 0.")]
    #[Assert\LessThanOrEqual(value: 10, message: "Maximum 10 personnes par réservation.")]
    private ?int $nbPersons = null;

    /**
     * ✅ FIX: money stored as DECIMAL instead of float
     */
    #[ORM\Column(type: Types::DECIMAL, precision: 10, scale: 2)]
    private string $totalPrice = '0.00';

    #[ORM\Column(length: 20)]
    #[Assert\NotBlank(message: "Le mode de paiement est obligatoire.")]
    #[Assert\Choice(choices: ['card', 'paypal', 'cash'], message: "Méthode de paiement invalide.")]
    private ?string $paymentMethod = null;

    public function getId(): ?int { return $this->id; }
    public function getTrip(): ?Trip { return $this->Trip; }
    public function setTrip(?Trip $Trip): static { $this->Trip = $Trip; return $this; }
    public function getUser(): ?User { return $this->user; }
    public function setUser(?User $user): static { $this->user = $user; return $this; }
    public function getDateReservation(): ?\DateTimeImmutable { return $this->dateReservation; }
    public function setDateReservation(\DateTimeImmutable $dateReservation): static { $this->dateReservation = $dateReservation; return $this; }
    public function getStatus(): ?string { return $this->status; }
    public function setStatus(string $status): static { $this->status = $status; return $this; }
    public function getNbPersons(): ?int { return $this->nbPersons; }
    public function setNbPersons(int $nbPersons): static { $this->nbPersons = $nbPersons; return $this; }
    public function getTotalPrice(): ?float { return $this->totalPrice; }
    public function setTotalPrice(float $totalPrice): static { $this->totalPrice = $totalPrice; return $this; }
    public function getPaymentMethod(): ?string { return $this->paymentMethod; }
    public function setPaymentMethod(string $paymentMethod): static { $this->paymentMethod = $paymentMethod; return $this; }

    #[Assert\Callback]
    public function validateReservation(ExecutionContextInterface $context): void
    {
        if ($this->Trip && $this->nbPersons) {
            $expected = $this->Trip->getPrice() * $this->nbPersons;

            // Skip if controller hasn't computed it yet
            if ($this->totalPrice === null) {
                return;
            }

            // Float tolerance of 1 cent
            if (abs($this->totalPrice - $expected) > 0.01) {
                $context->buildViolation("Le prix total n'est pas correct.")
                    ->atPath('totalPrice')
                    ->addViolation();
            }

            // Optional: capacity rule (if Trip provides it)
            if (method_exists($this->Trip, 'getAvailableSeats')) {
                if ($this->nbPersons > $this->Trip->getAvailableSeats()) {
                    $context->buildViolation(
                        "Il reste seulement " . $this->Trip->getAvailableSeats() . " places."
                    )->atPath('nbPersons')->addViolation();
                }
            }
        }
    }
}