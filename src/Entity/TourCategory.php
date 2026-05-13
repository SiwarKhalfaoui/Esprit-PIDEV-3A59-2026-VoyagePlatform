<?php

namespace App\Entity;

use Doctrine\Common\Collections\ArrayCollection;
use Doctrine\Common\Collections\Collection;
use Doctrine\ORM\Mapping as ORM;
use Symfony\Component\Validator\Constraints as Assert;
use Symfony\Component\Validator\Context\ExecutionContextInterface;

#[ORM\Entity]
class TourCategory
{
    #[ORM\Id]
    #[ORM\GeneratedValue]
    #[ORM\Column]
    private ?int $id = null;

    #[ORM\Column(length: 100)]
    #[Assert\NotBlank(message: 'Category name is required.')]
    #[Assert\Length(min: 2, max: 100)]
    #[Assert\Regex(pattern: '/^[\pL\pN\s\-_]+$/u', message: 'Only letters, numbers, space, - and _ allowed.')]
    private ?string $name = null;

    // ✅ Suggested price range for this category
    #[ORM\Column(type: 'decimal', precision: 10, scale: 2)]
    #[Assert\NotBlank(message: 'Min price is required.')]
    #[Assert\Type(type: 'numeric', message: 'Min price must be a number.')]
    #[Assert\PositiveOrZero(message: 'Min price must be >= 0.')]
    private ?string $minPrice = null;

    #[ORM\Column(type: 'decimal', precision: 10, scale: 2)]
    #[Assert\NotBlank(message: 'Max price is required.')]
    #[Assert\Type(type: 'numeric', message: 'Max price must be a number.')]
    #[Assert\Positive(message: 'Max price must be > 0.')]
    private ?string $maxPrice = null;

    #[ORM\OneToMany(mappedBy: 'category', targetEntity: Tour::class)]
    private Collection $tours;

    public function __construct()
    {
        $this->tours = new ArrayCollection();
    }

    public function __toString(): string
    {
        return $this->name ?? 'Category #' . $this->id;
    }

    // ✅ Validate max >= min
    #[Assert\Callback]
    public function validatePriceRange(ExecutionContextInterface $context): void
    {
        if ($this->minPrice === null || $this->maxPrice === null) {
            return;
        }

        if (!is_numeric($this->minPrice) || !is_numeric($this->maxPrice)) {
            return;
        }

        if ((float)$this->maxPrice < (float)$this->minPrice) {
            $context->buildViolation('Max price must be greater than or equal to Min price.')
                ->atPath('maxPrice')
                ->addViolation();
        }
    }

    public function getId(): ?int { return $this->id; }

    public function getName(): ?string { return $this->name; }

    public function setName(string $name): static
    {
        $this->name = trim(strip_tags($name));
        return $this;
    }

    public function getMinPrice(): ?string { return $this->minPrice; }

    public function setMinPrice(string|int|float $minPrice): static
    {
        $this->minPrice = number_format((float)$minPrice, 2, '.', '');
        return $this;
    }

    public function getMaxPrice(): ?string { return $this->maxPrice; }

    public function setMaxPrice(string|int|float $maxPrice): static
    {
        $this->maxPrice = number_format((float)$maxPrice, 2, '.', '');
        return $this;
    }

    /** @return Collection<int, Tour> */
    public function getTours(): Collection { return $this->tours; }

    public function addTour(Tour $tour): static
    {
        if (!$this->tours->contains($tour)) {
            $this->tours->add($tour);
            $tour->setCategory($this);
        }
        return $this;
    }

    public function removeTour(Tour $tour): static
    {
        if ($this->tours->removeElement($tour)) {
            if ($tour->getCategory() === $this) {
                $tour->setCategory(null);
            }
        }
        return $this;
    }
}