<?php

namespace App\Entity;

<<<<<<< Updated upstream

use Doctrine\ORM\Mapping as ORM;
=======
>>>>>>> Stashed changes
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
private ?string $title = null;

<<<<<<< Updated upstream
=======
    #[ORM\Column(length: 150, unique: true)]
    #[Assert\NotBlank(message: 'Title is required.')]
    #[Assert\Length(min: 3, max: 150)]
    private ?string $title = null;
>>>>>>> Stashed changes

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

    // ── New fields ────────────────────────────────────────────────────────────

    #[ORM\Column(type: 'float', nullable: true)]
    private ?float $locationLat = null;

    #[ORM\Column(type: 'float', nullable: true)]
    private ?float $locationLng = null;

    #[ORM\Column(type: 'integer', options: ['default' => 0])]
    private int $views = 0;

    // ── Timestamps & relations ────────────────────────────────────────────────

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

    public function __construct()
    {
        $this->schedules = new ArrayCollection();
        $this->photos    = new ArrayCollection();
        $this->createdAt = new \DateTimeImmutable();
    }

    #[ORM\PrePersist]
    public function onCreate(): void
    {
        $this->createdAt ??= new \DateTimeImmutable();
    }

    public function __toString(): string
    {
        return $this->title ?? 'Tour #' . $this->id;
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

        if ($min !== null && $max !== null) {
            if ($price < (float) $min || $price > (float) $max) {
                $context->buildViolation(
                    sprintf('Price must be between %s and %s TND for this category.', $min, $max)
                )->atPath('price')->addViolation();
            }
        }
    }

    // ── Getters / Setters ─────────────────────────────────────────────────────

    public function getId(): ?int { return $this->id; }

    public function getTitle(): ?string { return $this->title; }
    public function setTitle(string $title): static { $this->title = trim(strip_tags($title)); return $this; }

    public function getDescription(): ?string { return $this->description; }
    public function setDescription(string $description): static { $this->description = trim(strip_tags($description)); return $this; }

    public function getPrice(): ?string { return $this->price; }
    public function setPrice(string|int|float $price): static
    {
        $this->price = number_format((float) $price, 2, '.', '');
        return $this;
    }

    public function getDuration(): ?int { return $this->duration; }
    public function setDuration(int $duration): static { $this->duration = $duration; return $this; }

    public function getLocation(): ?string { return $this->location; }
    public function setLocation(string $location): static { $this->location = trim(strip_tags($location)); return $this; }

    public function getLocationLat(): ?float { return $this->locationLat; }
    public function setLocationLat(?float $locationLat): static { $this->locationLat = $locationLat; return $this; }

    public function getLocationLng(): ?float { return $this->locationLng; }
    public function setLocationLng(?float $locationLng): static { $this->locationLng = $locationLng; return $this; }

    public function getViews(): int { return $this->views; }
    public function setViews(int $views): static { $this->views = $views; return $this; }
    public function incrementViews(): static { $this->views++; return $this; }

    public function getCreatedAt(): ?\DateTimeImmutable { return $this->createdAt; }
    public function setCreatedAt(\DateTimeImmutable $createdAt): static { $this->createdAt = $createdAt; return $this; }

    public function isActive(): bool { return $this->isActive; }
    public function setIsActive(bool $isActive): static { $this->isActive = $isActive; return $this; }

    public function getGuide(): ?Guide { return $this->guide; }
    public function setGuide(?Guide $guide): static { $this->guide = $guide; return $this; }

    public function getCategory(): ?TourCategory { return $this->category; }
    public function setCategory(?TourCategory $category): static { $this->category = $category; return $this; }

    public function getSchedules(): Collection { return $this->schedules; }
    public function addSchedule(TourSchedule $schedule): static
    {
        if (!$this->schedules->contains($schedule)) {
            $this->schedules->add($schedule);
            $schedule->setTour($this);
        }
        return $this;
    }
    public function removeSchedule(TourSchedule $schedule): static
    {
        if ($this->schedules->removeElement($schedule) && $schedule->getTour() === $this) {
            $schedule->setTour(null);
        }
        return $this;
    }

    public function getPhotos(): Collection { return $this->photos; }
    public function addPhoto(TourPhoto $photo): static
    {
        if (!$this->photos->contains($photo)) {
            $this->photos->add($photo);
            $photo->setTour($this);
        }
        return $this;
    }
    public function removePhoto(TourPhoto $photo): static
    {
        if ($this->photos->removeElement($photo) && $photo->getTour() === $this) {
            $photo->setTour(null);
        }
        return $this;
    }
}