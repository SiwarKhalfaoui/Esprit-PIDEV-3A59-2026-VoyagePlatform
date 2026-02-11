<?php

namespace App\Entity;

use App\Repository\DestinationRepository;
use Doctrine\Common\Collections\ArrayCollection;
use Doctrine\Common\Collections\Collection;
use Doctrine\DBAL\Types\Types;
use Doctrine\ORM\Mapping as ORM;

#[ORM\Entity(repositoryClass: DestinationRepository::class)]
class Destination
{
    #[ORM\Id]
    #[ORM\GeneratedValue]
    #[ORM\Column]
    private ?int $id = null;

    #[ORM\Column(length: 255)]
    private ?string $name = null;

    #[ORM\Column(length: 255)]
    private ?string $country = null;

    #[ORM\Column(type: Types::TEXT, nullable: true)]
    private ?string $description = null;

    #[ORM\Column(nullable: true)]
    private ?\DateTime $createdat = null;

    /**
     * @var Collection<int, UserBehavior>
     */
    #[ORM\OneToMany(targetEntity: UserBehavior::class, mappedBy: 'destination')]
    private Collection $userBehaviors;

    /**
     * @var Collection<int, Recommendation>
     */
    #[ORM\OneToMany(targetEntity: Recommendation::class, mappedBy: 'destination')]
    private Collection $recommendations;

    public function __construct()
    {
        $this->userBehaviors = new ArrayCollection();
        $this->recommendations = new ArrayCollection();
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

    public function getCountry(): ?string
    {
        return $this->country;
    }

    public function setCountry(string $country): static
    {
        $this->country = $country;

        return $this;
    }

    public function getDescription(): ?string
    {
        return $this->description;
    }

    public function setDescription(?string $description): static
    {
        $this->description = $description;

        return $this;
    }

    public function getCreatedat(): ?\DateTime
    {
        return $this->createdat;
    }

    public function setCreatedat(?\DateTime $createdat): static
    {
        $this->createdat = $createdat;

        return $this;
    }

    /**
     * @return Collection<int, UserBehavior>
     */
    public function getUserBehaviors(): Collection
    {
        return $this->userBehaviors;
    }

    public function addUserBehavior(UserBehavior $userBehavior): static
    {
        if (!$this->userBehaviors->contains($userBehavior)) {
            $this->userBehaviors->add($userBehavior);
            $userBehavior->setDestination($this);
        }

        return $this;
    }

    public function removeUserBehavior(UserBehavior $userBehavior): static
    {
        if ($this->userBehaviors->removeElement($userBehavior)) {
            // set the owning side to null (unless already changed)
            if ($userBehavior->getDestination() === $this) {
                $userBehavior->setDestination(null);
            }
        }

        return $this;
    }

    /**
     * @return Collection<int, Recommendation>
     */
    public function getRecommendations(): Collection
    {
        return $this->recommendations;
    }

    public function addRecommendation(Recommendation $recommendation): static
    {
        if (!$this->recommendations->contains($recommendation)) {
            $this->recommendations->add($recommendation);
            $recommendation->setDestination($this);
        }

        return $this;
    }

    public function removeRecommendation(Recommendation $recommendation): static
    {
        if ($this->recommendations->removeElement($recommendation)) {
            // set the owning side to null (unless already changed)
            if ($recommendation->getDestination() === $this) {
                $recommendation->setDestination(null);
            }
        }

        return $this;
    }
}
