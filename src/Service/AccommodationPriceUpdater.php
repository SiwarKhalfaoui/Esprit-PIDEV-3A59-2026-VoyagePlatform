<?php

namespace App\Service;

use App\Entity\Accommodation;
use App\Repository\RoomRepository;
use Doctrine\ORM\EntityManagerInterface;

class AccommodationPriceUpdater
{
    public function __construct(
        private RoomRepository $roomRepository,
        private EntityManagerInterface $em
    ) {}

    /**
     * Sets Accommodation.price = MIN(available room prices)
     * If no available rooms -> sets price = 0
     */
    public function updatePrice(Accommodation $accommodation): void
    {
        $minPrice = $this->roomRepository->createQueryBuilder('r')
            ->select('MIN(r.price) as minPrice')
            ->andWhere('r.accommodation = :acc')
            ->andWhere('r.isAvailable = :available')
            ->setParameter('acc', $accommodation)
            ->setParameter('available', true)
            ->getQuery()
            ->getSingleScalarResult();

        $accommodation->setPrice((string) ($minPrice !== null ? $minPrice : 0));

        $this->em->persist($accommodation);
        $this->em->flush();
    }
}