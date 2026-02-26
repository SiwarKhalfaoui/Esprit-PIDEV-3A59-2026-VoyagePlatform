<?php

namespace App\Repository;

use App\Entity\Trip;
use App\Model\TripSearch; // <-- important !
use Doctrine\Bundle\DoctrineBundle\Repository\ServiceEntityRepository;
use Doctrine\ORM\QueryBuilder;
use Doctrine\Persistence\ManagerRegistry;

/**
 * @extends ServiceEntityRepository<Trip>
 */
class TripRepository extends ServiceEntityRepository
{
    public function __construct(ManagerRegistry $registry)
    {
        parent::__construct($registry, Trip::class);
    }

    /**
     * Build a query builder with dynamic search filters.
     */
    public function createFilteredQueryBuilder(TripSearch $criteria): QueryBuilder
    {
        $qb = $this->createQueryBuilder('t');

        // Recherche destination (LIKE)
        if ($criteria->q !== null && $criteria->q !== '') {
            $qb->andWhere('LOWER(t.destination) LIKE :q')
               ->setParameter('q', '%'.mb_strtolower($criteria->q).'%');
        }

        // Prix minimum
        if ($criteria->minPrice !== null) {
            $qb->andWhere('t.price >= :minPrice')
               ->setParameter('minPrice', $criteria->minPrice);
        }

        // Prix maximum
        if ($criteria->maxPrice !== null) {
            $qb->andWhere('t.price <= :maxPrice')
               ->setParameter('maxPrice', $criteria->maxPrice);
        }

        // Date de début à partir de
        if ($criteria->startFrom !== null) {
            $qb->andWhere('t.startDate >= :startFrom')
               ->setParameter('startFrom', $criteria->startFrom);
        }

        // Date de fin au plus tard
        if ($criteria->endTo !== null) {
            $qb->andWhere('t.endDate <= :endTo')
               ->setParameter('endTo', $criteria->endTo);
        }

        // Tri sécurisé
        $allowedSorts = ['price', 'startDate', 'endDate'];
        $direction = strtolower((string) $criteria->direction);
        $direction = in_array($direction, ['asc', 'desc']) ? $direction : 'asc';

        if ($criteria->sort && in_array($criteria->sort, $allowedSorts)) {
            $qb->addOrderBy('t.' . $criteria->sort, $direction);
        } else {
            $qb->addOrderBy('t.startDate', 'asc'); // tri par défaut
        }

        return $qb;
    }

    // Tes méthodes existantes restent ici
}