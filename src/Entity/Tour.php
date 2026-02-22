<?php

namespace App\Entity;


use Doctrine\ORM\Mapping as ORM;
use Doctrine\Common\Collections\ArrayCollection;
use Doctrine\Common\Collections\Collection;

#[ORM\Entity]
class Tour
{
    #[ORM\Id]
    #[ORM\GeneratedValue]
    #[ORM\Column]
    private ?int $id = null;
#[ORM\Column(length: 150, unique: true)]
private ?string $title = null;


    #[ORM\Column(type: 'text')]
    private ?string $description = null;

    // decimal = string in Doctrine
    #[ORM\Column(type: 'decimal', precision: 10, scale: 2)]
    private ?string $price = null;

    #[ORM\Column(length: 100)]
    private ?string $duration = null;

    #[ORM\Column(length: 150)]
    private ?string $location = null;

    #[ORM\Column(type: 'datetime_immutable')]
    private ?\DateTimeImmutable $createdAt = null;

    #[ORM\Column(type: 'boolean')]
    private bool $isActive = true;

    // ================= GUIDE =================
    #[ORM\ManyToOne(inversedBy: 'tours')]
    #[ORM\JoinColumn(nullable: false)]
    private ?Guide $guide = null;

    // ================= CATEGORY =================
#[ORM\ManyToOne(targetEntity: TourCategory::class, inversedBy: 'tours')]
#[ORM\JoinColumn(nullable: false, onDelete: "CASCADE")]
private $category;


    // ================= SCHEDULES =================
   #[ORM\OneToMany(
    mappedBy: 'tour',
    targetEntity: TourSchedule::class,
    cascade: ['persist'],
    orphanRemoval: true
)]
private Collection $schedules;

    // ================= PHOTOS =================

#[ORM\OneToMany(
    mappedBy: 'tour',
    targetEntity: TourPhoto::class,
    cascade: ['persist'],
    orphanRemoval: true
)]
private Collection $photos;

    public function __construct()
    {
        $this->schedules = new ArrayCollection();
        $this->photos = new ArrayCollection();
        $this->createdAt = new \DateTimeImmutable();
        $this->isActive = true;
    }

    public function __toString(): string
    {
        return $this->title ?? 'Tour #' . $this->id;
    }

    // ================= GETTERS / SETTERS =================

    public function getId(): ?int { return $this->id; }

    public function getTitle(): ?string { return $this->title; }
    public function setTitle(string $title): static { $this->title = $title; return $this; }

    public function getDescription(): ?string { return $this->description; }
    public function setDescription(string $description): static { $this->description = $description; return $this; }

    public function getPrice(): ?string { return $this->price; }
    public function setPrice(string $price): static { $this->price = $price; return $this; }

    public function getDuration(): ?string { return $this->duration; }
    public function setDuration(string $duration): static { $this->duration = $duration; return $this; }

    public function getLocation(): ?string { return $this->location; }
    public function setLocation(string $location): static { $this->location = $location; return $this; }

    public function getCreatedAt(): ?\DateTimeImmutable { return $this->createdAt; }
    public function setCreatedAt(\DateTimeImmutable $createdAt): static { $this->createdAt = $createdAt; return $this; }

    public function isActive(): bool { return $this->isActive; }
    public function setIsActive(bool $isActive): static { $this->isActive = $isActive; return $this; }

    public function getGuide(): ?Guide { return $this->guide; }
    public function setGuide(?Guide $guide): static { $this->guide = $guide; return $this; }

    public function getCategory(): ?TourCategory { return $this->category; }
    public function setCategory(?TourCategory $category): static { $this->category = $category; return $this; }

    // ================= SCHEDULES =================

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
        if ($this->schedules->removeElement($schedule)) {
            if ($schedule->getTour() === $this) {
                $schedule->setTour(null);
            }
        }
        return $this;
    }

    // ================= PHOTOS =================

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
        if ($this->photos->removeElement($photo)) {
            if ($photo->getTour() === $this) {
                $photo->setTour(null);
            }
        }
        return $this;
    }
}
