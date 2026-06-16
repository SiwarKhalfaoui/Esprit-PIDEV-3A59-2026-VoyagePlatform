<?php

namespace App\Entity;

use Doctrine\Common\Collections\ArrayCollection;
use Doctrine\Common\Collections\Collection;
use Doctrine\ORM\Mapping as ORM;
use Symfony\Bridge\Doctrine\Validator\Constraints\UniqueEntity;
use Symfony\Component\Validator\Constraints as Assert;
use Symfony\Component\Validator\Context\ExecutionContextInterface;

#[ORM\Entity]
#[ORM\HasLifecycleCallbacks]
#[UniqueEntity(fields: ['title'], message: 'A tour with this title already exists.')]
class Tour
{
    #[ORM\Id]
    #[ORM\GeneratedValue]
    #[ORM\Column]
    private ?int $id = null;

    #[ORM\Column(length: 150, unique: true)]
    #[Assert\NotBlank(message: 'Title is required.')]
    #[Assert\Length(min: 3, max: 150)]
    private ?string $title = null;

    #[ORM\Column(type: 'text')]
    #[Assert\NotBlank(message: 'Description is required.')]
    #[Assert\Length(min: 20, max: 10000)]
    private ?string $description = null;

    #[ORM\Column(type: 'decimal', precision: 10, scale: 2)]
    #[Assert\NotBlank(message: 'Price is required.')]
    #[Assert\Type(type: 'numeric', message: 'Price must be a number.')]
    #[Assert\Positive(message: 'Price must be greater than 0.')]
    private ?string $price = null;

    #[ORM\Column(type: 'integer')]
    #[Assert\NotNull(message: 'Duration is required.')]
    #[Assert\Positive(message: 'Duration must be > 0.')]
    private ?int $duration = null;

    #[ORM\Column(length: 150)]
    #[Assert\NotBlank(message: 'Location is required.')]
    #[Assert\Length(min: 2, max: 150)]
    private ?string $location = null;

    // ── Map coordinates ────────────────────────────────────────────────────

    #[ORM\Column(type: 'decimal', precision: 10, scale: 7, nullable: true)]
    private ?string $locationLat = null;

    #[ORM\Column(type: 'decimal', precision: 10, scale: 7, nullable: true)]
    private ?string $locationLng = null;

    // ── Popularity counter ─────────────────────────────────────────────────

    #[ORM\Column(type: 'integer', options: ['default' => 0])]
    private int $views = 0;

    // ── Existing fields ────────────────────────────────────────────────────

    #[ORM\Column(type: 'datetime_immutable')]
    private ?\DateTimeImmutable $createdAt = null;

    #[ORM\Column(type: 'boolean')]
    private bool $isActive = true;

    #[ORM\ManyToOne(inversedBy: 'tours')]
    #[ORM\JoinColumn(nullable: false)]
    #[Assert\NotNull(message: 'Guide is required.')]
    private ?Guide $guide = null;

    #[ORM\ManyToOne(targetEntity: TourCategory::class, inversedBy: 'tours')]
    #[ORM\JoinColumn(nullable: false, onDelete: 'CASCADE')]
    #[Assert\NotNull(message: 'Category is required.')]
    private ?TourCategory $category = null;

    #[ORM\OneToMany(mappedBy: 'tour', targetEntity: TourSchedule::class, cascade: ['persist', 'remove'], orphanRemoval: true)]
    #[Assert\Valid]
    private Collection $schedules;

    #[ORM\OneToMany(mappedBy: 'tour', targetEntity: TourPhoto::class, cascade: ['persist', 'remove'], orphanRemoval: true)]
    private Collection $photos;

    #[ORM\OneToMany(mappedBy: 'tour', targetEntity: BookingTour::class)]
    private Collection $bookings;

    #[ORM\OneToMany(mappedBy: 'tour', targetEntity: TourView::class, cascade: ['persist', 'remove'], orphanRemoval: true)]
    private Collection $tourViews;

    public function __construct()
    {
        $this->schedules  = new ArrayCollection();
        $this->photos     = new ArrayCollection();
        $this->bookings   = new ArrayCollection();
        $this->tourViews  = new ArrayCollection();
        $this->createdAt  = new \DateTimeImmutable();
    }

    #[ORM\PrePersist]
    public function onCreate(): void
    {
        $this->createdAt ??= new \DateTimeImmutable();
    }

