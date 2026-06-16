<?php

namespace App\Entity;

use App\Repository\UserPreferenceRepository;
use Doctrine\ORM\Mapping as ORM;

#[ORM\Entity(repositoryClass: UserPreferenceRepository::class)]
class UserPreference
{
    #[ORM\Id]
    #[ORM\GeneratedValue]
    #[ORM\Column]
    private ?int $id = null;

    #[ORM\ManyToOne(inversedBy: 'userPreferences')]
    private ?User $user = null;

    #[ORM\Column(length: 255)]
    private ?string $preferredType = null;

    #[ORM\Column]
    private ?float $budgetMin = null;

    #[ORM\Column]
    private ?float $budgetMax = null;

    #[ORM\Column]
    private ?\DateTimeImmutable $createdAt = null;

    public function getId(): ?int
    {
        return $this->id;
    }

    public function getUser(): ?User
    {
        return $this->user;
    }

    public function setUser(?User $user): static
    {
        $this->user = $user;

        return $this;
    }

    public function getPreferredType(): ?string
    {
        return $this->preferredType;
    }

    public function setPreferredType(string $preferredType): static
    {
        $this->preferredType = $preferredType;

        return $this;
    }

    public function getBudgetMin(): ?float
    {
        return $this->budgetMin;
    }

    public function setBudgetMin(float $budgetMin): static
    {
        $this->budgetMin = $budgetMin;

        return $this;
    }

    public function getBudgetMax(): ?float
    {
        return $this->budgetMax;
    }

    public function setBudgetMax(float $budgetMax): static
    {
        $this->budgetMax = $budgetMax;

        return $this;
    }

    public function getCreatedAt(): ?\DateTimeImmutable
    {
        return $this->createdAt;
    }

    public function setCreatedAt(\DateTimeImmutable $createdAt): static
    {
        $this->createdAt = $createdAt;

        return $this;
    }
}
