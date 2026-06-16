<?php

namespace App\Entity;

use App\Repository\AccommodationRepository;
use Doctrine\Common\Collections\ArrayCollection;
use Doctrine\Common\Collections\Collection;
use Doctrine\DBAL\Types\Types;
use Doctrine\ORM\Mapping as ORM;
use Vich\UploaderBundle\Mapping\Annotation as Vich;
use Symfony\Component\HttpFoundation\File\File;
use Gedmo\Mapping\Annotation as Gedmo;

#[ORM\Entity(repositoryClass: AccommodationRepository::class)]
#[Vich\Uploadable]
class Accommodation
{
    #[ORM\Id]
    #[ORM\GeneratedValue]
    #[ORM\Column]
    private ?int $id = null;

    #[ORM\Column(length: 255)]
    private ?string $name = null;

    // ✅ Slug for SEO-friendly URL
    #[Gedmo\Slug(fields: ['name'])]
    #[ORM\Column(length: 255, unique: true)]
    private ?string $slug = null;

    #[ORM\Column(length: 255)]
    private ?string $type = null;

    #[ORM\Column(length: 255)]
    private ?string $address = null;

    /**
     * ✅ Money stored as DECIMAL in DB, mapped as string in PHP (no float)
     * Price is auto-calculated from rooms, default 0.00
     */
    #[ORM\Column(type: Types::DECIMAL, precision: 10, scale: 2, options: ['default' => '0.00'])]
    private string $price = '0.00';

    #[ORM\ManyToOne]
    private ?Destination $destination = null;

    /**
     * @var Collection<int, Room>
     */
    #[ORM\OneToMany(targetEntity: Room::class, mappedBy: 'accommodation')]
    private Collection $rooms;

    /**
     * @var Collection<int, AccommodationAmenity>
     */
    #[ORM\OneToMany(targetEntity: AccommodationAmenity::class, mappedBy: 'accommodation')]
    private Collection $amenity;

    // Image fields
    #[Vich\UploadableField(mapping: 'accommodation_images', fileNameProperty: 'imageName')]
    private ?File $imageFile = null;

    #[ORM\Column(type: Types::STRING, length: 255, nullable: true)]
    private ?string $imageName = null;

    #[ORM\Column(type: Types::DATETIME_IMMUTABLE, nullable: true)]
    private ?\DateTimeImmutable $updatedAt = null;

    // ✅ Map coordinates for geolocation (NOT money, float is ok here)
    #[ORM\Column(type: Types::FLOAT, nullable: true)]
    private ?float $latitude = null;

    #[ORM\Column(type: Types::FLOAT, nullable: true)]
    private ?float $longitude = null;

    public function __construct()
    {
        $this->rooms = new ArrayCollection();
        $this->amenity = new ArrayCollection();
        $this->price = '0.00';
    }

    private function normalizeMoney(float|int|string $value): string
    {
        return number_format((float) $value, 2, '.', '');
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

    // ✅ Slug getter/setter
    public function getSlug(): ?string
    {
        return $this->slug;
    }

    public function setSlug(string $slug): static
    {
        $this->slug = $slug;
        return $this;
    }

    public function getType(): ?string
    {
        return $this->type;
    }

    public function setType(string $type): static
    {
        $this->type = $type;
        return $this;
    }

    public function getAddress(): ?string
    {
        return $this->address;
    }

    public function setAddress(string $address): static
    {
        $this->address = $address;
        return $this;
    }

    /**
     * ✅ Price as string decimal (no float)
     */
    public function getPrice(): string
    {
        return $this->price;
    }

    public function setPrice(string $price): static
    {
        $this->price = $this->normalizeMoney($price);
        return $this;
    }

    /**
     * ✅ Optional helper for templates if you want float display (DO NOT use for calculations)
     */
    public function getPriceAsFloat(): float
    {
        return (float) $this->price;
    }

    public function getDestination(): ?Destination
    {
        return $this->destination;
    }

    public function setDestination(?Destination $destination): static
    {
        $this->destination = $destination;
        return $this;
    }

    /**
     * @return Collection<int, Room>
     */
    public function getRooms(): Collection
    {
        return $this->rooms;
    }

    public function addRoom(Room $room): static
    {
        if (!$this->rooms->contains($room)) {
            $this->rooms->add($room);
            $room->setAccommodation($this);
        }
        return $this;
    }

    public function removeRoom(Room $room): static
    {
        if ($this->rooms->removeElement($room)) {
            if ($room->getAccommodation() === $this) {
                $room->setAccommodation(null);
            }
        }
        return $this;
    }

    /**
     * @return Collection<int, AccommodationAmenity>
     */
    public function getAmenity(): Collection
    {
        return $this->amenity;
    }

    public function addAmenity(AccommodationAmenity $amenity): static
    {
        if (!$this->amenity->contains($amenity)) {
            $this->amenity->add($amenity);
            $amenity->setAccommodation($this);
        }
        return $this;
    }

    public function removeAmenity(AccommodationAmenity $amenity): static
    {
        if ($this->amenity->removeElement($amenity)) {
            if ($amenity->getAccommodation() === $this) {
                $amenity->setAccommodation(null);
            }
        }
        return $this;
    }

    public function setImageFile(?File $imageFile = null): void
    {
        $this->imageFile = $imageFile;
        if (null !== $imageFile) {
            $this->updatedAt = new \DateTimeImmutable();
        }
    }

    public function getImageFile(): ?File
    {
        return $this->imageFile;
    }

    public function setImageName(?string $imageName): void
    {
        $this->imageName = $imageName;
    }

    public function getImageName(): ?string
    {
        return $this->imageName;
    }

    public function getUpdatedAt(): ?\DateTimeImmutable
    {
        return $this->updatedAt;
    }

    public function setUpdatedAt(?\DateTimeImmutable $updatedAt): static
    {
        $this->updatedAt = $updatedAt;
        return $this;
    }

    // ✅ Latitude getter/setter
    public function getLatitude(): ?float
    {
        return $this->latitude;
    }

    public function setLatitude(?float $latitude): static
    {
        $this->latitude = $latitude;
        return $this;
    }

    // ✅ Longitude getter/setter
    public function getLongitude(): ?float
    {
        return $this->longitude;
    }

    public function setLongitude(?float $longitude): static
    {
        $this->longitude = $longitude;
        return $this;
    }

    // ✅ Check if coordinates exist
    public function hasCoordinates(): bool
    {
        return $this->latitude !== null && $this->longitude !== null;
    }
}