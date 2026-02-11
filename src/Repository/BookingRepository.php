<?php

namespace App\Repository;

use App\Entity\Booking;
use Doctrine\Bundle\DoctrineBundle\Repository\ServiceEntityRepository;
use Doctrine\Persistence\ManagerRegistry;

/**
 * @extends ServiceEntityRepository<Booking>
 */
class BookingRepository extends ServiceEntityRepository
{
    public function __construct(ManagerRegistry $registry)
    {
        parent::__construct($registry, Booking::class);
    }

    /**
     * Find bookings with advanced filters
     * 
     * @param string|null $status Filter by status
     * @param int|null $transportId Filter by transport ID
     * @param string|null $customerEmail Filter by customer email
     * @param \DateTimeInterface|null $startDate Filter by date range start
     * @param \DateTimeInterface|null $endDate Filter by date range end
     * @param string $sortBy Sort field
     * @param string $order Sort order (ASC/DESC)
     * @return Booking[]
     */
    public function searchBookings(
        ?string $status = null,
        ?int $transportId = null,
        ?string $customerEmail = null,
        ?\DateTimeInterface $startDate = null,
        ?\DateTimeInterface $endDate = null,
        string $sortBy = 'createdAt',
        string $order = 'DESC'
    ): array {
        $qb = $this->createQueryBuilder('b')
            ->leftJoin('b.transport', 't')
            ->leftJoin('b.schedule', 's')
            ->addSelect('t')
            ->addSelect('s');

        // Filter by status
        if ($status) {
            $qb->andWhere('b.status = :status')
               ->setParameter('status', $status);
        }

        // Filter by transport
        if ($transportId) {
            $qb->andWhere('t.id = :transportId')
               ->setParameter('transportId', $transportId);
        }

        // Filter by customer email
        if ($customerEmail) {
            $qb->andWhere('LOWER(b.customerEmail) LIKE LOWER(:email)')
               ->setParameter('email', '%' . $customerEmail . '%');
        }

        // Filter by date range
        if ($startDate) {
            $qb->andWhere('b.createdAt >= :startDate')
               ->setParameter('startDate', $startDate);
        }

        if ($endDate) {
            $qb->andWhere('b.createdAt <= :endDate')
               ->setParameter('endDate', $endDate);
        }

        // Sorting
        $allowedSortFields = ['id', 'createdAt', 'status', 'totalPrice', 'numberOfPassengers'];
        if (in_array($sortBy, $allowedSortFields)) {
            $qb->orderBy('b.' . $sortBy, $order);
        } else {
            $qb->orderBy('b.createdAt', 'DESC');
        }

        return $qb->getQuery()->getResult();
    }

    /**
     * Find bookings by customer email
     */
    public function findByCustomerEmail(string $email): array
    {
        return $this->createQueryBuilder('b')
            ->leftJoin('b.transport', 't')
            ->leftJoin('b.schedule', 's')
            ->addSelect('t')
            ->addSelect('s')
            ->where('LOWER(b.customerEmail) = LOWER(:email)')
            ->setParameter('email', $email)
            ->orderBy('b.createdAt', 'DESC')
            ->getQuery()
            ->getResult();
    }

    /**
     * Find upcoming bookings (departure date in the future)
     */
    public function findUpcomingBookings(): array
    {
        return $this->createQueryBuilder('b')
            ->leftJoin('b.schedule', 's')
            ->leftJoin('b.transport', 't')
            ->addSelect('s')
            ->addSelect('t')
            ->where('s.departureDate > :now')
            ->andWhere('b.status IN (:statuses)')
            ->setParameter('now', new \DateTime())
            ->setParameter('statuses', ['pending', 'confirmed'])
            ->orderBy('s.departureDate', 'ASC')
            ->getQuery()
            ->getResult();
    }

