<?php

namespace App\Repository;

use App\Entity\Accommodation;
use Doctrine\Bundle\DoctrineBundle\Repository\ServiceEntityRepository;
use Doctrine\Persistence\ManagerRegistry;

/**
 * @extends ServiceEntityRepository<Accommodation>
 */
class AccommodationRepository extends ServiceEntityRepository
{
    public function __construct(ManagerRegistry $registry)
    {
        parent::__construct($registry, Accommodation::class);
    }

    /**
     * Search accommodations by name, type, address, or destination
     * @return Accommodation[]
     */
    public function findBySearchQuery(string $query): array
    {
        return $this->createQueryBuilder('a')
            ->leftJoin('a.destination', 'd')
            ->where('a.name LIKE :query')
            ->orWhere('a.type LIKE :query')
            ->orWhere('a.address LIKE :query')
            ->orWhere('d.name LIKE :query')
            ->orWhere('d.country LIKE :query')
            ->setParameter('query', '%' . $query . '%')
            ->orderBy('a.name', 'ASC')
            ->getQuery()
            ->getResult();
    }

    /**
     * Find accommodations near a location using Haversine formula
     * @return Accommodation[]
     */
    public function findNearLocation(float $lat, float $lng, float $radiusKm): array
    {
        $conn = $this->getEntityManager()->getConnection();
        
        $sql = '
            SELECT a.*, 
                (6371 * acos(
                    cos(radians(:lat)) * cos(radians(a.latitude)) * 
                    cos(radians(a.longitude) - radians(:lng)) + 
                    sin(radians(:lat)) * sin(radians(a.latitude))
                )) AS distance
            FROM accommodation a
            WHERE a.latitude IS NOT NULL AND a.longitude IS NOT NULL
            HAVING distance < :radius
            ORDER BY distance
        ';
        
        $stmt = $conn->prepare($sql);
        $stmt = $conn->prepare($sql);

        $stmt->bindValue('lat', $lat);
        $stmt->bindValue('lng', $lng);
        $stmt->bindValue('radius', $radiusKm);

        $result = $stmt->executeQuery();
        $rows = $result->fetchAllAssociative();        
        $ids = array_column($result->fetchAllAssociative(), 'id');
        
        if (empty($ids)) {
            return [];
        }
        
        return $this->createQueryBuilder('a')
            ->where('a.id IN (:ids)')
            ->setParameter('ids', $ids)
            ->getQuery()
            ->getResult();
    }

    /**
     * Find accommodations with coordinates (for map display)
     * @return Accommodation[]
     */
    public function findWithCoordinates(): array
    {
        return $this->createQueryBuilder('a')
            ->where('a.latitude IS NOT NULL')
            ->andWhere('a.longitude IS NOT NULL')
            ->getQuery()
            ->getResult();
    }
}