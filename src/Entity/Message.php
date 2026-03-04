<?php

namespace App\Entity;

use Doctrine\ORM\Mapping as ORM;
use Symfony\Component\Validator\Constraints as Assert;

#[ORM\Entity]
#[ORM\HasLifecycleCallbacks]
#[ORM\Table(name: 'message')]
class Message
{
    public const SENDER_GUIDE    = 'guide';
    public const SENDER_TRAVELER = 'traveler';

    #[ORM\Id]
    #[ORM\GeneratedValue]
    #[ORM\Column]
    private ?int $id = null;

    #[ORM\ManyToOne(targetEntity: BookingTour::class, inversedBy: 'messages')]
    #[ORM\JoinColumn(nullable: false, onDelete: 'CASCADE')]
    private ?BookingTour $booking = null;

    // ── Sender type: 'guide' or 'traveler' — no User table needed ──────────

    #[ORM\Column(length: 10)]
    #[Assert\Choice(choices: [self::SENDER_GUIDE, self::SENDER_TRAVELER], message: 'Invalid sender type.')]
    private string $senderType = self::SENDER_TRAVELER;

    #[ORM\Column(length: 150)]
    #[Assert\NotBlank(message: 'Sender name is required.')]
    private ?string $senderName = null;

    #[ORM\Column(type: 'text')]
    #[Assert\NotBlank(message: 'Message cannot be empty.')]
    #[Assert\Length(max: 5000)]
    private ?string $content = null;

    #[ORM\Column(type: 'datetime_immutable')]
    private ?\DateTimeImmutable $createdAt = null;

    // Whether the recipient has read this message
    #[ORM\Column(type: 'boolean', options: ['default' => false])]
    private bool $isRead = false;

    public function __construct()
    {
        $this->createdAt = new \DateTimeImmutable();
    }

    #[ORM\PrePersist]
    public function onCreate(): void
    {
        $this->createdAt ??= new \DateTimeImmutable();
    }

    // ── Getters / Setters ──────────────────────────────────────────────────

    public function getId(): ?int { return $this->id; }

    public function getBooking(): ?BookingTour { return $this->booking; }
    public function setBooking(?BookingTour $v): static { $this->booking = $v; return $this; }

    public function getSenderType(): string { return $this->senderType; }
    public function setSenderType(string $v): static { $this->senderType = $v; return $this; }

    public function getSenderName(): ?string { return $this->senderName; }
    public function setSenderName(string $v): static { $this->senderName = trim(strip_tags($v)); return $this; }

    public function getContent(): ?string { return $this->content; }
    public function setContent(string $v): static { $this->content = trim($v); return $this; }

    public function getCreatedAt(): ?\DateTimeImmutable { return $this->createdAt; }

    public function isRead(): bool { return $this->isRead; }
    public function setIsRead(bool $v): static { $this->isRead = $v; return $this; }

    public function isFromGuide(): bool { return $this->senderType === self::SENDER_GUIDE; }
    public function isFromTraveler(): bool { return $this->senderType === self::SENDER_TRAVELER; }
}
