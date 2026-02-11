<?php

namespace App\Entity;

use App\Repository\AccommodationAmenityRepository;
use Doctrine\ORM\Mapping as ORM;
use Symfony\Bridge\Doctrine\Validator\Constraints\UniqueEntity;

#[ORM\Entity(repositoryClass: AccommodationAmenityRepository::class)]
#[ORM\Table(name: 'accommodation_amenity')]
#[ORM\UniqueConstraint(name: 'uniq_accommodation_amenity', columns: ['accommodation_id', 'amenity_id'])]
#[UniqueEntity(
    fields: ['accommodation', 'amenity'],
    message: 'This amenity is already added to this accommodation.'
)]
class AccommodationAmenity
{
    #[ORM\Id]
    #[ORM\GeneratedValue]
    #[ORM\Column]
    private ?int $id = null;

    #[ORM\ManyToOne(inversedBy: 'amenity')]
    #[ORM\JoinColumn(nullable: false, onDelete: 'CASCADE')]
    private ?Accommodation $accommodation = null;

    #[ORM\ManyToOne(inversedBy: 'accommodationAmenities')]
    #[ORM\JoinColumn(nullable: false, onDelete: 'CASCADE')]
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
