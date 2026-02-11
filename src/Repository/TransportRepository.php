<?php

namespace App\Repository;

use App\Entity\Transport;
use Doctrine\Bundle\DoctrineBundle\Repository\ServiceEntityRepository;
use Doctrine\Persistence\ManagerRegistry;

/**
 * @extends ServiceEntityRepository<Transport>
 */
class TransportRepository extends ServiceEntityRepository
{
    public function __construct(ManagerRegistry $registry)
    {
        parent::__construct($registry, Transport::class);
    }

    /**
     * Advanced search with multiple filters
     */
    public function searchTransports(
        ?string $query = null,
        ?string $type = null,
        ?float $minPrice = null,
        ?float $maxPrice = null,
        ?string $sortBy = 'id',
        ?string $order = 'ASC'
    ): array {
        $qb = $this->createQueryBuilder('t')
            ->leftJoin('t.schedules', 's')
            ->addSelect('s');

        // Search in company name and cities
        if ($query) {
            $qb->andWhere('t.companyName LIKE :query OR t.departureCity LIKE :query OR t.arrivalCity LIKE :query')
               ->setParameter('query', '%' . $query . '%');
        }

        // Filter by type
        if ($type) {
            $qb->andWhere('t.type = :type')
               ->setParameter('type', $type);
        }

        // Filter by price range
        if ($minPrice !== null) {
            $qb->andWhere('CAST(t.price AS DECIMAL(10,2)) >= :minPrice')
               ->setParameter('minPrice', $minPrice);
        }

        if ($maxPrice !== null) {
            $qb->andWhere('CAST(t.price AS DECIMAL(10,2)) <= :maxPrice')
               ->setParameter('maxPrice', $maxPrice);
        }

        // Sorting
        $allowedSorts = ['price', 'companyName', 'durationMinutes', 'createdAt', 'id', 'availableSeats'];
        if (in_array($sortBy, $allowedSorts)) {
            $qb->orderBy('t.' . $sortBy, strtoupper($order) === 'DESC' ? 'DESC' : 'ASC');
        }

        return $qb->getQuery()->getResult();
    }

    /**
     * Find transports with schedules in date range
     */
    public function findByDateRange(?\DateTimeInterface $startDate, ?\DateTimeInterface $endDate): array
    {
        $qb = $this->createQueryBuilder('t')
            ->leftJoin('t.schedules', 's')
            ->addSelect('s');

        if ($startDate) {
            $qb->andWhere('s.departureDate >= :startDate')
               ->setParameter('startDate', $startDate);
        }

        if ($endDate) {
            $qb->andWhere('s.departureDate <= :endDate')
               ->setParameter('endDate', $endDate);
        }

        return $qb->getQuery()->getResult();
    }

    /**
     * Get transports with most schedules
     */
    public function findMostPopular(int $limit = 5): array
    {
        return $this->createQueryBuilder('t')
            ->leftJoin('t.schedules', 's')
            ->addSelect('s')
            ->groupBy('t.id')
            ->orderBy('COUNT(s.id)', 'DESC')
            ->setMaxResults($limit)
            ->getQuery()
            ->getResult();
    }
}
