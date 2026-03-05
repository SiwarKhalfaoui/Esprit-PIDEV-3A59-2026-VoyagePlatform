<?php

namespace App\Entity;

use App\Repository\UserRepository;
use Doctrine\Common\Collections\ArrayCollection;
use Doctrine\Common\Collections\Collection;
use Doctrine\ORM\Mapping as ORM;
use Symfony\Bridge\Doctrine\Validator\Constraints\UniqueEntity;
use Symfony\Component\Security\Core\User\PasswordAuthenticatedUserInterface;
use Symfony\Component\Security\Core\User\UserInterface;
use Symfony\Component\Serializer\Annotation\Ignore;
use Symfony\Component\Validator\Constraints as Assert;

use App\Entity\Accommodation;

#[ORM\Entity(repositoryClass: UserRepository::class)]
#[UniqueEntity(fields: ['email'], message: 'There is already an account with this email')]
class User implements UserInterface, PasswordAuthenticatedUserInterface
{
    #[ORM\Id]
    #[ORM\GeneratedValue]
    #[ORM\Column]
    private ?int $id = null;

    #[ORM\Column(length: 180, unique: true)]
    #[Assert\NotBlank(message: "L'email est obligatoire")]
    #[Assert\Email(message: "L'email n'est pas valide")]
    private ?string $email = null;

    #[ORM\Column]
    private array $roles = [];

    #[ORM\Column]
    #[Assert\Length(min: 6, minMessage: "Le mot de passe doit faire au moins 6 caractères")]
    #[Ignore]
    private ?string $password = null;

    #[ORM\Column(length: 50)]
    #[Assert\NotBlank(message: "Le nom est obligatoire")]
    private ?string $nom = null;

    #[ORM\Column(length: 50)]
    #[Assert\NotBlank(message: "Le prénom est obligatoire")]
    private ?string $prenom = null;

    #[ORM\Column(length: 20, nullable: true)]
    private ?string $tel = null;

    #[ORM\Column(length: 100, nullable: true)]
    private ?string $googleId = null;

    #[ORM\Column(length: 100, nullable: true)]
    private ?string $facebookId = null;

    #[ORM\Column]
    private bool $isVerified = false;

    #[ORM\Column(length: 100, nullable: true)]
    #[Ignore]
    private ?string $resetToken = null;

    #[ORM\Column(nullable: true)]
    #[Ignore]
    private ?\DateTimeImmutable $resetTokenExpiresAt = null;

    /**
     * @var Collection<int, UserPreference>
     */
    #[ORM\OneToMany(targetEntity: UserPreference::class, mappedBy: 'user')]
    private Collection $userPreferences;

    /**
     * @var Collection<int, UserBehavior>
     */
    #[ORM\OneToMany(targetEntity: UserBehavior::class, mappedBy: 'user')]
    private Collection $userBehaviors;

    /**
     * @var Collection<int, Recommendation>
     */
    #[ORM\OneToMany(targetEntity: Recommendation::class, mappedBy: 'user')]
    private Collection $recommendations;

    /**
     * @var Collection<int, AccommodationReservation>
     */
    #[ORM\OneToMany(targetEntity: AccommodationReservation::class, mappedBy: 'user')]
    private Collection $accommodationReservations;

    /**
     * ✅ Favorites (Wishlist) — user can favorite many accommodations
     * @var Collection<int, Accommodation>
     */
    #[ORM\ManyToMany(targetEntity: Accommodation::class)]
    #[ORM\JoinTable(name: 'user_favorite_accommodation')]
    private Collection $favoriteAccommodations;

    public function __construct()
    {
        $this->userPreferences = new ArrayCollection();
        $this->userBehaviors = new ArrayCollection();
        $this->recommendations = new ArrayCollection();
        $this->accommodationReservations = new ArrayCollection();

        // ✅ init favorites
        $this->favoriteAccommodations = new ArrayCollection();
    }

    // --- GETTERS & SETTERS ---

