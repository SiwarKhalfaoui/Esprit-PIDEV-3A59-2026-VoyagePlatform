<?php

namespace App\Repository;

use App\Entity\Booking;
use Doctrine\Bundle\DoctrineBundle\Repository\ServiceEntityRepository;
use Doctrine\Persistence\ManagerRegistry;

/**
 * @extends ServiceEntityRepository<Booking>
 */
class BookingRepository extends ServiceEntityRepository
{
    public function __construct(ManagerRegistry $registry)
    {
        parent::__construct($registry, Booking::class);
    }

    /**
     * Return total passengers booked for a given transport schedule.
     * Counts both pending and confirmed bookings (ignores cancelled).
     */
    public function getTotalPassengersForSchedule(int $scheduleId): int
    {
        $qb = $this->createQueryBuilder('b')
            ->select('COALESCE(SUM(b.numberOfPassengers), 0)')
            ->andWhere('b.schedule = :id')
            ->andWhere('b.status IN (:states)')
            ->setParameter('id', $scheduleId)
            ->setParameter('states', ['pending', 'confirmed'])
            ->getQuery()
            ->getSingleScalarResult();

        return (int) $qb;
    }
}
