<?php

namespace App\Entity;

use App\Repository\TransportScheduleRepository;
use Doctrine\DBAL\Types\Types;
use Doctrine\ORM\Mapping as ORM;
use Symfony\Component\Validator\Constraints as Assert;

#[ORM\Entity(repositoryClass: TransportScheduleRepository::class)]
class TransportSchedule
{
    #[ORM\Id]
    #[ORM\GeneratedValue]
    #[ORM\Column]
    private ?int $id = null;

    #[ORM\ManyToOne(inversedBy: 'schedules')]
    #[ORM\JoinColumn(nullable: false)]
    #[Assert\NotNull(message: "Le transport est obligatoire")]
    private ?Transport $transport = null;

    #[ORM\Column(type: Types::DATETIME_MUTABLE)]
    #[Assert\NotBlank(message: "L'heure de départ est obligatoire")]
    #[Assert\Type(\DateTimeInterface::class)]
    private ?\DateTimeInterface $departureTime = null;

    #[ORM\Column(type: Types::DATETIME_MUTABLE)]
    #[Assert\NotBlank(message: "L'heure d'arrivée est obligatoire")]
    #[Assert\Type(\DateTimeInterface::class)]
    #[Assert\GreaterThan(
        propertyPath: 'departureTime',
        message: "L'heure d'arrivée doit être après l'heure de départ"
    )]
    private ?\DateTimeInterface $arrivalTime = null;

    #[ORM\Column]
    #[Assert\NotBlank]
    #[Assert\PositiveOrZero]
    #[Assert\Range(min: 0, max: 500)]
    private ?int $availableSeats = null;

    #[ORM\Column(length: 50)]
    #[Assert\NotBlank]
    #[Assert\Choice(
        choices: ['scheduled', 'delayed', 'cancelled', 'completed'],
        message: 'Statut invalide'
    )]
    private ?string $status = 'scheduled';

    #[ORM\Column(type: Types::DATE_MUTABLE)]
    #[Assert\NotBlank]
    #[Assert\GreaterThanOrEqual(
        value: 'today',
        message: 'La date ne peut pas être dans le passé'
    )]
    private ?\DateTimeInterface $departureDate = null;

    public function getId(): ?int
    {
        return $this->id;
    }

    public function getTransport(): ?Transport
    {
        return $this->transport;
    }

    public function setTransport(?Transport $transport): static
    {
        $this->transport = $transport;
        return $this;
    }

    public function getDepartureTime(): ?\DateTimeInterface
    {
        return $this->departureTime;
    }

    public function setDepartureTime(\DateTimeInterface $departureTime): static
    {
        $this->departureTime = $departureTime;
        return $this;
    }

    public function getArrivalTime(): ?\DateTimeInterface
    {
        return $this->arrivalTime;
    }

    public function setArrivalTime(\DateTimeInterface $arrivalTime): static
    {
        $this->arrivalTime = $arrivalTime;
        return $this;
    }

    public function getAvailableSeats(): ?int
    {
        return $this->availableSeats;
    }

    public function setAvailableSeats(int $availableSeats): static
    {
        $this->availableSeats = $availableSeats;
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

    public function getDepartureDate(): ?\DateTimeInterface
    {
        return $this->departureDate;
    }

    public function setDepartureDate(\DateTimeInterface $departureDate): static
    {
        $this->departureDate = $departureDate;
        return $this;
    }

    // Méthode utile
    public function getStatusLabel(): string
    {
        $statuses = [
            'scheduled' => 'Programmé',
            'delayed' => 'Retardé',
            'cancelled' => 'Annulé',
            'completed' => 'Terminé'
        ];

        return $statuses[$this->status] ?? $this->status;
    }
}