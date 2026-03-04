<?php

namespace App\Controller\BackOffice;

use App\Entity\BookingTour;
use App\Entity\Guide;
use App\Entity\MessageTour;
use App\Entity\Tour;
use Doctrine\ORM\EntityManagerInterface;
use Symfony\Bundle\FrameworkBundle\Controller\AbstractController;
use Symfony\Component\HttpFoundation\Response;
use Symfony\Component\Routing\Attribute\Route;
use Symfony\Component\Security\Http\Authentication\AuthenticationUtils;

class LoginGuideController extends AbstractController
{
    #[Route('/guide/login', name: 'guide_login')]
    public function login(AuthenticationUtils $authenticationUtils): Response
    {
        return $this->render('BackOffice/guide/login.html.twig', [
            'error'         => $authenticationUtils->getLastAuthenticationError(),
            'last_username' => $authenticationUtils->getLastUsername(),
        ]);
    }

    #[Route('/guide/logout', name: 'guide_logout')]
    public function logout(): void {}

    #[Route('/guide/dashboard', name: 'guide_dashboard', methods: ['GET'])]
    public function dashboard(EntityManagerInterface $em): Response
    {
        /** @var Guide $guide */
        $guide = $this->getUser();

        // ── Stats cards ──
        $totalTours        = $em->getRepository(Tour::class)->count(['guide' => $guide]);
        $totalBookings     = $em->getRepository(BookingTour::class)->count(['guide' => $guide]);
        $pendingBookings   = $em->getRepository(BookingTour::class)->count(['guide' => $guide, 'status' => 'pending']);
        $confirmedBookings = $em->getRepository(BookingTour::class)->count(['guide' => $guide, 'status' => 'confirmed']);

        // ── Upcoming confirmed ──
        $upcomingBookings = $em->getRepository(BookingTour::class)
            ->createQueryBuilder('b')
            ->leftJoin('b.availability', 'a')
            ->where('b.guide = :guide')
            ->andWhere('b.status = :status')
            ->setParameter('guide', $guide)
            ->setParameter('status', 'confirmed')
            ->orderBy('a.date', 'ASC')
            ->setMaxResults(5)
            ->getQuery()
            ->getResult();

        // ── Recent bookings ──
        $recentBookings = $em->getRepository(BookingTour::class)
            ->createQueryBuilder('b')
            ->where('b.guide = :guide')
            ->setParameter('guide', $guide)
            ->orderBy('b.createdAt', 'DESC')
            ->setMaxResults(5)
            ->getQuery()
            ->getResult();

        // ── Unread messages — single DQL query instead of nested loop ──
        try {
            $unreadCount = (int) $em->createQuery(
                'SELECT COUNT(m.id)
                 FROM App\Entity\MessageTour m
                 JOIN m.bookingTour b
                 WHERE b.guide = :guide
                   AND m.senderType = :type
                   AND m.isRead = false'
            )
            ->setParameter('guide', $guide)
            ->setParameter('type', 'traveler')
            ->getSingleScalarResult();
        } catch (\Throwable) {
            $unreadCount = 0;
        }

        // ── Chart.js — bookings per month (last 6 months) ──
        $chartLabels = [];
        $chartData   = [];
        for ($i = 5; $i >= 0; $i--) {
            $month         = new \DateTimeImmutable("first day of -$i month");
            $chartLabels[] = $month->format('M Y');
            try {
                $count = $em->getRepository(BookingTour::class)
                    ->createQueryBuilder('b')
                    ->select('COUNT(b.id)')
                    ->where('b.guide = :guide')
                    ->andWhere('b.createdAt >= :start')
                    ->andWhere('b.createdAt < :end')
                    ->setParameter('guide', $guide)
                    ->setParameter('start', $month)
                    ->setParameter('end', $month->modify('+1 month'))
                    ->getQuery()
                    ->getSingleScalarResult();
                $chartData[] = (int) $count;
            } catch (\Throwable) {
                $chartData[] = 0;
            }
        }

        // ── AI Smart Suggestions ──
        $aiSuggestions = [];

        try {
            $r = $em->createQuery(
                'SELECT t.title, COUNT(v.id) AS viewCount
                 FROM App\Entity\TourView v JOIN v.tour t
                 WHERE t.guide = :guide
                 GROUP BY t.id ORDER BY viewCount DESC'
            )->setParameter('guide', $guide)->setMaxResults(1)->getOneOrNullResult();

            if ($r) {
                $title     = $r['title'];
                $viewCount = $r['viewCount'];
                $aiSuggestions[] = [
                    'icon'  => 'bx-show',
                    'color' => '#6366f1',
                    'text'  => 'Most viewed tour: ' . $title . ' (' . $viewCount . ' views). Add more availability slots!',
                ];
            }
        } catch (\Throwable) {}

        try {
            $r = $em->createQuery(
                'SELECT DAYOFWEEK(b.createdAt) AS dow, COUNT(b.id) AS cnt
                 FROM App\Entity\BookingTour b
                 WHERE b.guide = :guide
                 GROUP BY dow ORDER BY cnt DESC'
            )->setParameter('guide', $guide)->setMaxResults(1)->getOneOrNullResult();

            if ($r) {
                $days = [
                    1 => 'Sunday',
                    2 => 'Monday',
                    3 => 'Tuesday',
                    4 => 'Wednesday',
                    5 => 'Thursday',
                    6 => 'Friday',
                    7 => 'Saturday',
                ];
                $day = $days[$r['dow']] ?? 'Unknown';
                $aiSuggestions[] = [
                    'icon'  => 'bx-calendar',
                    'color' => '#f59e0b',
                    'text'  => 'Most bookings happen on ' . $day . ' — keep your calendar full on that day.',
                ];
            }
        } catch (\Throwable) {}

        if ($pendingBookings > 0) {
            $aiSuggestions[] = [
                'icon'  => 'bx-error',
                'color' => '#ef4444',
                'text'  => 'You have ' . $pendingBookings . ' pending booking(s) waiting for confirmation.',
            ];
        }

        return $this->render('BackOffice/guide/dashboard.html.twig', [
            'guide'             => $guide,
            'totalTours'        => $totalTours,
            'totalBookings'     => $totalBookings,
            'pendingBookings'   => $pendingBookings,
            'confirmedBookings' => $confirmedBookings,
            'upcomingBookings'  => $upcomingBookings,
            'upcomingCount'     => count($upcomingBookings),
            'recentBookings'    => $recentBookings,
            'unreadCount'       => $unreadCount,
            'chartLabels'       => $chartLabels,
            'chartData'         => $chartData,
            'aiSuggestions'     => $aiSuggestions,
            'monthRevenue'      => 0,
        ]);
    }
}