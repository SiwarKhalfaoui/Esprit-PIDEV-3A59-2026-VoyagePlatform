<?php

namespace App\Entity;

use Doctrine\ORM\Mapping as ORM;

#[ORM\Entity]
#[ORM\HasLifecycleCallbacks]
#[ORM\Table(name: 'message_tour')]
class MessageTour
{
    #[ORM\Id]
    #[ORM\GeneratedValue]
    #[ORM\Column]
    private ?int $id = null;

    #[ORM\ManyToOne(targetEntity: BookingTour::class, inversedBy: 'messages')]
    #[ORM\JoinColumn(nullable: false, onDelete: 'CASCADE')]
    private ?BookingTour $bookingTour = null;

    // 'guide' or 'traveler'
    #[ORM\Column(length: 20)]
    private string $senderType = 'traveler';

    #[ORM\Column(length: 150)]
    private string $senderName = '';

    #[ORM\Column(type: 'text')]
    private string $content = '';

    #[ORM\Column]
    private bool $isRead = false;

    #[ORM\Column(type: 'datetime_immutable')]
    private ?\DateTimeImmutable $createdAt = null;

    public function __construct()
    {
        $this->createdAt = new \DateTimeImmutable();
    }

    #[ORM\PrePersist]
    public function onPrePersist(): void
    {
        $this->createdAt ??= new \DateTimeImmutable();
    }

    public function getId(): ?int { return $this->id; }
    public function getBookingTour(): ?BookingTour { return $this->bookingTour; }
    public function setBookingTour(?BookingTour $bookingTour): static { $this->bookingTour = $bookingTour; return $this; }
    public function getSenderType(): string { return $this->senderType; }
    public function setSenderType(string $senderType): static { $this->senderType = $senderType; return $this; }
    public function getSenderName(): string { return $this->senderName; }
    public function setSenderName(string $senderName): static { $this->senderName = $senderName; return $this; }
    public function getContent(): string { return $this->content; }
    public function setContent(string $content): static { $this->content = $content; return $this; }
    public function isRead(): bool { return $this->isRead; }
    public function setIsRead(bool $isRead): static { $this->isRead = $isRead; return $this; }
    public function getCreatedAt(): ?\DateTimeImmutable { return $this->createdAt; }
}
