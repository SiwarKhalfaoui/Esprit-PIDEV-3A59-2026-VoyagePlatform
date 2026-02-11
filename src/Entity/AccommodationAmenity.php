<?php

namespace App\Entity;

use App\Repository\AccommodationAmenityRepository;
use Doctrine\ORM\Mapping as ORM;

#[ORM\Entity(repositoryClass: AccommodationAmenityRepository::class)]
class AccommodationAmenity
{
    #[ORM\Id]
    #[ORM\GeneratedValue]
    #[ORM\Column]
    private ?int $id = null;

    #[ORM\ManyToOne(inversedBy: 'amenity')]
    private ?Accommodation $accommodation = null;

    #[ORM\ManyToOne(inversedBy: 'accommodationAmenities')]
    #[ORM\JoinColumn(nullable: false)]
    private ?Amenity $amenity = null;

    public function getId(): ?int
    {
        return $this->id;
    }

    public function getAccommodation(): ?Accommodation
    {
        return $this->accommodation;
    }

    public function setAccommodation(?Accommodation $accommodation): static
    {
        $this->accommodation = $accommodation;

        return $this;
    }

    public function getAmenity(): ?Amenity
    {
        return $this->amenity;
    }

    public function setAmenity(?Amenity $amenity): static
    {
        $this->amenity = $amenity;

        return $this;
    }
}
