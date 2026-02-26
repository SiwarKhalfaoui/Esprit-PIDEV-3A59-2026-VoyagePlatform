<?php

namespace App\Service;

use App\Repository\TransportRepository;
use Doctrine\ORM\EntityManagerInterface;

class TransportStatisticsService
{
    public function __construct(
        private TransportRepository $transportRepository,
        private EntityManagerInterface $entityManager
    ) {}

    public function getStatistics(): array
    {
        $conn = $this->entityManager->getConnection();
        $countByType = $conn->fetchAllAssociative('SELECT type, COUNT(*) as count FROM transport GROUP BY type ORDER BY count DESC');
        $avgPriceByType = $conn->fetchAllAssociative('SELECT type, AVG(CAST(price AS DECIMAL(10,2))) as avg_price FROM transport GROUP BY type ORDER BY avg_price DESC');
        $totalSchedules = $conn->fetchOne('SELECT COUNT(*) FROM transport_schedule');
        $schedulesByStatus = $conn->fetchAllAssociative('SELECT status, COUNT(*) as count FROM transport_schedule GROUP BY status');
        $popularRoutes = $conn->fetchAllAssociative('SELECT CONCAT(departure_city, " → ", arrival_city) as route, COUNT(*) as count FROM transport GROUP BY departure_city, arrival_city ORDER BY count DESC LIMIT 5');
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
