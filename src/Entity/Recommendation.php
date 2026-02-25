<?php

namespace App\Entity;

use App\Repository\RecommendationRepository;
use Doctrine\Common\Collections\ArrayCollection;
use Doctrine\Common\Collections\Collection;
use Doctrine\ORM\Mapping as ORM;
use App\Entity\RecommendationFeedback;

#[ORM\Entity(repositoryClass: RecommendationRepository::class)]
class Recommendation
{
    #[ORM\Id]
    #[ORM\GeneratedValue]
    #[ORM\Column]
    private ?int $id = null;

    #[ORM\ManyToOne(inversedBy: 'recommendations')]
    private ?User $user = null;

    #[ORM\ManyToOne(inversedBy: 'recommendations')]
    private ?Destination $destination = null;

    #[ORM\Column]
    private ?float $score = null;

    #[ORM\Column(length: 255)]
    private ?string $reason = null;

    #[ORM\Column]
    private ?\DateTimeImmutable $createdAt = null;

    /**
     * @var Collection<int, RecommendationFeedback>
     */
    #[ORM\OneToMany(
        mappedBy: 'recommendation',
        targetEntity: RecommendationFeedback::class,
        orphanRemoval: true
    )]
    private Collection $recommendationFeedbacks;

    public function __construct()
    {
        $this->recommendationFeedbacks = new ArrayCollection();
    }

    public function getId(): ?int
    {
        return $this->id;
    }

    public function getUser(): ?User
    {
        return $this->user;
    }

    public function setUser(?User $user): static
    {
        $this->user = $user;
        return $this;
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

    public function getScore(): ?float
    {
        return $this->score;
    }

    public function setScore(float $score): static
    {
        $this->score = $score;
        return $this;
    }

    public function getReason(): ?string
    {
        return $this->reason;
    }

    public function setReason(string $reason): static
    {
        $this->reason = $reason;
        return $this;
    }

    public function getCreatedAt(): ?\DateTimeImmutable
    {
        return $this->createdAt;
    }

    public function setCreatedAt(\DateTimeImmutable $createdAt): static
    {
        $this->createdAt = $createdAt;
        return $this;
    }

    /**
     * @return Collection<int, RecommendationFeedback>
     */
    public function getRecommendationFeedbacks(): Collection
    {
        return $this->recommendationFeedbacks;
    }

    public function addRecommendationFeedback(RecommendationFeedback $feedback): static
    {
        if (!$this->recommendationFeedbacks->contains($feedback)) {
            $this->recommendationFeedbacks->add($feedback);
            $feedback->setRecommendation($this);
        }

        return $this;
    }

    public function getLikesCount(): int
{
    return $this->recommendationFeedbacks
        ->filter(fn($f) => $f->isLiked())
        ->count();
}


    public function removeRecommendationFeedback(RecommendationFeedback $feedback): static
    {
        if ($this->recommendationFeedbacks->removeElement($feedback)) {
            if ($feedback->getRecommendation() === $this) {
                $feedback->setRecommendation(null);
            }
        }

        return $this;
    }
}