    public function getId(): ?int { return $this->id; }
    public function getEmail(): ?string { return $this->email; }
    public function setEmail(string $email): static { $this->email = $email; return $this; }
    public function getUserIdentifier(): string { return (string) $this->email; }
    public function getRoles(): array {
        $roles = $this->roles;
        $roles[] = 'ROLE_USER';
        return array_unique($roles);
    }
    public function setRoles(array $roles): static { $this->roles = $roles; return $this; }
    public function getPassword(): ?string { return $this->password; }
    public function setPassword(#[\SensitiveParameter] string $password): static { $this->password = $password; return $this; }
    public function eraseCredentials(): void {}
    public function getNom(): ?string { return $this->nom; }
    public function setNom(string $nom): static { $this->nom = $nom; return $this; }
    public function getPrenom(): ?string { return $this->prenom; }
    public function setPrenom(string $prenom): static { $this->prenom = $prenom; return $this; }
    public function getTel(): ?string { return $this->tel; }
    public function setTel(?string $tel): static { $this->tel = $tel; return $this; }
    public function getGoogleId(): ?string { return $this->googleId; }
    public function setGoogleId(?string $googleId): static { $this->googleId = $googleId; return $this; }
    public function getFacebookId(): ?string { return $this->facebookId; }
    public function setFacebookId(?string $facebookId): static { $this->facebookId = $facebookId; return $this; }

    // --- MAGIE POUR LE FORMULAIRE (RÔLE UNIQUE) ---

    public function getRole(): string
    {
        return $this->roles[0] ?? 'ROLE_USER';
    }

    public function setRole(string $role): self
    {
        $this->roles = [$role];
        return $this;
    }

    public function isVerified(): bool
    {
        return $this->isVerified;
    }

    public function setIsVerified(bool $isVerified): static
    {
        $this->isVerified = $isVerified;
        return $this;
    }

    public function getResetToken(): ?string
    {
        return $this->resetToken;
    }

    public function setResetToken(#[\SensitiveParameter] ?string $resetToken): static
    {
        $this->resetToken = $resetToken;
        return $this;
    }

    public function getResetTokenExpiresAt(): ?\DateTimeImmutable
    {
        return $this->resetTokenExpiresAt;
    }

    public function setResetTokenExpiresAt(#[\SensitiveParameter] ?\DateTimeImmutable $resetTokenExpiresAt): static
    {
        $this->resetTokenExpiresAt = $resetTokenExpiresAt;
        return $this;
    }

    public function isResetTokenValid(): bool
    {
        if ($this->resetToken === null || $this->resetTokenExpiresAt === null) {
            return false;
        }

        $now = new \DateTimeImmutable();

        return $this->resetTokenExpiresAt > $now;
    }

    /**
     * @return Collection<int, UserPreference>
     */
    public function getUserPreferences(): Collection
    {
        return $this->userPreferences;
    }

    public function addUserPreference(UserPreference $userPreference): static
    {
        if (!$this->userPreferences->contains($userPreference)) {
            $this->userPreferences->add($userPreference);
            $userPreference->setUser($this);
        }
        return $this;
    }

    public function removeUserPreference(UserPreference $userPreference): static
    {
        if ($this->userPreferences->removeElement($userPreference)) {
            if ($userPreference->getUser() === $this) {
                $userPreference->setUser(null);
            }
        }
        return $this;
    }

    /**
     * @return Collection<int, UserBehavior>
     */
    public function getUserBehaviors(): Collection
    {
        return $this->userBehaviors;
    }

    public function addUserBehavior(UserBehavior $userBehavior): static
    {
        if (!$this->userBehaviors->contains($userBehavior)) {
            $this->userBehaviors->add($userBehavior);
            $userBehavior->setUser($this);
        }
        return $this;
    }

    public function removeUserBehavior(UserBehavior $userBehavior): static
    {
        if ($this->userBehaviors->removeElement($userBehavior)) {
            if ($userBehavior->getUser() === $this) {
                $userBehavior->setUser(null);
            }
        }
        return $this;
    }

    /**
     * @return Collection<int, Recommendation>
     */
    public function getRecommendations(): Collection
    {
        return $this->recommendations;
    }

    public function addRecommendation(Recommendation $recommendation): static
    {
        if (!$this->recommendations->contains($recommendation)) {
            $this->recommendations->add($recommendation);
            $recommendation->setUser($this);
        }
        return $this;
    }

    public function removeRecommendation(Recommendation $recommendation): static
    {
        if ($this->recommendations->removeElement($recommendation)) {
            if ($recommendation->getUser() === $this) {
                $recommendation->setUser(null);
            }
        }
        return $this;
    }

    /**
     * @return Collection<int, AccommodationReservation>
     */
    public function getAccommodationReservations(): Collection
    {
        return $this->accommodationReservations;
    }

    public function addAccommodationReservation(AccommodationReservation $accommodationReservation): static
    {
        if (!$this->accommodationReservations->contains($accommodationReservation)) {
            $this->accommodationReservations->add($accommodationReservation);
            $accommodationReservation->setUser($this);
        }
        return $this;
    }

    public function removeAccommodationReservation(AccommodationReservation $accommodationReservation): static
    {
        if ($this->accommodationReservations->removeElement($accommodationReservation)) {
            if ($accommodationReservation->getUser() === $this) {
                $accommodationReservation->setUser(null);
            }
        }
        return $this;
    }

    // ==============================
    // ✅ FAVORITES (WISHLIST) METHODS
    // ==============================

    /**
     * @return Collection<int, Accommodation>
     */
    public function getFavoriteAccommodations(): Collection
    {
        return $this->favoriteAccommodations;
    }

    public function hasFavoriteAccommodation(Accommodation $acc): bool
    {
        return $this->favoriteAccommodations->contains($acc);
    }

    public function addFavoriteAccommodation(Accommodation $acc): self
    {
        if (!$this->favoriteAccommodations->contains($acc)) {
            $this->favoriteAccommodations->add($acc);
        }
        return $this;
    }

    public function removeFavoriteAccommodation(Accommodation $acc): self
    {
        $this->favoriteAccommodations->removeElement($acc);
        return $this;
    }
}