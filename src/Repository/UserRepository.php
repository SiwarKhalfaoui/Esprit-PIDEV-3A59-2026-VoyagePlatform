<?php

namespace App\Repository;

use App\Entity\User;
use Doctrine\Bundle\DoctrineBundle\Repository\ServiceEntityRepository;
use Doctrine\Persistence\ManagerRegistry;

/**
 * @extends ServiceEntityRepository<User>
 */
class UserRepository extends ServiceEntityRepository
{
    public function __construct(ManagerRegistry $registry)
    {
        parent::__construct($registry, User::class);
    }

    //    /**
    //     * @return User[] Returns an array of User objects
    //     */
    //    public function findByExampleField($value): array
    //    {
    //        return $this->createQueryBuilder('u')
    //            ->andWhere('u.exampleField = :val')
    //            ->setParameter('val', $value)
    //            ->orderBy('u.id', 'ASC')
    //            ->setMaxResults(10)
    //            ->getQuery()
    //            ->getResult()
    //        ;
    //    }

    //    public function findOneBySomeField($value): ?User
    //    {
    //        return $this->createQueryBuilder('u')
    //            ->andWhere('u.exampleField = :val')
    //            ->setParameter('val', $value)
    //            ->getQuery()
    //            ->getOneOrNullResult()
    //        ;
    //    }

    public function findBySearch(string $search)
    {
        return $this->createQueryBuilder('u')
            ->where('u.nom LIKE :val OR u.prenom LIKE :val OR u.email LIKE :val')
            ->setParameter('val', '%'.$search.'%')
            ->getQuery()
            ->getResult();
    }

    public function findByOrder(string $order)
    {
        $order = strtoupper($order) === 'DESC' ? 'DESC' : 'ASC';

        return $this->createQueryBuilder('u')
            ->orderBy('u.nom', $order)
            ->getQuery()
            ->getResult();
    }

    public function countByRole()
{
    return $this->createQueryBuilder('u')
        ->select('u.role, count(u.id) as count')
        ->groupBy('u.role')
        ->getQuery()
        ->getResult();
}

public function findLatestUsers(int $limit = 5)
{
    return $this->createQueryBuilder('u')
        ->orderBy('u.id', 'DESC') // On suppose que l'ID s'incrémente
        ->setMaxResults($limit)
        ->getQuery()
        ->getResult();
}
}
