<?php

namespace App\Repository;

use App\Entity\AccommodationReservation;
use Doctrine\Bundle\DoctrineBundle\Repository\ServiceEntityRepository;
use Doctrine\Persistence\ManagerRegistry;

class AccommodationReservationRepository extends ServiceEntityRepository
{
    public function __construct(ManagerRegistry $registry)
    {
        parent::__construct($registry, AccommodationReservation::class);
    }

    public function isRoomAvailable(int $roomId, \DateTimeInterface $checkIn, \DateTimeInterface $checkOut): bool
    {
        $count = $this->createQueryBuilder('r')
            ->select('COUNT(r.id)')
            ->where('r.room = :roomId')
            ->andWhere('r.status NOT IN (:excluded)')
            ->andWhere('r.checkInDate < :checkOut')
            ->andWhere('r.checkOutDate > :checkIn')
            ->setParameter('roomId', $roomId)
            ->setParameter('excluded', [AccommodationReservation::STATUS_CANCELLED])
            ->setParameter('checkIn', $checkIn)
            ->setParameter('checkOut', $checkOut)
            ->getQuery()
            ->getSingleScalarResult();

        return (int) $count === 0;
    }

    public function findByUser(int $userId): array
    {
        return $this->createQueryBuilder('r')
            ->where('r.user = :userId')
            ->setParameter('userId', $userId)
            ->orderBy('r.createdAt', 'DESC')
            ->getQuery()
            ->getResult();
    }
}