<?php

namespace App\Entity;

use App\Repository\TransportRepository;
use Doctrine\Common\Collections\ArrayCollection;
use Doctrine\Common\Collections\Collection;
use Doctrine\DBAL\Types\Types;
use Doctrine\ORM\Mapping as ORM;
use Symfony\Component\Validator\Constraints as Assert;
use Symfony\Component\HttpFoundation\File\File;
use Vich\UploaderBundle\Mapping\Annotation as Vich;
use Symfony\Component\Serializer\Annotation\Groups;

#[ORM\Entity(repositoryClass: TransportRepository::class)]
#[Vich\Uploadable]
class Transport
{
    #[ORM\Id]
    #[ORM\GeneratedValue]
    #[ORM\Column]
    // @phpstan-ignore-next-line (assigned by Doctrine via reflection, not directly in PHP code)
    private ?int $id = null;

    #[ORM\Column(length: 50)]
    #[Assert\NotBlank(message: "Le type de transport est obligatoire")]
    #[Assert\Choice(
        choices: ['plane', 'train', 'bus', 'ferry', 'car_rental'],
        message: 'Type invalide. Choisissez : plane, train, bus, ferry, ou car_rental'
    )]
    private ?string $type = null;

    #[ORM\Column(length: 255)]
    #[Assert\NotBlank(message: "Le nom de la compagnie est obligatoire")]
    #[Assert\Length(
        min: 2,
        max: 255,
        minMessage: "Le nom doit contenir au moins {{ limit }} caractères",
        maxMessage: "Le nom ne peut pas dépasser {{ limit }} caractères"
    )]
    private ?string $companyName = null;

    #[ORM\Column(length: 100)]
    #[Assert\NotBlank(message: "La ville de départ est obligatoire")]
    private ?string $departureCity = null;

    #[ORM\Column(length: 100)]
    #[Assert\NotBlank(message: "La ville d'arrivée est obligatoire")]
    private ?string $arrivalCity = null;

    #[ORM\Column(type: Types::DECIMAL, precision: 10, scale: 2)]
    #[Assert\NotBlank(message: "Le prix est obligatoire")]
    #[Assert\Positive(message: "Le prix doit être positif")]
    #[Assert\Range(
        min: 0,
        max: 10000,
        notInRangeMessage: 'Le prix doit être entre {{ min }}€ et {{ max }}€'
    )]
    private ?string $price = null;

    #[ORM\Column(nullable: true)]
    #[Assert\PositiveOrZero(message: "La durée doit être positive")]
    private ?int $durationMinutes = null;

    #[ORM\Column]
    #[Assert\NotBlank(message: "La capacité totale est obligatoire")]
    #[Assert\PositiveOrZero(message: "La capacité doit être positive")]
    #[Assert\Range(
        min: 1,
        max: 500,
        notInRangeMessage: 'La capacité doit être entre {{ min }} et {{ max }}'
    )]
    private ?int $availableSeats = null;

    #[ORM\Column(type: Types::TEXT, nullable: true)]
    #[Assert\Length(
        max: 2000,
        maxMessage: "La description ne peut pas dépasser {{ limit }} caractères"
    )]
    private ?string $description = null;

    #[ORM\Column(length: 500, nullable: true)]
    #[Assert\Url(message: "URL invalide")]
    private ?string $imageUrl = null;

    #[Vich\UploadableField(mapping: 'transport_images', fileNameProperty: 'imageName', size: 'imageSize')]
    private ?File $imageFile = null;

    #[ORM\Column(nullable: true)]
    private ?string $imageName = null;

    #[ORM\Column(nullable: true)]
    private ?int $imageSize = null;

    #[ORM\Column(nullable: true)]
    private ?\DateTimeImmutable $updatedAt = null;

    #[ORM\OneToMany(mappedBy: 'transport', targetEntity: TransportSchedule::class, cascade: ['persist', 'remove'], orphanRemoval: true)]
    private Collection $schedules;

    #[ORM\Column]
    private ?\DateTimeImmutable $createdAt = null;

    /**
     * Services/amenities included with this transport
     * Array of amenity keys: wifi, air_conditioning, comfortable_seats, toilets, power_outlets, luggage_included, meal_service, entertainment
     */
    #[ORM\Column(type: Types::JSON, nullable: true)]
    private ?array $amenities = [];

    public function __construct()
    {
        $this->schedules = new ArrayCollection();
        $this->createdAt = new \DateTimeImmutable();
        $this->amenities = [];
    }

    #[Groups('api:read')]
    public function getId(): ?int
    {
        return $this->id;
    }

    #[Groups('api:read')]
    public function getType(): ?string
    {
        return $this->type;
    }

    public function setType(string $type): static
    {
        $this->type = $type;
        return $this;
    }

    #[Groups('api:read')]
    public function getCompanyName(): ?string
    {
        return $this->companyName;
    }

    public function setCompanyName(string $companyName): static
    {
        $this->companyName = $companyName;
        return $this;
    }

    #[Groups('api:read')]
    public function getDepartureCity(): ?string
    {
        return $this->departureCity;
    }

    public function setDepartureCity(string $departureCity): static
    {
        $this->departureCity = $departureCity;
        return $this;
    }

    #[Groups('api:read')]
    public function getArrivalCity(): ?string
    {
        return $this->arrivalCity;
    }

    public function setArrivalCity(string $arrivalCity): static
    {
        $this->arrivalCity = $arrivalCity;
        return $this;
    }

    #[Groups('api:read')]
    public function getPrice(): ?string
    {
        return $this->price;
    }

    public function setPrice(string $price): static
    {
        $this->price = $price;
        return $this;
    }

    #[Groups('api:read')]
    public function getDurationMinutes(): ?int
    {
        return $this->durationMinutes;
    }

    public function setDurationMinutes(?int $durationMinutes): static
    {
        $this->durationMinutes = $durationMinutes;
        return $this;
    }

    #[Groups('api:read')]
    public function getAvailableSeats(): ?int
    {
        return $this->availableSeats;
    }

    public function setAvailableSeats(int $availableSeats): static
    {
        $this->availableSeats = $availableSeats;
        return $this;
    }

    #[Groups('api:read')]
    public function getDescription(): ?string
    {
        return $this->description;
    }

    public function setDescription(?string $description): static
    {
        $this->description = $description;
        return $this;
    }

    #[Groups('api:read')]
    public function getImageUrl(): ?string
    {
        return $this->imageUrl;
    }

    public function setImageUrl(?string $imageUrl): static
    {
        $this->imageUrl = $imageUrl;
        return $this;
    }

    #[Groups('api:read')]
    public function getCreatedAt(): ?\DateTimeImmutable
    {
        return $this->createdAt;
    }

    public function setCreatedAt(\DateTimeImmutable $createdAt): static
    {
        $this->createdAt = $createdAt;
        return $this;
    }

    #[Groups('api:read')]
    public function getAmenities(): ?array
    {
        return $this->amenities ?? [];
    }

    public function setAmenities(?array $amenities): static
    {
        $this->amenities = $amenities;
        return $this;
    }

    /**
     * Get human-readable amenity labels
     */
    public function getAmenityLabels(): array
    {
        $labels = [
            'wifi' => 'Wi-Fi gratuit',
            'air_conditioning' => 'Climatisation',
            'comfortable_seats' => 'Sièges confortables',
            'toilets' => 'Toilettes à bord',
            'power_outlets' => 'Prises électriques',
            'luggage_included' => 'Bagages inclus',
            'meal_service' => 'Service de repas',
            'entertainment' => 'Divertissement à bord',
        ];

        $result = [];
        foreach ($this->getAmenities() as $amenity) {
            if (isset($labels[$amenity])) {
                $result[$amenity] = $labels[$amenity];
            }
        }

        return $result;
    }

    /**
     * @return Collection<int, TransportSchedule>
     */
    public function getSchedules(): Collection
    {
        return $this->schedules;
    }

    public function addSchedule(TransportSchedule $schedule): static
    {
        if (!$this->schedules->contains($schedule)) {
            $this->schedules->add($schedule);
            $schedule->setTransport($this);
        }
        return $this;
    }

    public function removeSchedule(TransportSchedule $schedule): static
    {
        if ($this->schedules->removeElement($schedule)) {
            if ($schedule->getTransport() === $this) {
                $schedule->setTransport(null);
            }
        }
        return $this;
    }

    // Méthode utile pour afficher la durée formatée
    public function getDurationFormatted(): string
    {
        if (!$this->durationMinutes) {
            return 'N/A';
        }

        $hours = floor($this->durationMinutes / 60);
        $minutes = $this->durationMinutes % 60;

        return sprintf('%dh%02d', $hours, $minutes);
    }

    // Méthode pour afficher le type en français
    public function getTypeLabel(): string
    {
        $types = [
            'plane' => 'Avion',
            'train' => 'Train',
            'bus' => 'Bus',
            'ferry' => 'Ferry',
            'car_rental' => 'Location de voiture'
        ];

        return $types[$this->type] ?? $this->type;
    }

    public function setImageFile(?File $imageFile = null): void
    {
        $this->imageFile = $imageFile;

        if (null !== $imageFile) {
            // Il faut mettre à jour updatedAt pour que Doctrine détecte le changement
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

    #[Groups('api:read')]
    public function getImageName(): ?string
    {
        return $this->imageName;
    }

    public function setImageSize(?int $imageSize): void
    {
        $this->imageSize = $imageSize;
    }

    public function getImageSize(): ?int
    {
        return $this->imageSize;
    }

    public function getUpdatedAt(): ?\DateTimeImmutable
    {
        return $this->updatedAt;
    }

    public function setUpdatedAt(?\DateTimeImmutable $updatedAt): void
    {
        $this->updatedAt = $updatedAt;
    }

    // Virtual property for JavaFX — returns the best available image path
    #[Groups('api:read')]
    public function getImagePath(): ?string
    {
        if ($this->imageName) {
            return '/uploads/transports/' . $this->imageName;
        }

        return $this->imageUrl;
    }
}