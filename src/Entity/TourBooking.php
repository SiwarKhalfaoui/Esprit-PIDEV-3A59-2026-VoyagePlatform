<?php

namespace App\Entity;

use Doctrine\ORM\Mapping as ORM;
use Symfony\Component\Validator\Constraints as Assert;

#[ORM\Entity]
#[ORM\HasLifecycleCallbacks]
class TourBooking
{
    #[ORM\Id]
    #[ORM\GeneratedValue]
    #[ORM\Column]
    private ?int $id = null;

    #[ORM\Column]
    #[Assert\NotNull]
    private ?\DateTimeImmutable $bookingDate = null;

    #[ORM\Column]
    #[Assert\NotNull(message: 'Number of places is required.')]
    #[Assert\Positive(message: 'Number of places must be > 0.')]
    private ?int $numberOfPlaces = null;

    #[ORM\Column(length: 20)]
    #[Assert\NotBlank]
    #[Assert\Choice(choices: ['PENDING', 'CONFIRMED', 'CANCELLED'], message: 'Invalid status.')]
    private ?string $status = 'PENDING';

    #[ORM\ManyToOne(inversedBy: 'bookings')]
    #[ORM\JoinColumn(nullable: false)]
    #[Assert\NotNull(message: 'Schedule is required.')]
    private ?TourSchedule $schedule = null;

    #[ORM\PrePersist]
    public function onCreate(): void
    {
        $this->bookingDate ??= new \DateTimeImmutable();
        $this->status ??= 'PENDING';
    }

    public function getId(): ?int
    {
        return $this->id;
    }

    public function getBookingDate(): ?\DateTimeImmutable
    {
        return $this->bookingDate;
    }

    public function setBookingDate(\DateTimeImmutable $bookingDate): static
    {
        $this->bookingDate = $bookingDate;

        return $this;
    }

    public function getNumberOfPlaces(): ?int
    {
        return $this->numberOfPlaces;
    }

    public function setNumberOfPlaces(int $numberOfPlaces): static
    {
        $this->numberOfPlaces = $numberOfPlaces;

        return $this;
    }

    public function getStatus(): ?string
    {
        return $this->status;
    }

    public function setStatus(string $status): static
    {
        $this->status = $status;

        return $this;
    }

    public function getSchedule(): ?TourSchedule
    {
        return $this->schedule;
    }

    public function setSchedule(?TourSchedule $schedule): static
    {
        $this->schedule = $schedule;

        return $this;
    }
}
