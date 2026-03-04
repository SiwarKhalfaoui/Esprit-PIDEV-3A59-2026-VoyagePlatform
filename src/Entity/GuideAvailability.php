<?php

namespace App\Entity;

use App\Repository\GuideAvailabilityRepository;
use Doctrine\Common\Collections\ArrayCollection;
use Doctrine\Common\Collections\Collection;
use Doctrine\ORM\Mapping as ORM;
use Symfony\Component\Validator\Constraints as Assert;

#[ORM\Entity(repositoryClass: GuideAvailabilityRepository::class)]
#[ORM\Table(name: 'guide_availability')]
class GuideAvailability
{
    #[ORM\Id]
    #[ORM\GeneratedValue]
    #[ORM\Column]
    private ?int $id = null;

    #[ORM\ManyToOne(targetEntity: Guide::class, inversedBy: 'availabilities')]
    #[ORM\JoinColumn(nullable: false, onDelete: 'CASCADE')]
    private ?Guide $guide = null;

    #[ORM\Column(type: 'date_immutable')]
    #[Assert\NotNull(message: 'Date is required.')]
    private ?\DateTimeImmutable $date = null;

    #[ORM\Column(type: 'time_immutable')]
    #[Assert\NotNull(message: 'Start time is required.')]
    private ?\DateTimeImmutable $startTime = null;

    #[ORM\Column(type: 'time_immutable')]
    #[Assert\NotNull(message: 'End time is required.')]
    private ?\DateTimeImmutable $endTime = null;

    #[ORM\Column(type: 'integer', options: ['default' => 1])]
    #[Assert\Positive(message: 'Max people must be > 0.')]
    private int $maxPeople = 1;

    #[ORM\Column(type: 'boolean', options: ['default' => true])]
    private bool $isAvailable = true;

    // Bookings that use this slot
    #[ORM\OneToMany(mappedBy: 'availability', targetEntity: BookingTour::class)]
    private Collection $bookings;

    public function __construct()
    {
        $this->bookings = new ArrayCollection();
    }

    // ── Helpers ───────────────────────────────────────────────────────────────

    public function getBookedPeople(): int
    {
        $total = 0;
        foreach ($this->bookings as $b) {
            if ($b->getStatus() !== 'cancelled') {
                $total += $b->getNumberOfPeople() ?? 0;
            }
        }
        return $total;
    }

    public function getRemainingSpots(): int
    {
        return max(0, $this->maxPeople - $this->getBookedPeople());
    }

    public function isFull(): bool
    {
        return $this->getRemainingSpots() === 0;
    }

    public function getFormattedSlot(): string
    {
        return ($this->startTime?->format('H:i') ?? '--:--') . ' – ' . ($this->endTime?->format('H:i') ?? '--:--');
    }

    // ── Getters / Setters ─────────────────────────────────────────────────────

    public function getId(): ?int { return $this->id; }

    public function getGuide(): ?Guide { return $this->guide; }
    public function setGuide(?Guide $v): static { $this->guide = $v; return $this; }

    public function getDate(): ?\DateTimeImmutable { return $this->date; }
    public function setDate(\DateTimeImmutable $v): static { $this->date = $v; return $this; }

    public function getStartTime(): ?\DateTimeImmutable { return $this->startTime; }
    public function setStartTime(\DateTimeImmutable $v): static { $this->startTime = $v; return $this; }

    public function getEndTime(): ?\DateTimeImmutable { return $this->endTime; }
    public function setEndTime(\DateTimeImmutable $v): static { $this->endTime = $v; return $this; }

    public function getMaxPeople(): int { return $this->maxPeople; }
    public function setMaxPeople(int $v): static { $this->maxPeople = max(1, $v); return $this; }

    public function isAvailable(): bool { return $this->isAvailable; }
    public function setIsAvailable(bool $v): static { $this->isAvailable = $v; return $this; }

    public function getBookings(): Collection { return $this->bookings; }
}
