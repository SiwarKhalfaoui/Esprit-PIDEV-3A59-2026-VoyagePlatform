<?php

namespace App\Entity;

use Doctrine\ORM\Mapping as ORM;

#[ORM\Entity]
class TourSchedule
{
    #[ORM\Id, ORM\GeneratedValue, ORM\Column(type:"integer")]
    private ?int $id = null;

    #[ORM\Column(type:"time")]
    private ?\DateTimeInterface $startTime = null;

    #[ORM\Column(type:"time")]
    private ?\DateTimeInterface $endTime = null;

    #[ORM\ManyToOne(targetEntity: Tour::class, inversedBy: "schedules")]
    #[ORM\JoinColumn(nullable:false)]
    private ?Tour $tour = null;

    public function getId(): ?int { return $this->id; }
    public function getStartTime(): ?\DateTimeInterface { return $this->startTime; }
    public function setStartTime(?\DateTimeInterface $startTime): self { $this->startTime = $startTime; return $this; }
    public function getEndTime(): ?\DateTimeInterface { return $this->endTime; }
    public function setEndTime(?\DateTimeInterface $endTime): self { $this->endTime = $endTime; return $this; }
    public function getTour(): ?Tour { return $this->tour; }
    public function setTour(?Tour $tour): self { $this->tour = $tour; return $this; }
}
