<?php

namespace App\Entity;

use App\Repository\TripRepository;
use Doctrine\DBAL\Types\Types;
use Doctrine\ORM\Mapping as ORM;

// ✅ Validator
use Symfony\Component\Validator\Constraints as Assert;
use Symfony\Component\Validator\Context\ExecutionContextInterface;

#[ORM\Entity(repositoryClass: TripRepository::class)]
class Trip
{
    #[ORM\Id]
    #[ORM\GeneratedValue]
    #[ORM\Column]
    private ?int $id = null;

    // Destination : obligatoire, bornée, regex permissive (lettres/espaces/tirets/apostrophes)
    #[ORM\Column(length: 100)]
    #[Assert\NotBlank(message: "La destination est obligatoire.")]
    #[Assert\Length(
        min: 2, max: 100,
        minMessage: "La destination doit faire au moins {{ limit }} caractères.",
        maxMessage: "La destination ne peut pas dépasser {{ limit }} caractères."
    )]
    #[Assert\Regex(
        pattern: "/^[\p{L}\s\-'’]+$/u",
        message: "La destination contient des caractères non autorisés."
    )]
    private ?string $destination = null;

    // Prix : stocké en décimal (string) pour éviter les imprécisions flottantes
    #[ORM\Column(type: 'decimal', precision: 10, scale: 2)]
    #[Assert\NotBlank(message: "Le prix est obligatoire.")]
    #[Assert\Type(type: 'numeric', message: "Le prix doit être un nombre.")]
    #[Assert\GreaterThanOrEqual(value: 0, message: "Le prix doit être supérieur ou égal à 0.")]
    private ?string $price = null;

    // Dates : obligatoires + types
    #[ORM\Column]
    #[Assert\NotBlank(message: "La date de début est obligatoire.")]
    #[Assert\Type(\DateTimeImmutable::class, message: "Format de date de début invalide.")]
    private ?\DateTimeImmutable $startDate = null;

    #[ORM\Column]
    #[Assert\NotBlank(message: "La date de fin est obligatoire.")]
    #[Assert\Type(\DateTimeImmutable::class, message: "Format de date de fin invalide.")]
    private ?\DateTimeImmutable $endDate = null;

    // Description : optionnelle mais bornée
    #[ORM\Column(type: Types::TEXT, nullable: true)]
    #[Assert\Length(
        max: 1000,
        maxMessage: "La description ne peut pas dépasser {{ limit }} caractères."
    )]
    private ?string $description = null;

    public function getId(): ?int
    {
        return $this->id;
    }

    public function getDestination(): ?string
    {
        return $this->destination;
    }

    public function setDestination(string $destination): static
    {
        $this->destination = $destination;
        return $this;
    }

    public function getPrice(): ?string
    {
        return $this->price;
    }

    /**
     * Accept both numeric string and float for backwards compatibility with forms and callers.
     */
    public function setPrice(float|string $price): static
    {
        $this->price = (string) $price;
        return $this;
    }

    public function getStartDate(): ?\DateTimeImmutable
    {
        return $this->startDate;
    }

    public function setStartDate(\DateTimeImmutable $startDate): static
    {
        $this->startDate = $startDate;
        return $this;
    }

    public function getEndDate(): ?\DateTimeImmutable
    {
        return $this->endDate;
    }

    public function setEndDate(\DateTimeImmutable $endDate): static
    {
        $this->endDate = $endDate;
        return $this;
    }

    public function getDescription(): ?string
    {
        return $this->description;
    }

    public function setDescription(?string $description): static
    {
        $this->description = $description;
        return $this;
    }

    public function __toString(): string
    {
        return (string) $this->getDestination();
    }

    // ✅ Règle métier : endDate > startDate
    #[Assert\Callback]
    public function validateDates(ExecutionContextInterface $context): void
    {
        if ($this->startDate && $this->endDate && $this->startDate >= $this->endDate) {
            $context->buildViolation("La date de fin doit être postérieure à la date de début.")
                ->atPath('endDate')
                ->addViolation();
        }
    }
}