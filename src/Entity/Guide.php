<?php

namespace App\Entity;

use Doctrine\Common\Collections\ArrayCollection;
use Doctrine\Common\Collections\Collection;
use Doctrine\ORM\Mapping as ORM;
use Symfony\Bridge\Doctrine\Validator\Constraints\UniqueEntity;
use Symfony\Component\Security\Core\User\PasswordAuthenticatedUserInterface;
use Symfony\Component\Security\Core\User\UserInterface;
use Symfony\Component\Validator\Constraints as Assert;

#[ORM\Entity]
#[ORM\HasLifecycleCallbacks]
#[UniqueEntity(fields: ['email'], message: 'This email is already used.')]
#[UniqueEntity(fields: ['username'], message: 'This username is already taken.')]
class Guide implements UserInterface, PasswordAuthenticatedUserInterface
{
    #[ORM\Id]
    #[ORM\GeneratedValue]
    #[ORM\Column]
    private ?int $id = null;

    #[ORM\Column(length: 100)]
    #[Assert\NotBlank(message: 'First name is required.')]
    #[Assert\Length(min: 2, max: 100)]
    private ?string $firstName = null;

    #[ORM\Column(length: 100)]
    #[Assert\NotBlank(message: 'Last name is required.')]
    #[Assert\Length(min: 2, max: 100)]
    private ?string $lastName = null;

    #[ORM\Column(type: 'text')]
    #[Assert\NotBlank(message: 'Bio is required.')]
    #[Assert\Length(min: 10, max: 5000)]
    private ?string $bio = null;

    #[ORM\Column(length: 255)]
    #[Assert\NotBlank(message: 'Languages are required.')]
    #[Assert\Length(min: 2, max: 255)]
    private ?string $languages = null;

    #[ORM\Column(length: 150)]
    #[Assert\NotBlank(message: 'Email is required.')]
    #[Assert\Email(message: 'Invalid email.')]
    #[Assert\Length(max: 150)]
    private ?string $email = null;

    #[ORM\Column(length: 30)]
    #[Assert\NotBlank(message: 'Phone is required.')]
    #[Assert\Length(min: 6, max: 30)]
    #[Assert\Regex(pattern: '/^\+?[0-9\s\-().]{6,30}$/', message: 'Invalid phone format.')]
    private ?string $phone = null;

    #[ORM\Column(length: 255, nullable: true)]
    private ?string $photo = null;

    #[ORM\Column(length: 50, unique: true, nullable: true)]
    #[Assert\Length(min: 3, max: 50)]
    private ?string $username = null;

    #[ORM\Column(length: 255, nullable: true)]
    private ?string $password = null;

    #[ORM\Column(nullable: true)]
    #[Assert\PositiveOrZero]
    private ?int $experienceYears = null;

    #[ORM\Column(type: 'float', options: ['default' => 0])]
    private float $rating = 0;

    #[ORM\Column]
    private ?\DateTimeImmutable $createdAt = null;

    #[ORM\OneToMany(mappedBy: 'guide', targetEntity: Tour::class)]
    private Collection $tours;

    #[ORM\OneToMany(mappedBy: 'guide', targetEntity: GuideExperience::class)]
    private Collection $experiences;

    public function __construct()
    {
        $this->tours       = new ArrayCollection();
        $this->experiences = new ArrayCollection();
        $this->createdAt   = new \DateTimeImmutable();
    }

    #[ORM\PrePersist]
    public function onCreate(): void
    {
        $this->createdAt ??= new \DateTimeImmutable();
    }

    public function __toString(): string
    {
        return trim(($this->firstName ?? '') . ' ' . ($this->lastName ?? '')) ?: 'Guide #' . $this->id;
    }

    // ── UserInterface ─────────────────────────────────────────────────────────

    public function getUserIdentifier(): string
    {
        return (string) $this->username;
    }

    public function getRoles(): array
    {
        return ['ROLE_GUIDE'];
    }

    public function eraseCredentials(): void
    {
        // Nothing to erase — we don't store plain password on the entity
    }

    // ── PasswordAuthenticatedUserInterface ────────────────────────────────────

    public function getPassword(): ?string
    {
        return $this->password;
    }

    // ── Getters / Setters ─────────────────────────────────────────────────────

    public function getId(): ?int { return $this->id; }

    public function getFirstName(): ?string { return $this->firstName; }
    public function setFirstName(string $firstName): static { $this->firstName = trim(strip_tags($firstName)); return $this; }

    public function getLastName(): ?string { return $this->lastName; }
    public function setLastName(string $lastName): static { $this->lastName = trim(strip_tags($lastName)); return $this; }

    public function getBio(): ?string { return $this->bio; }
    public function setBio(string $bio): static { $this->bio = trim(strip_tags($bio)); return $this; }

    public function getLanguages(): ?string { return $this->languages; }
    public function setLanguages(string $languages): static { $this->languages = trim(strip_tags($languages)); return $this; }

    public function getEmail(): ?string { return $this->email; }
    public function setEmail(string $email): static { $this->email = mb_strtolower(trim($email)); return $this; }

    public function getPhone(): ?string { return $this->phone; }
    public function setPhone(string $phone): static { $this->phone = trim(strip_tags($phone)); return $this; }

    public function getPhoto(): ?string { return $this->photo; }
    public function setPhoto(?string $photo): static { $this->photo = $photo; return $this; }

    public function getUsername(): ?string { return $this->username; }
    public function setUsername(?string $username): static { $this->username = $username; return $this; }

    public function setPassword(?string $password): static { $this->password = $password; return $this; }

    public function getExperienceYears(): ?int { return $this->experienceYears; }
    public function setExperienceYears(?int $experienceYears): static { $this->experienceYears = $experienceYears; return $this; }

    public function getRating(): float { return $this->rating; }
    public function setRating(float $rating): static { $this->rating = $rating; return $this; }

    public function getCreatedAt(): ?\DateTimeImmutable { return $this->createdAt; }
    public function setCreatedAt(\DateTimeImmutable $createdAt): static { $this->createdAt = $createdAt; return $this; }

    public function getTours(): Collection { return $this->tours; }
    public function addTour(Tour $tour): static
    {
        if (!$this->tours->contains($tour)) { $this->tours->add($tour); $tour->setGuide($this); }
        return $this;
    }
    public function removeTour(Tour $tour): static
    {
        if ($this->tours->removeElement($tour) && $tour->getGuide() === $this) { $tour->setGuide(null); }
        return $this;
    }

    public function getExperiences(): Collection { return $this->experiences; }
    public function addExperience(GuideExperience $experience): static
    {
        if (!$this->experiences->contains($experience)) { $this->experiences->add($experience); $experience->setGuide($this); }
        return $this;
    }
    public function removeExperience(GuideExperience $experience): static
    {
        if ($this->experiences->removeElement($experience) && $experience->getGuide() === $this) { $experience->setGuide(null); }
        return $this;
    }
}