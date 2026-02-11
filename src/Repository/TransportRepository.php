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

        if ($query) {
            $qb->andWhere('t.companyName LIKE :query OR t.departureCity LIKE :query OR t.arrivalCity LIKE :query')
               ->setParameter('query', '%' . $query . '%');
        }
        if ($type) {
            $qb->andWhere('t.type = :type')->setParameter('type', $type);
        }
        if ($minPrice !== null) {
            $qb->andWhere('CAST(t.price AS DECIMAL(10,2)) >= :minPrice')->setParameter('minPrice', $minPrice);
        }
        if ($maxPrice !== null) {
            $qb->andWhere('CAST(t.price AS DECIMAL(10,2)) <= :maxPrice')->setParameter('maxPrice', $maxPrice);
        }

        $allowedSorts = ['price', 'companyName', 'durationMinutes', 'createdAt', 'id', 'availableSeats'];
        if (in_array($sortBy, $allowedSorts)) {
            $qb->orderBy('t.' . $sortBy, strtoupper($order) === 'DESC' ? 'DESC' : 'ASC');
        }
        return $qb->getQuery()->getResult();
    }

    public function findByDateRange(?\DateTimeInterface $startDate, ?\DateTimeInterface $endDate): array
    {
        $qb = $this->createQueryBuilder('t')
            ->leftJoin('t.schedules', 's')
            ->addSelect('s');
        if ($startDate) $qb->andWhere('s.departureDate >= :startDate')->setParameter('startDate', $startDate);
        if ($endDate) $qb->andWhere('s.departureDate <= :endDate')->setParameter('endDate', $endDate);
        return $qb->getQuery()->getResult();
    }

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
