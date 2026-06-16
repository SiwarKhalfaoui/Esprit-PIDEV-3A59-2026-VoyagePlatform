<?php

namespace App\Entity;

use App\Repository\BookingRepository;
use Doctrine\DBAL\Types\Types;
use Doctrine\ORM\Mapping as ORM;
use Symfony\Component\Validator\Constraints as Assert;

#[ORM\Entity(repositoryClass: BookingRepository::class)]
#[ORM\HasLifecycleCallbacks]
class Booking
{
    #[ORM\Id]
    #[ORM\GeneratedValue]
    #[ORM\Column]
    private ?int $id = null;

    /**
     * Unique booking reference code (e.g., "TRX-20260210-A7B2")
     */
    #[ORM\Column(length: 50, unique: true)]
    private ?string $bookingReference = null;

    /**
     * Related transport
     */
    #[ORM\ManyToOne(targetEntity: Transport::class)]
    #[ORM\JoinColumn(nullable: false)]
    private ?Transport $transport = null;

    /**
     * Specific schedule selected for this booking
     */
    #[ORM\ManyToOne(targetEntity: TransportSchedule::class)]
    #[ORM\JoinColumn(nullable: false)]
    private ?TransportSchedule $schedule = null;

    /**
     * Customer full name
     */
    #[ORM\Column(length: 255)]
    #[Assert\NotBlank(message: "Le nom complet est obligatoire")]
    #[Assert\Length(
        min: 3,
        max: 255,
        minMessage: "Le nom doit contenir au moins {{ limit }} caractères",
        maxMessage: "Le nom ne peut pas dépasser {{ limit }} caractères"
    )]
    private ?string $customerName = null;

    /**
     * Customer email
     */
    #[ORM\Column(length: 255)]
    #[Assert\NotBlank(message: "L'email est obligatoire")]
    #[Assert\Email(message: "L'email {{ value }} n'est pas valide")]
    private ?string $customerEmail = null;

    /**
     * Customer phone number
     */
    #[ORM\Column(length: 50)]
    #[Assert\NotBlank(message: "Le numéro de téléphone est obligatoire")]
    #[Assert\Regex(
        pattern: "/^[+]?[(]?[0-9]{1,4}[)]?[-\s\.]?[(]?[0-9]{1,4}[)]?[-\s\.]?[0-9]{1,9}$/",
        message: "Numéro de téléphone invalide"
    )]
    private ?string $customerPhone = null;

    /**
     * Number of passengers for this booking
     */
    #[ORM\Column]
    #[Assert\NotBlank(message: "Le nombre de passagers est obligatoire")]
    #[Assert\Positive(message: "Le nombre de passagers doit être positif")]
    #[Assert\Range(
        min: 1,
        max: 50,
        notInRangeMessage: 'Le nombre de passagers doit être entre {{ min }} et {{ max }}'
    )]
    private ?int $numberOfPassengers = null;

    /**
     * Total price for this booking (calculated: transport price × passengers)
     */
    #[ORM\Column(type: Types::DECIMAL, precision: 10, scale: 2)]
    #[Assert\NotBlank(message: "Le prix total est obligatoire")]
    #[Assert\Positive(message: "Le prix doit être positif")]
    private ?string $totalPrice = null;

    /**
     * Booking status
     */
    #[ORM\Column(length: 50)]
    #[Assert\NotBlank(message: "Le statut est obligatoire")]
    #[Assert\Choice(
        choices: ['pending', 'confirmed', 'cancelled', 'completed'],
        message: 'Statut invalide'
    )]
    private ?string $status = 'pending';

    /**
     * Optional special requests from customer
     */
    #[ORM\Column(type: Types::TEXT, nullable: true)]
    #[Assert\Length(
        max: 1000,
        maxMessage: "Les demandes spéciales ne peuvent pas dépasser {{ limit }} caractères"
    )]
    private ?string $specialRequests = null;

    /**
     * Timestamps
     */
    #[ORM\Column]
    private ?\DateTimeImmutable $createdAt = null;

    #[ORM\Column(nullable: true)]
    private ?\DateTimeImmutable $updatedAt = null;

    /**
     * Stripe Checkout Session ID
     */
    #[ORM\Column(length: 255, nullable: true)]
    private ?string $stripeSessionId = null;

    /**
     * Date/time of confirmed Stripe payment
     */
    #[ORM\Column(nullable: true)]
    private ?\DateTimeImmutable $paidAt = null;

    public function __construct()
    {
        $this->createdAt = new \DateTimeImmutable();
        $this->status = 'pending';
    }

    #[ORM\PrePersist]
    public function setCreatedAtValue(): void
    {
        if ($this->createdAt === null) {
            $this->createdAt = new \DateTimeImmutable();
        }
    }

    #[ORM\PreUpdate]
    public function setUpdatedAtValue(): void
    {
        $this->updatedAt = new \DateTimeImmutable();
    }

    // Getters and Setters

    public function getId(): ?int
    {
        return $this->id;
    }

    public function getBookingReference(): ?string
    {
        return $this->bookingReference;
    }

    public function setBookingReference(string $bookingReference): static
    {
        $this->bookingReference = $bookingReference;
        return $this;
    }

    public function getTransport(): ?Transport
    {
        return $this->transport;
    }

    public function setTransport(?Transport $transport): static
    {
        $this->transport = $transport;
        return $this;
    }

    public function getSchedule(): ?TransportSchedule
    {
        return $this->schedule;
    }

    public function setSchedule(?TransportSchedule $schedule): static
    {
        $this->schedule = $schedule;
        return $this;
    }

    public function getCustomerName(): ?string
    {
        return $this->customerName;
    }

    public function setCustomerName(string $customerName): static
    {
        $this->customerName = $customerName;
        return $this;
    }

    public function getCustomerEmail(): ?string
    {
        return $this->customerEmail;
    }

    public function setCustomerEmail(string $customerEmail): static
    {
        $this->customerEmail = $customerEmail;
        return $this;
    }

    public function getCustomerPhone(): ?string
    {
        return $this->customerPhone;
    }

    public function setCustomerPhone(string $customerPhone): static
    {
        $this->customerPhone = $customerPhone;
        return $this;
    }

    public function getNumberOfPassengers(): ?int
    {
        return $this->numberOfPassengers;
    }

    public function setNumberOfPassengers(int $numberOfPassengers): static
    {
        $this->numberOfPassengers = $numberOfPassengers;
        return $this;
    }

    public function getTotalPrice(): ?string
    {
        return $this->totalPrice;
    }

    public function setTotalPrice(string $totalPrice): static
    {
        $this->totalPrice = $totalPrice;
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

    public function getSpecialRequests(): ?string
    {
        return $this->specialRequests;
    }

    public function setSpecialRequests(?string $specialRequests): static
    {
        $this->specialRequests = $specialRequests;
        return $this;
    }

    public function getCreatedAt(): ?\DateTimeImmutable
    {
        return $this->createdAt;
    }

    public function setCreatedAt(\DateTimeImmutable $createdAt): static
    {
        $this->createdAt = $createdAt;
        return $this;
    }

    public function getUpdatedAt(): ?\DateTimeImmutable
    {
        return $this->updatedAt;
    }

    public function setUpdatedAt(?\DateTimeImmutable $updatedAt): static
    {
        $this->updatedAt = $updatedAt;
        return $this;
    }

    public function getStripeSessionId(): ?string
    {
        return $this->stripeSessionId;
    }

    public function setStripeSessionId(?string $stripeSessionId): static
    {
        $this->stripeSessionId = $stripeSessionId;
        return $this;
    }

    public function getPaidAt(): ?\DateTimeImmutable
    {
        return $this->paidAt;
    }

    public function setPaidAt(?\DateTimeImmutable $paidAt): static
    {
        $this->paidAt = $paidAt;
        return $this;
    }

    // Helper Methods

    /**
     * Get human-readable status label in French
     */
    public function getStatusLabel(): string
    {
        return match($this->status) {
            'pending' => 'En attente',
            'confirmed' => 'Confirmée',
            'cancelled' => 'Annulée',
            'completed' => 'Terminée',
            default => $this->status
        };
    }

    /**
     * Get status badge color for UI
     */
    public function getStatusBadgeClass(): string
    {
        return match($this->status) {
            'pending' => 'warning',
            'confirmed' => 'success',
            'cancelled' => 'danger',
            'completed' => 'info',
            default => 'secondary'
        };
    }

    /**
     * Check if booking can be cancelled
     */
    public function isCancellable(): bool
    {
        return in_array($this->status, ['pending', 'confirmed'])
            && $this->schedule->getDepartureDate() > new \DateTime();
    }

    /**
     * Check if booking can be confirmed
     */
    public function isConfirmable(): bool
    {
        return $this->status === 'pending';
    }

    /**
     * Get formatted travel date and time
     */
    public function getTravelInfo(): string
    {
        if (!$this->schedule) {
            return 'N/A';
        }

        return sprintf(
            '%s à %s',
            $this->schedule->getDepartureDate()->format('d/m/Y'),
            $this->schedule->getDepartureTime()->format('H:i')
        );
    }
}