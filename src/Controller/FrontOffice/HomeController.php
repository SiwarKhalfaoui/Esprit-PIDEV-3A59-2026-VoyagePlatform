<?php

namespace App\Controller\FrontOffice;

use App\Entity\BookingTour;
use App\Entity\Tour;
use App\Entity\TourView;
use App\Repository\TourRepository;
<<<<<<< Updated upstream
=======
use App\Repository\DestinationRepository;
use App\Repository\AccommodationRepository;
use Doctrine\ORM\EntityManagerInterface;
>>>>>>> Stashed changes
use Symfony\Bundle\FrameworkBundle\Controller\AbstractController;
use Symfony\Component\HttpFoundation\Request;
use Symfony\Component\HttpFoundation\Response;
use Symfony\Component\Routing\Annotation\Route;
use Knp\Component\Pager\PaginatorInterface;

class HomeController extends AbstractController
{
    #[Route('/', name: 'fo_home')]
<<<<<<< Updated upstream
public function index(Request $request, TourRepository $tourRepository, PaginatorInterface $paginator)
{
    $query = $tourRepository->createQueryBuilder('t')
                ->orderBy('t.id', 'DESC')
                ->getQuery();
=======
    public function index(
        Request $request,
        TourRepository $tourRepository,
        DestinationRepository $destinationRepository,
        AccommodationRepository $accommodationRepository,
        PaginatorInterface $paginator,
        EntityManagerInterface $em
    ): Response {
        // ── Tours pagination (unchanged) ──────────────────────────────────
        $query = $tourRepository->createQueryBuilder('t')
            ->orderBy('t.id', 'DESC')
            ->getQuery();
>>>>>>> Stashed changes

    $tours = $paginator->paginate(
        $query,                       // query
        $request->query->getInt('page', 1), // current page
        5                             // limit per page
    );

<<<<<<< Updated upstream
    return $this->render('FrontOffice/index.html.twig', [
        'tours' => $tours,
    ]);
}

}
=======
        // ── Featured Destinations ─────────────────────────────────────────
        $destinations  = $destinationRepository->findBy([], ['id' => 'DESC'], 8);
        $accommodations = $accommodationRepository->findBy([], ['id' => 'DESC'], 8);

        // ── AI: Most viewed tours ─────────────────────────────────────────
        $popularTours = [];
        try {
            $popularTours = $em->createQuery(
                'SELECT t, COUNT(v.id) as HIDDEN viewCount
                 FROM App\Entity\Tour t
                 LEFT JOIN App\Entity\TourView v WITH v.tour = t
                 WHERE t.isActive = :active
                 GROUP BY t.id
                 ORDER BY viewCount DESC'
            )
            ->setParameter('active', true)
            ->setMaxResults(3)
            ->getResult();
        } catch (\Throwable $e) {
            $popularTours = [];
        }

        // ── AI: Most booked tours ─────────────────────────────────────────
        $mostBooked = [];
        try {
            $mostBooked = $em->createQuery(
                'SELECT t, COUNT(b.id) as HIDDEN bookCount
                 FROM App\Entity\Tour t
                 LEFT JOIN App\Entity\BookingTour b WITH b.tour = t
                 WHERE t.isActive = :active
                 GROUP BY t.id
                 ORDER BY bookCount DESC'
            )
            ->setParameter('active', true)
            ->setMaxResults(3)
            ->getResult();
        } catch (\Throwable $e) {
            $mostBooked = [];
        }

        // ── AI: trending insight text ─────────────────────────────────────
        $aiInsight = null;
        try {
            $top = $em->createQuery(
                'SELECT t.title, COUNT(v.id) as viewCount
                 FROM App\Entity\Tour t
                 LEFT JOIN App\Entity\TourView v WITH v.tour = t
                 WHERE t.isActive = :active
                 GROUP BY t.id
                 ORDER BY viewCount DESC'
            )
            ->setParameter('active', true)
            ->setMaxResults(1)
            ->getOneOrNullResult();

            if ($top && $top['viewCount'] > 0) {
                $aiInsight = sprintf(
                    '🔥 "%s" is trending right now with %d views — book before slots fill up!',
                    $top['title'],
                    $top['viewCount']
                );
            }
        } catch (\Throwable $e) {
            $aiInsight = null;
        }

        return $this->render('FrontOffice/index.html.twig', [
            'tours'          => $tours,
            'destinations'   => $destinations,
            'accommodations' => $accommodations,
            'popularTours'   => $popularTours,
            'mostBooked'     => $mostBooked,
            'aiInsight'      => $aiInsight,
        ]);
    }
}
>>>>>>> Stashed changes
