<?php

namespace App\Entity;

use App\Repository\AmenityRepository;
use Doctrine\Common\Collections\ArrayCollection;
use Doctrine\Common\Collections\Collection;
use Doctrine\ORM\Mapping as ORM;

#[ORM\Entity(repositoryClass: AmenityRepository::class)]
class Amenity
{
    #[ORM\Id]
    #[ORM\GeneratedValue]
    #[ORM\Column]
    private ?int $id = null;

    #[ORM\Column(length: 255)]
    private ?string $name = null;

    /**
     * @var Collection<int, AccommodationAmenity>
     */
    #[ORM\OneToMany(targetEntity: AccommodationAmenity::class, mappedBy: 'amenity')]
    private Collection $accommodationAmenities;

    public function __construct()
    {
        $this->accommodationAmenities = new ArrayCollection();
    }

    public function getId(): ?int
    {
        return $this->id;
    }

    public function getName(): ?string
    {
        return $this->name;
    }

    public function setName(string $name): static
    {
        $this->name = $name;

        return $this;
    }

    /**
     * @return Collection<int, AccommodationAmenity>
     */
    public function getAccommodationAmenities(): Collection
    {
        return $this->accommodationAmenities;
    }

    public function addAccommodationAmenity(AccommodationAmenity $accommodationAmenity): static
    {
        if (!$this->accommodationAmenities->contains($accommodationAmenity)) {
            $this->accommodationAmenities->add($accommodationAmenity);
            $accommodationAmenity->setAmenity($this);
        }

        return $this;
    }

    public function removeAccommodationAmenity(AccommodationAmenity $accommodationAmenity): static
    {
        if ($this->accommodationAmenities->removeElement($accommodationAmenity)) {
            // set the owning side to null (unless already changed)
            if ($accommodationAmenity->getAmenity() === $this) {
                $accommodationAmenity->setAmenity(null);
            }
        }

        return $this;
    }
}