    /**
     * Get statistics for admin dashboard
     */
    public function getStatistics(): array
    {
        $conn = $this->getEntityManager()->getConnection();

        // Total bookings
        $totalBookings = $this->count([]);

        // Bookings by status
        $bookingsByStatus = $conn->fetchAllAssociative('
            SELECT status, COUNT(*) as count
            FROM booking
            GROUP BY status
        ');

        // Total revenue
        $totalRevenue = $conn->fetchOne('
            SELECT SUM(CAST(total_price AS DECIMAL(10,2))) 
            FROM booking 
            WHERE status IN ("confirmed", "completed")
        ') ?? 0;

        // Bookings today
        $bookingsToday = $this->createQueryBuilder('b')
            ->select('COUNT(b.id)')
            ->where('DATE(b.createdAt) = :today')
            ->setParameter('today', (new \DateTime())->format('Y-m-d'))
            ->getQuery()
            ->getSingleScalarResult();

        // Most popular transports
        $popularTransports = $conn->fetchAllAssociative('
            SELECT 
                t.company_name,
                t.departure_city,
                t.arrival_city,
                COUNT(b.id) as booking_count,
                SUM(b.number_of_passengers) as total_passengers
            FROM booking b
            JOIN transport t ON b.transport_id = t.id
            WHERE b.status IN ("confirmed", "completed")
            GROUP BY t.id
            ORDER BY booking_count DESC
            LIMIT 5
        ');

        // Recent bookings
        $recentBookings = $this->createQueryBuilder('b')
            ->leftJoin('b.transport', 't')
            ->leftJoin('b.schedule', 's')
            ->addSelect('t')
            ->addSelect('s')
            ->orderBy('b.createdAt', 'DESC')
            ->setMaxResults(10)
            ->getQuery()
            ->getResult();

        return [
            'totalBookings' => $totalBookings,
            'bookingsByStatus' => $bookingsByStatus,
            'totalRevenue' => $totalRevenue,
            'bookingsToday' => $bookingsToday,
            'popularTransports' => $popularTransports,
            'recentBookings' => $recentBookings,
        ];
    }

    /**
     * Count bookings for a specific schedule
     */
    public function countBookingsForSchedule(int $scheduleId): int
    {
        return $this->createQueryBuilder('b')
            ->select('COUNT(b.id)')
            ->where('b.schedule = :scheduleId')
            ->andWhere('b.status IN (:activeStatuses)')
            ->setParameter('scheduleId', $scheduleId)
            ->setParameter('activeStatuses', ['pending', 'confirmed'])
            ->getQuery()
            ->getSingleScalarResult();
    }

    /**
     * Get total passengers booked for a schedule
     * Used to prevent overbooking in race conditions
     */
    public function getTotalPassengersForSchedule(int $scheduleId): int
    {
        $result = $this->createQueryBuilder('b')
            ->select('SUM(b.numberOfPassengers)')
            ->where('b.schedule = :scheduleId')
            ->andWhere('b.status IN (:validStatuses)')
            ->setParameter('scheduleId', $scheduleId)
            ->setParameter('validStatuses', ['pending', 'confirmed'])
            ->getQuery()
            ->getSingleScalarResult();

        return (int) ($result ?? 0);
    }

    /**
     * Find bookings by status
     */
    public function findByStatus(string $status): array
    {
        return $this->createQueryBuilder('b')
            ->where('b.status = :status')
            ->setParameter('status', $status)
            ->orderBy('b.createdAt', 'DESC')
            ->getQuery()
            ->getResult();
    }

    /**
     * Find recent bookings (last 30 days)
     */
    public function findRecentBookings(int $limit = 10): array
    {
        $thirtyDaysAgo = new \DateTime('-30 days');
        
        return $this->createQueryBuilder('b')
            ->where('b.createdAt >= :date')
            ->setParameter('date', $thirtyDaysAgo)
            ->orderBy('b.createdAt', 'DESC')
            ->setMaxResults($limit)
            ->getQuery()
            ->getResult();
    }
}