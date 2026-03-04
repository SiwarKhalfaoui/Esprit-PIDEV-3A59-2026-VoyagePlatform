<?php

namespace App\Entity;

use Doctrine\ORM\Mapping as ORM;

#[ORM\Entity]
#[ORM\HasLifecycleCallbacks]
#[ORM\Table(name: 'tour_view')]
class TourView
{
    #[ORM\Id]
    #[ORM\GeneratedValue]
    #[ORM\Column]
    private ?int $id = null;

    #[ORM\ManyToOne(targetEntity: Tour::class, inversedBy: 'tourViews')]
    #[ORM\JoinColumn(nullable: false, onDelete: 'CASCADE')]
    private ?Tour $tour = null;

    // IP address to prevent same-user inflation
    #[ORM\Column(length: 45, nullable: true)]
    private ?string $ipAddress = null;

    // Session ID as fallback (IPv6 can be unreliable)
    #[ORM\Column(length: 128, nullable: true)]
    private ?string $sessionId = null;

    #[ORM\Column(type: 'datetime_immutable')]
    private ?\DateTimeImmutable $viewedAt = null;

    public function __construct()
    {
        $this->viewedAt = new \DateTimeImmutable();
    }

    #[ORM\PrePersist]
    public function onCreate(): void
    {
        $this->viewedAt ??= new \DateTimeImmutable();
    }

    // ── Getters / Setters ──────────────────────────────────────────────────

    public function getId(): ?int { return $this->id; }

    public function getTour(): ?Tour { return $this->tour; }
    public function setTour(?Tour $v): static { $this->tour = $v; return $this; }

    public function getIpAddress(): ?string { return $this->ipAddress; }
    public function setIpAddress(?string $v): static { $this->ipAddress = $v; return $this; }

    public function getSessionId(): ?string { return $this->sessionId; }
    public function setSessionId(?string $v): static { $this->sessionId = $v; return $this; }

    public function getViewedAt(): ?\DateTimeImmutable { return $this->viewedAt; }
}
