<?php

namespace App\Entity;

use App\Repository\RoomRepository;
use Doctrine\Common\Collections\ArrayCollection;
use Doctrine\Common\Collections\Collection;
use Doctrine\DBAL\Types\Types;
use Doctrine\ORM\Mapping as ORM;

#[ORM\Entity(repositoryClass: RoomRepository::class)]
class Room
{
    #[ORM\Id]
    #[ORM\GeneratedValue]
    #[ORM\Column]
    private ?int $id = null;

    #[ORM\Column]
    private ?int $roomnumber = null;

    #[ORM\Column]
    private ?int $capacity = null;

    /**
     * ✅ FIX: price stored as DECIMAL instead of float
     */
    #[ORM\Column(type: Types::DECIMAL, precision: 10, scale: 2)]
    private string $price = '0.00';

    #[ORM\Column(name: 'is_available')]
    private ?bool $isAvailable = null;

    #[ORM\ManyToOne(inversedBy: 'rooms')]
    #[ORM\JoinColumn(nullable: false)]
    private ?Accommodation $accommodation = null;

    /**
     * @var Collection<int, AccommodationReservation>
     */
    #[ORM\OneToMany(targetEntity: AccommodationReservation::class, mappedBy: 'room')]
    private Collection $reservations;

    public function __construct()
    {
        $this->reservations = new ArrayCollection();
    }

    /**
     * Normalize money format
     */
    private function normalizeMoney(float|int|string $value): string
    {
        return number_format((float) $value, 2, '.', '');
    }

    public function getId(): ?int
    {
        return $this->id;
    }

    public function getRoomnumber(): ?int
    {
        return $this->roomnumber;
    }

    public function setRoomnumber(int $roomnumber): static
    {
        $this->roomnumber = $roomnumber;

        return $this;
    }

    public function getCapacity(): ?int
    {
        return $this->capacity;
    }

    public function setCapacity(int $capacity): static
    {
        $this->capacity = $capacity;

        return $this;
    }

    /**
     * ✅ Return price as string (decimal)
     */
    public function getPrice(): string
    {
        return $this->price;
    }

    /**
     * ✅ Set price safely
     */
    public function setPrice(string|float|int $price): static
    {
        $this->price = $this->normalizeMoney($price);

        return $this;
    }

    /**
     * Optional helper if you need float display
     */
    public function getPriceAsFloat(): float
    {
        return (float) $this->price;
    }

    public function isAvailable(): ?bool
    {
        return $this->isAvailable;
    }

    public function setIsAvailable(bool $isAvailable): static
    {
        $this->isAvailable = $isAvailable;

        return $this;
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

    /**
     * @return Collection<int, AccommodationReservation>
     */
    public function getReservations(): Collection
    {
        return $this->reservations;
    }

    public function addReservation(AccommodationReservation $reservation): static
    {
        if (!$this->reservations->contains($reservation)) {
            $this->reservations->add($reservation);
            $reservation->setRoom($this);
        }

        return $this;
    }

    public function removeReservation(AccommodationReservation $reservation): static
    {
        if ($this->reservations->removeElement($reservation)) {
            if ($reservation->getRoom() === $this) {
                $reservation->setRoom(null);
            }
        }

        return $this;
    }
}