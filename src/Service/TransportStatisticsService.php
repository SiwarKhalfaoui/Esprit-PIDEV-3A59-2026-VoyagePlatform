<?php

namespace App\Service;

use App\Repository\TransportRepository;
use Doctrine\ORM\EntityManagerInterface;

/**
 * Service for computing transport statistics
 */
class TransportStatisticsService
{
    public function __construct(
        private TransportRepository $transportRepository,
        private EntityManagerInterface $entityManager
    ) {}

    /**
     * Get comprehensive statistics
     */
    public function getStatistics(): array
    {
        $conn = $this->entityManager->getConnection();

        // Count by type
        $countByType = $conn->fetchAllAssociative('
            SELECT type, COUNT(*) as count 
            FROM transport 
            GROUP BY type
            ORDER BY count DESC
        ');

        // Average price by type
        $avgPriceByType = $conn->fetchAllAssociative('
            SELECT type, AVG(CAST(price AS DECIMAL(10,2))) as avg_price 
            FROM transport 
            GROUP BY type
            ORDER BY avg_price DESC
        ');

        // Total schedules
        $totalSchedules = $conn->fetchOne('SELECT COUNT(*) FROM transport_schedule');

        // Schedules by status
        $schedulesByStatus = $conn->fetchAllAssociative('
            SELECT status, COUNT(*) as count
            FROM transport_schedule
            GROUP BY status
        ');

        // Most popular routes
        $popularRoutes = $conn->fetchAllAssociative('
            SELECT 
                CONCAT(departure_city, " → ", arrival_city) as route,
                COUNT(*) as count
            FROM transport
            GROUP BY departure_city, arrival_city
            ORDER BY count DESC
            LIMIT 5
        ');

        return [
            'totalTransports' => $this->transportRepository->count([]),
            'totalSchedules' => $totalSchedules,
            'countByType' => $countByType,
            'avgPriceByType' => $avgPriceByType,
            'schedulesByStatus' => $schedulesByStatus,
            'popularRoutes' => $popularRoutes
        ];
    }
}
