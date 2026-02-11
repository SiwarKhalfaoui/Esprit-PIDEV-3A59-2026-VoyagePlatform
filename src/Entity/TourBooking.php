<?php

namespace App\Entity;

use Doctrine\ORM\Mapping as ORM;

#[ORM\Entity]
class TourBooking
{
    #[ORM\Id]
    #[ORM\GeneratedValue]
    #[ORM\Column]
    private ?int $id = null;

    #[ORM\Column]
    private ?\DateTimeImmutable $bookingDate = null;

    #[ORM\Column]
    private ?int $numberOfPlaces = null;

    #[ORM\Column(length: 20)]
    private ?string $status = 'PENDING';

    #[ORM\ManyToOne(inversedBy: 'bookings')]
    #[ORM\JoinColumn(nullable: false)]
    private ?TourSchedule $schedule = null;

    public function __construct()
    {
        $this->bookingDate = new \DateTimeImmutable();
    }
}
