<?php

namespace App\Repository;

use App\Entity\Transport;
use Doctrine\Bundle\DoctrineBundle\Repository\ServiceEntityRepository;
use Doctrine\ORM\Tools\Pagination\Paginator;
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
     * Advanced search with multiple filters.
     *
     * Fix Doctrine Doctor: Uses Doctrine Paginator to safely combine
     * ORDER BY + LIMIT + collection JOIN without partial hydration.
     * Paginator executes 2 queries: one for IDs (with LIMIT), one for entities.
     */
    public function searchTransports(
        ?string $query = null,
        ?string $type = null,
        ?float $minPrice = null,
        ?float $maxPrice = null,
        ?string $sortBy = 'id',
        ?string $order = 'ASC',
        int $limit = 50
    ): array {
        $qb = $this->createQueryBuilder('t')
            ->leftJoin('t.schedules', 's')
            ->addSelect('s'); // eager load schedules — avoids N+1 lazy loading

        if ($query) {
            $qb->andWhere('t.companyName LIKE :query OR t.departureCity LIKE :query OR t.arrivalCity LIKE :query')
               ->setParameter('query', '%' . $query . '%');
        }

        if ($type) {
            $qb->andWhere('t.type = :type')
               ->setParameter('type', $type);
        }

        if ($minPrice !== null) {
            $qb->andWhere('CAST(t.price AS DECIMAL(10,2)) >= :minPrice')
               ->setParameter('minPrice', $minPrice);
        }

        if ($maxPrice !== null) {
            $qb->andWhere('CAST(t.price AS DECIMAL(10,2)) <= :maxPrice')
               ->setParameter('maxPrice', $maxPrice);
        }

        // Sorting whitelist — prevents SQL injection
        $allowedSorts = ['price', 'companyName', 'durationMinutes', 'createdAt', 'id', 'availableSeats'];
        if (in_array($sortBy, $allowedSorts, true)) {
            $qb->orderBy('t.' . $sortBy, strtoupper($order) === 'DESC' ? 'DESC' : 'ASC');
        }

        $qb->setMaxResults($limit);

        // Doctrine Paginator handles LIMIT + collection JOIN correctly
        // by running 2 queries: one for entity IDs, one for full entity data
        $paginator = new Paginator($qb, fetchJoinCollection: true);

        return iterator_to_array($paginator->getIterator());
    }

    /**
     * Find transports with schedules in date range.
     * Uses EXISTS subquery to filter without collection JOIN conflict.
     */
    public function findByDateRange(
        ?\DateTimeInterface $startDate,
        ?\DateTimeInterface $endDate,
        int $limit = 50
    ): array {
        $qb = $this->createQueryBuilder('t')
            ->leftJoin('t.schedules', 's')
            ->addSelect('s');

        if ($startDate || $endDate) {
            $subQb = $this->getEntityManager()->createQueryBuilder()
                ->select('1')
                ->from('App\Entity\TransportSchedule', 's2')
                ->where('s2.transport = t');

            if ($startDate) {
                $subQb->andWhere('s2.departureDate >= :startDate');
                $qb->setParameter('startDate', $startDate);
            }

            if ($endDate) {
                $subQb->andWhere('s2.departureDate <= :endDate');
                $qb->setParameter('endDate', $endDate);
            }

            $qb->andWhere($qb->expr()->exists($subQb->getDQL()));
        }

        $qb->setMaxResults($limit);

        $paginator = new Paginator($qb, fetchJoinCollection: true);

        return iterator_to_array($paginator->getIterator());
    }

    /**
     * Get transports with most schedules.
     */
    public function findMostPopular(int $limit = 5): array
    {
        return $this->createQueryBuilder('t')
            ->leftJoin('t.schedules', 's')
            ->groupBy('t.id')
            ->orderBy('COUNT(s.id)', 'DESC')
            ->setMaxResults($limit)
            ->getQuery()
            ->getResult();
    }
}