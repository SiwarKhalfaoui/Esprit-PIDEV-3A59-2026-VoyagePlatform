<?php

namespace App\Entity;

use Doctrine\Common\Collections\ArrayCollection;
use Doctrine\Common\Collections\Collection;
use Doctrine\ORM\Mapping as ORM;
use Symfony\Bridge\Doctrine\Validator\Constraints\UniqueEntity;
use Symfony\Component\Security\Core\User\PasswordAuthenticatedUserInterface;
use Symfony\Component\Validator\Constraints as Assert;
use Symfony\Component\Security\Core\User\UserInterface;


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

    // ── Guide account credentials ──────────────────────────────────────────

    #[ORM\Column(length: 60, unique: true)]
    #[Assert\NotBlank(message: 'Username is required.')]
    #[Assert\Length(min: 3, max: 60)]
    #[Assert\Regex(pattern: '/^[a-zA-Z0-9_.\-]+$/', message: 'Username may only contain letters, numbers, dots, dashes and underscores.')]
    private ?string $username = null;

    // Stored as bcrypt hash — never plain text
    #[ORM\Column(length: 255)]
    private ?string $password = null;

    // ── Extra profile fields ───────────────────────────────────────────────

    #[ORM\Column(type: 'integer', options: ['default' => 0])]
    #[Assert\PositiveOrZero]
    private int $experienceYears = 0;

    #[ORM\Column(type: 'decimal', precision: 3, scale: 1, options: ['default' => '0.0'])]
    private string $rating = '0.0';

    #[ORM\Column(length: 255, nullable: true)]
    private ?string $photo = null;

    #[ORM\Column]
    private ?\DateTimeImmutable $createdAt = null;

    // ── Relations ──────────────────────────────────────────────────────────

    #[ORM\OneToMany(mappedBy: 'guide', targetEntity: Tour::class)]
    private Collection $tours;

    #[ORM\OneToMany(mappedBy: 'guide', targetEntity: GuideExperience::class)]
    private Collection $experiences;

    #[ORM\OneToMany(mappedBy: 'guide', targetEntity: GuideAvailability::class, cascade: ['persist', 'remove'], orphanRemoval: true)]
    private Collection $availabilities;

    #[ORM\OneToMany(mappedBy: 'guide', targetEntity: BookingTour::class)]
    private Collection $bookings;

    public function __construct()
    {
        $this->tours          = new ArrayCollection();
        $this->experiences    = new ArrayCollection();
        $this->availabilities = new ArrayCollection();
        $this->bookings       = new ArrayCollection();
        $this->createdAt      = new \DateTimeImmutable();
    }

    #[ORM\PrePersist]
    public function onCreate(): void
    {
        $this->createdAt ??= new \DateTimeImmutable();
    }

    public function __toString(): string
    {
// AVANT (problème : $this->id peut être null, concaténer null avec string cause warning)
//return trim((...)) ?: 'Guide #' . $this->id;
return trim(($this->firstName ?? '') . ' ' . ($this->lastName ?? '')) ?: 'Guide #' . (string) $this->id;
    }

    // ── Getters / Setters ──────────────────────────────────────────────────

    public function getId(): ?int { return $this->id; }
public function getRoles(): array
{
    return ['ROLE_GUIDE'];
}
public function getUserIdentifier(): string
{
    //// AVANT (problème : $email est ?string, le cast force null en '')
//return (string) $this->email;

return $this->email ?? '';
}
public function eraseCredentials(): void {}
    public function getFirstName(): ?string { return $this->firstName; }
    public function setFirstName(string $v): static { $this->firstName = trim(strip_tags($v)); return $this; }

    public function getLastName(): ?string { return $this->lastName; }
    public function setLastName(string $v): static { $this->lastName = trim(strip_tags($v)); return $this; }

    public function getBio(): ?string { return $this->bio; }
    public function setBio(string $v): static { $this->bio = trim(strip_tags($v)); return $this; }

    public function getLanguages(): ?string { return $this->languages; }
    public function setLanguages(string $v): static { $this->languages = trim(strip_tags($v)); return $this; }

    public function getEmail(): ?string { return $this->email; }
    public function setEmail(string $v): static { $this->email = mb_strtolower(trim($v)); return $this; }

    public function getPhone(): ?string { return $this->phone; }
    public function setPhone(string $v): static { $this->phone = trim(strip_tags($v)); return $this; }

    public function getUsername(): ?string { return $this->username; }
    public function setUsername(string $v): static { $this->username = trim($v); return $this; }

    public function getPassword(): ?string { return $this->password; }
    public function setPassword(string $v): static { $this->password = $v; return $this; }

    public function getExperienceYears(): int { return $this->experienceYears; }
    public function setExperienceYears(int $v): static { $this->experienceYears = max(0, $v); return $this; }

    public function getRating(): string { return $this->rating; }
    public function setRating(string|float $v): static { $this->rating = number_format((float)$v, 1, '.', ''); return $this; }

    public function getPhoto(): ?string { return $this->photo; }
    public function setPhoto(?string $v): static { $this->photo = $v; return $this; }

    public function getCreatedAt(): ?\DateTimeImmutable { return $this->createdAt; }
    public function setCreatedAt(\DateTimeImmutable $v): static { $this->createdAt = $v; return $this; }

    // ── Collection helpers ─────────────────────────────────────────────────

    public function getTours(): Collection { return $this->tours; }
    public function addTour(Tour $t): static { if (!$this->tours->contains($t)) { $this->tours->add($t); $t->setGuide($this); } return $this; }
    public function removeTour(Tour $t): static { if ($this->tours->removeElement($t) && $t->getGuide() === $this) { $t->setGuide(null); } return $this; }

    public function getExperiences(): Collection { return $this->experiences; }
    public function addExperience(GuideExperience $e): static { if (!$this->experiences->contains($e)) { $this->experiences->add($e); $e->setGuide($this); } return $this; }
    public function removeExperience(GuideExperience $e): static { if ($this->experiences->removeElement($e) && $e->getGuide() === $this) { $e->setGuide(null); } return $this; }

    public function getAvailabilities(): Collection { return $this->availabilities; }
    public function addAvailability(GuideAvailability $a): static { if (!$this->availabilities->contains($a)) { $this->availabilities->add($a); $a->setGuide($this); } return $this; }
    public function removeAvailability(GuideAvailability $a): static { if ($this->availabilities->removeElement($a) && $a->getGuide() === $this) { $a->setGuide(null); } return $this; }

    public function getBookings(): Collection { return $this->bookings; }
}
