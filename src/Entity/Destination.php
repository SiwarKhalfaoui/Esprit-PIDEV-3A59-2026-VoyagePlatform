<?php

namespace App\Entity;

use App\Repository\DestinationRepository;
use Doctrine\Common\Collections\ArrayCollection;
use Doctrine\Common\Collections\Collection;
use Doctrine\DBAL\Types\Types;
use Doctrine\ORM\Mapping as ORM;
use Symfony\Component\HttpFoundation\File\File;
use Vich\UploaderBundle\Mapping\Annotation as Vich;

#[ORM\Entity(repositoryClass: DestinationRepository::class)]
#[Vich\Uploadable]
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

    /**
     * ✅ Stored in DB (this is what Twig was calling: destination.imageName)
     */
    #[ORM\Column(length: 255, nullable: true)]
    private ?string $imageName = null;

    /**
     * ✅ Not stored in DB. Vich uses it to upload.
     */
    #[Vich\UploadableField(mapping: 'destination_images', fileNameProperty: 'imageName')]
    private ?File $imageFile = null;

    /**
     * ✅ Needed so Doctrine detects changes when uploading a new file
     */
    #[ORM\Column(type: Types::DATETIME_MUTABLE, nullable: true)]
    private ?\DateTimeInterface $updatedAt = null;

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

    public function getImageName(): ?string
    {
        return $this->imageName;
    }

    public function setImageName(?string $imageName): static
    {
        $this->imageName = $imageName;
        return $this;
    }

    public function getImageFile(): ?File
    {
        return $this->imageFile;
    }

    public function setImageFile(?File $imageFile = null): static
    {
        $this->imageFile = $imageFile;

        if ($imageFile !== null) {
            // ✅ forces Doctrine update
            $this->updatedAt = new \DateTime();
        }

        return $this;
    }

    public function getUpdatedAt(): ?\DateTimeInterface
    {
        return $this->updatedAt;
    }

    public function setUpdatedAt(?\DateTimeInterface $updatedAt): static
    {
        $this->updatedAt = $updatedAt;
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
