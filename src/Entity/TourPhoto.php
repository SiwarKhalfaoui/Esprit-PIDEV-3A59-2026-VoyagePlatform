<?php

namespace App\Entity;

use Doctrine\ORM\Mapping as ORM;
use Symfony\Component\Validator\Constraints as Assert;
use Symfony\Component\HttpFoundation\File\UploadedFile;

#[ORM\Entity]
#[ORM\Table(name: 'tour_photo')]
class TourPhoto
{
    #[ORM\Id]
    #[ORM\GeneratedValue]
    #[ORM\Column(type: 'integer')]
    private ?int $id = null;

    #[ORM\Column(name: 'image', type: 'string', length: 255, nullable: true)]
    private ?string $image = null;

    #[ORM\Column(type: 'string', length: 255, nullable: true)]
    #[Assert\Length(max: 255)]
    private ?string $caption = null;

    #[ORM\ManyToOne(targetEntity: Tour::class, inversedBy: 'photos')]
    #[ORM\JoinColumn(nullable: false, onDelete: 'CASCADE')]
    private ?Tour $tour = null;

    // temporary file during upload (not persisted)
    private ?UploadedFile $imageFile = null;

    public function getId(): ?int { return $this->id; }

    public function getImage(): ?string { return $this->image; }
    public function setImage(?string $image): static
    {
        $this->image = $image;
        return $this;
    }

    public function getCaption(): ?string { return $this->caption; }
    public function setCaption(?string $caption): static
    {
        $this->caption = $caption === null ? null : trim(strip_tags($caption));
        return $this;
    }

    public function getTour(): ?Tour { return $this->tour; }
    public function setTour(?Tour $tour): static
    {
        $this->tour = $tour;
        return $this;
    }

    public function getImageFile(): ?UploadedFile { return $this->imageFile; }
    public function setImageFile(?UploadedFile $imageFile): static
    {
        $this->imageFile = $imageFile;
        return $this;
    }
}