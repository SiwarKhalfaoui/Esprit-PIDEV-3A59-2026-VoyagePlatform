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
            ->where('u.lastName LIKE :val OR u.firstName LIKE :val OR u.email LIKE :val')
            ->setParameter('val', '%'.$search.'%')
            ->getQuery()
            ->getResult();
    }

    public function findByOrder(string $order)
    {
        $order = strtoupper($order) === 'DESC' ? 'DESC' : 'ASC';

        return $this->createQueryBuilder('u')
            ->orderBy('u.lastName', $order)
            ->getQuery()
            ->getResult();
    }

    /**
     * Compte les utilisateurs par rôle (premier élément du tableau roles en JSON).
     * @return array<array{role: string, count: int}>
     */
    public function countByRole(): array
    {
        $conn = $this->getEntityManager()->getConnection();
        $sql = "SELECT JSON_UNQUOTE(JSON_EXTRACT(roles, '$[0]')) AS role, COUNT(id) AS count FROM `user` GROUP BY role";
        $result = $conn->executeQuery($sql)->fetchAllAssociative();

        return array_map(static function (array $row): array {
            return [
                'role' => $row['role'] ?? 'ROLE_USER',
                'count' => (int) $row['count'],
            ];
        }, $result);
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
