<?php

namespace App\Entity;

use Doctrine\Common\Collections\ArrayCollection;
use Doctrine\Common\Collections\Collection;
use Doctrine\ORM\Mapping as ORM;

#[ORM\Entity]
#[ORM\HasLifecycleCallbacks]
#[ORM\Table(name: 'booking_tour')]
class BookingTour
{
    #[ORM\Id]
    #[ORM\GeneratedValue]
    #[ORM\Column]
    private ?int $id = null;

 
#[ORM\ManyToOne(targetEntity: Tour::class, inversedBy: 'bookings')]
#[ORM\JoinColumn(nullable: false, onDelete: 'CASCADE')]
private ?Tour $tour = null;
#[ORM\ManyToOne(targetEntity: Guide::class, inversedBy: 'bookings')]
    #[ORM\JoinColumn(nullable: true)]
    private ?Guide $guide = null;

#[ORM\ManyToOne(targetEntity: GuideAvailability::class, inversedBy: 'bookings')]
    #[ORM\JoinColumn(nullable: true)]
    private ?GuideAvailability $availability = null;

    #[ORM\Column(length: 150)]
    private ?string $travelerName = null;

    #[ORM\Column(length: 150)]
    private ?string $travelerEmail = null;

    #[ORM\Column(length: 30, nullable: true)]
    private ?string $travelerPhone = null;

    #[ORM\Column]
    private int $numberOfPeople = 1;

    #[ORM\Column(type: 'decimal', precision: 10, scale: 2)]
    private string $totalPrice = '0.00';

    #[ORM\Column(length: 20)]
    private string $status = 'pending';

    // UUID used as private meeting link
    #[ORM\Column(length: 64, unique: true, nullable: true)]
    private ?string $meetingLink = null;

    #[ORM\Column(type: 'datetime_immutable', nullable: true)]
    private ?\DateTimeImmutable $meetingLinkExpiresAt = null;

    #[ORM\Column(type: 'datetime_immutable')]
    private ?\DateTimeImmutable $createdAt = null;

    #[ORM\OneToMany(mappedBy: 'bookingTour', targetEntity: MessageTour::class, cascade: ['persist', 'remove'], orphanRemoval: true)]
    #[ORM\OrderBy(['createdAt' => 'ASC'])]
    private Collection $messages;

    public function __construct()
    {
        $this->messages  = new ArrayCollection();
        $this->createdAt = new \DateTimeImmutable();
    }

    #[ORM\PrePersist]
    public function onPrePersist(): void
    {
        $this->createdAt ??= new \DateTimeImmutable();
        if (!$this->meetingLink) {
            $this->meetingLink = bin2hex(random_bytes(16));
        }
        if (!$this->meetingLinkExpiresAt) {
            $this->meetingLinkExpiresAt = new \DateTimeImmutable('+7 days');
        }
    }

    public function isMeetingLinkValid(): bool
    {
        return $this->meetingLinkExpiresAt && $this->meetingLinkExpiresAt > new \DateTimeImmutable();
    }

    // Getters & setters
    public function getId(): ?int { return $this->id; }
    public function getTour(): ?Tour { return $this->tour; }
    public function setTour(?Tour $tour): static { $this->tour = $tour; return $this; }
    public function getGuide(): ?Guide { return $this->guide; }
    public function setGuide(?Guide $guide): static { $this->guide = $guide; return $this; }
    public function getAvailability(): ?GuideAvailability { return $this->availability; }
    public function setAvailability(?GuideAvailability $availability): static { $this->availability = $availability; return $this; }
    public function getTravelerName(): ?string { return $this->travelerName; }
    public function setTravelerName(string $travelerName): static { $this->travelerName = $travelerName; return $this; }
    public function getTravelerEmail(): ?string { return $this->travelerEmail; }
    public function setTravelerEmail(string $travelerEmail): static { $this->travelerEmail = $travelerEmail; return $this; }
    public function getTravelerPhone(): ?string { return $this->travelerPhone; }
    public function setTravelerPhone(?string $travelerPhone): static { $this->travelerPhone = $travelerPhone; return $this; }
    public function getNumberOfPeople(): int { return $this->numberOfPeople; }
    public function setNumberOfPeople(int $numberOfPeople): static { $this->numberOfPeople = $numberOfPeople; return $this; }
    public function getTotalPrice(): string { return $this->totalPrice; }
    public function setTotalPrice(string $totalPrice): static { $this->totalPrice = $totalPrice; return $this; }
    public function getStatus(): string { return $this->status; }
    public function setStatus(string $status): static { $this->status = $status; return $this; }
    public function getMeetingLink(): ?string { return $this->meetingLink; }
    public function setMeetingLink(?string $meetingLink): static { $this->meetingLink = $meetingLink; return $this; }
    public function getMeetingLinkExpiresAt(): ?\DateTimeImmutable { return $this->meetingLinkExpiresAt; }
    public function setMeetingLinkExpiresAt(?\DateTimeImmutable $dt): static { $this->meetingLinkExpiresAt = $dt; return $this; }
    public function getCreatedAt(): ?\DateTimeImmutable { return $this->createdAt; }
    public function getMessages(): Collection { return $this->messages; }
    public function addMessage(MessageTour $message): static
    {
        if (!$this->messages->contains($message)) { $this->messages->add($message); $message->setBookingTour($this); }
        return $this;
    }
    public function removeMessage(MessageTour $message): static
    {
        if ($this->messages->removeElement($message) && $message->getBookingTour() === $this) { $message->setBookingTour(null); }
        return $this;
    }
}
