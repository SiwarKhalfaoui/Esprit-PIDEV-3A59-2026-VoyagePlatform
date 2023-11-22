<?php

namespace App\Repository;

use App\Entity\BookSearch;
use Doctrine\Bundle\DoctrineBundle\Repository\ServiceEntityRepository;
use Doctrine\Persistence\ManagerRegistry;

/**
 * @extends ServiceEntityRepository<BookSearch>
 *
 * @method BookSearch|null find($id, $lockMode = null, $lockVersion = null)
 * @method BookSearch|null findOneBy(array $criteria, array $orderBy = null)
 * @method BookSearch[]    findAll()
 * @method BookSearch[]    findBy(array $criteria, array $orderBy = null, $limit = null, $offset = null)
 */
class BookSearchRepository extends ServiceEntityRepository
{
    public function __construct(ManagerRegistry $registry)
    {
        parent::__construct($registry, BookSearch::class);
    }

//    /**
//     * @return BookSearch[] Returns an array of BookSearch objects
//     */
//    public function findByExampleField($value): array
//    {
//        return $this->createQueryBuilder('b')
//            ->andWhere('b.exampleField = :val')
//            ->setParameter('val', $value)
//            ->orderBy('b.id', 'ASC')
//            ->setMaxResults(10)
//            ->getQuery()
//            ->getResult()
//        ;
//    }

//    public function findOneBySomeField($value): ?BookSearch
//    {
//        return $this->createQueryBuilder('b')
//            ->andWhere('b.exampleField = :val')
//            ->setParameter('val', $value)
//            ->getQuery()
//            ->getOneOrNullResult()
//        ;
//    }
}
