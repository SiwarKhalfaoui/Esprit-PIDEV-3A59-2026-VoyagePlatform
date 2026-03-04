<?php

namespace App\Controller\FrontOffice;

use App\Entity\Tour;
use App\Entity\Destination;
use App\Entity\Accommodation;
use Doctrine\ORM\EntityManagerInterface;
use Knp\Component\Pager\PaginatorInterface;
use Symfony\Bundle\FrameworkBundle\Controller\AbstractController;
use Symfony\Component\HttpFoundation\Request;
use Symfony\Component\HttpFoundation\Response;
use Symfony\Component\Routing\Attribute\Route;

class HomeController extends AbstractController
{
    #[Route('/', name: 'fo_home', methods: ['GET'])]
    #[Route('/home', name: 'fo_home_alias', methods: ['GET'])]
    public function index(Request $request, EntityManagerInterface $em, PaginatorInterface $paginator): Response
    {
        // ── AI Trending Tours ──────────────────────────────────────────────
        $trendingTours = $em->createQuery(
            'SELECT t, COUNT(v.id) AS HIDDEN viewCount
             FROM App\Entity\Tour t
             LEFT JOIN t.tourViews v
             WHERE t.isActive = true
             GROUP BY t.id
             ORDER BY viewCount DESC'
        )->setMaxResults(3)->getResult();

        // ── AI Most Booked ─────────────────────────────────────────────────
        $mostBooked = $em->createQuery(
            'SELECT t, COUNT(b.id) AS HIDDEN bookCount
             FROM App\Entity\Tour t
             LEFT JOIN t.bookings b
             WHERE t.isActive = true
             GROUP BY t.id
             ORDER BY bookCount DESC'
        )->setMaxResults(3)->getResult();

        // ── AI Insight Banner ──────────────────────────────────────────────
        $aiInsight = null;
        try {
            $result = $em->createQuery(
                'SELECT t.title, COUNT(v.id) AS viewCount
                 FROM App\Entity\TourView v
                 JOIN v.tour t
                 WHERE t.isActive = true
                 GROUP BY t.id
                 ORDER BY viewCount DESC'
            )->setMaxResults(1)->getOneOrNullResult();

            if ($result && $result['viewCount'] > 0) {
                $aiInsight = sprintf('"%s" is trending with %d views this week.', $result['title'], $result['viewCount']);
            }
        } catch (\Throwable) {}

        // ── Paginated tours ────────────────────────────────────────────────
        $qb = $em->getRepository(Tour::class)->createQueryBuilder('t')
            ->where('t.isActive = true')
            ->orderBy('t.createdAt', 'DESC');

        $tours = $paginator->paginate(
            $qb,
            $request->query->getInt('page', 1),
            9
        );

        // Featured destinations (for homepage slider)
        $destinations = $em->getRepository(Destination::class)->createQueryBuilder('d')
            ->orderBy('d.createdat', 'DESC')
            ->setMaxResults(4)
            ->getQuery()
            ->getResult();

        // Popular accommodations (small list)
        $accommodations = $em->getRepository(Accommodation::class)->createQueryBuilder('a')
            ->orderBy('a.updatedAt', 'DESC')
            ->setMaxResults(4)
            ->getQuery()
            ->getResult();

        return $this->render('FrontOffice/index.html.twig', [
            'trendingTours' => $trendingTours,
            'mostBooked'    => $mostBooked,
            'aiInsight'     => $aiInsight,
            'tours'         => $tours,
            'destinations'  => $destinations,
            'accommodations'=> $accommodations,
        ]);
    }
}