    public function __toString(): string
    {
        //// AVANT
//return $this->title ?? 'Tour #' . $this->id;
return $this->title ?? 'Tour #' . (string) $this->id;
    }

    #[Assert\Callback]
    public function validatePriceRange(ExecutionContextInterface $context): void
    {
        if (!$this->category || $this->price === null || $this->price === '' || !is_numeric($this->price)) {
            return;
        }
        $price = (float) $this->price;
        $min   = method_exists($this->category, 'getMinPrice') ? $this->category->getMinPrice() : null;
        $max   = method_exists($this->category, 'getMaxPrice') ? $this->category->getMaxPrice() : null;
        // AVANT
//if ($min !== null && $max !== null && ($price < (float)$min || $price > (float)$max)) {

// APRÈS (ajout de is_numeric() pour garantir que min/max sont des nombres)
//if ($min !== null && $max !== null && is_numeric($min) && is_numeric($max)
  //  && ($price < (float)$min || $price > (float)$max)) {

if ($min !== null && $max !== null && is_numeric($min) && is_numeric($max) && ($price < (float)$min || $price > (float)$max)) {
            $context->buildViolation(sprintf('Price must be between %s and %s TND for this category.', $min, $max))
                ->atPath('price')->addViolation();
        }
    }

    // ── Getters / Setters ──────────────────────────────────────────────────

    public function getId(): ?int { return $this->id; }

    public function getTitle(): ?string { return $this->title; }
    public function setTitle(string $v): static { $this->title = trim(strip_tags($v)); return $this; }

    public function getDescription(): ?string { return $this->description; }
    public function setDescription(string $v): static { $this->description = trim(strip_tags($v)); return $this; }

    public function getPrice(): ?string { return $this->price; }
    public function setPrice(string|int|float $v): static { $this->price = number_format((float)$v, 2, '.', ''); return $this; }

    public function getDuration(): ?int { return $this->duration; }
    public function setDuration(int $v): static { $this->duration = $v; return $this; }

    public function getLocation(): ?string { return $this->location; }
    public function setLocation(string $v): static { $this->location = trim(strip_tags($v)); return $this; }

    public function getLocationLat(): ?string { return $this->locationLat; }
    public function setLocationLat(string|float|null $v): static
    {
        $this->locationLat = $v !== null ? number_format((float)$v, 7, '.', '') : null;
        return $this;
    }

    public function getLocationLng(): ?string { return $this->locationLng; }
    public function setLocationLng(string|float|null $v): static
    {
        $this->locationLng = $v !== null ? number_format((float)$v, 7, '.', '') : null;
        return $this;
    }

    public function getViews(): int { return $this->views; }
    public function incrementViews(): static { $this->views++; return $this; }
    public function setViews(int $v): static { $this->views = max(0, $v); return $this; }

    public function getCreatedAt(): ?\DateTimeImmutable { return $this->createdAt; }
    public function setCreatedAt(\DateTimeImmutable $v): static { $this->createdAt = $v; return $this; }

    public function isActive(): bool { return $this->isActive; }
    public function setIsActive(bool $v): static { $this->isActive = $v; return $this; }

    public function getGuide(): ?Guide { return $this->guide; }
    public function setGuide(?Guide $v): static { $this->guide = $v; return $this; }

    public function getCategory(): ?TourCategory { return $this->category; }
    public function setCategory(?TourCategory $v): static { $this->category = $v; return $this; }

    public function getSchedules(): Collection { return $this->schedules; }
    public function addSchedule(TourSchedule $s): static { if (!$this->schedules->contains($s)) { $this->schedules->add($s); $s->setTour($this); } return $this; }
    public function removeSchedule(TourSchedule $s): static { if ($this->schedules->removeElement($s) && $s->getTour() === $this) { $s->setTour(null); } return $this; }

    public function getPhotos(): Collection { return $this->photos; }
    public function addPhoto(TourPhoto $p): static { if (!$this->photos->contains($p)) { $this->photos->add($p); $p->setTour($this); } return $this; }
    public function removePhoto(TourPhoto $p): static { if ($this->photos->removeElement($p) && $p->getTour() === $this) { $p->setTour(null); } return $this; }

    public function getBookings(): Collection { return $this->bookings; }

    public function getTourViews(): Collection { return $this->tourViews; }
}
