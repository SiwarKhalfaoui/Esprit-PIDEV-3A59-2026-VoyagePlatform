<?php

namespace App\Controller\FrontOffice;

use App\Entity\Tour;
use App\Entity\TourView;
use App\Repository\TourRepository;
use App\Repository\GuideAvailabilityRepository;
use Doctrine\ORM\EntityManagerInterface;
use Symfony\Bundle\FrameworkBundle\Controller\AbstractController;
use Symfony\Component\HttpFoundation\Response;
use Symfony\Component\Routing\Attribute\Route;
use Knp\Component\Pager\PaginatorInterface;
<<<<<<< Updated upstream
use Symfony\Component\HttpFoundation\Request;
use Symfony\Bridge\Doctrine\Attribute\MapEntity;
=======
>>>>>>> Stashed changes

class TourController extends AbstractController
{
    // ======================= INDEX PAGE =======================
    #[Route('/tour', name: 'fo_tour')]
<<<<<<< Updated upstream
    public function index(Request $request, PaginatorInterface $paginator, TourRepository $tourRepository): Response
    {
=======
    public function index(
        Request $request,
        PaginatorInterface $paginator,
        TourRepository $tourRepository
    ): Response {
>>>>>>> Stashed changes
        $query = $tourRepository->createQueryBuilder('t')
            ->where('t.isActive = :active')
            ->setParameter('active', true)
            ->orderBy('t.createdAt', 'DESC')
            ->getQuery();

        $pagination = $paginator->paginate(
            $query,
            $request->query->getInt('page', 1),
<<<<<<< Updated upstream
            6
=======
            2 // ← set to 2 to test pagination with your 2 tours, change to 6 after
>>>>>>> Stashed changes
        );

        return $this->render('FrontOffice/tour.html.twig', [
            'tours' => $pagination,
<<<<<<< Updated upstream
        ]);
    }

    // ======================= SEARCH PAGE =======================
    #[Route('/tours', name: 'fo_tour_list')]
    #[Route('/tour/list', name: 'fo_tour_list')]
  #[Route('/tour/list', name: 'fo_tour_list')]
#[Route('/tour/list', name: 'fo_tour_list')]
public function tourList(Request $request, TourRepository $tourRepository, PaginatorInterface $paginator): Response
{
    $q = $request->query->get('q');           // search query
    $page = $request->query->getInt('page', 1);

    // Build query: active tours
    $queryBuilder = $tourRepository->createQueryBuilder('t')
        ->where('t.isActive = :active')
        ->setParameter('active', true)
        ->orderBy('t.createdAt', 'DESC');

    if ($q) {
        // Search by title only
        $queryBuilder
            ->andWhere('t.title LIKE :q')
            ->setParameter('q', '%' . $q . '%');
    }

    $tours = $paginator->paginate(
        $queryBuilder,
        $page,
        9 // items per page
    );

    return $this->render('FrontOffice/tour.html.twig', [
        'tours' => $tours,
        'q' => $q,
    ]);
}


    // ======================= DETAIL PAGE (BY TITLE) =======================
  #[Route('/tour/{id}', name: 'fo_tour_detail', requirements: ['id' => '\d+'])]
public function detail(Tour $tour, TourRepository $tourRepository): Response {
        $guide = $tour->getGuide();

        // Related tours (same category)
        $relatedTours = $tourRepository->findBy(
            ['category' => $tour->getCategory()],
            null,
            3
        );
=======
            'q'     => null,
        ]);
    }

    // ======================= SEARCH / LIST PAGE =======================
    #[Route('/tours', name: 'fo_tour_list', methods: ['GET'])]
    #[Route('/tour/list', name: 'fo_tour_list_alias', methods: ['GET'])]
    public function tourList(
        Request $request,
        TourRepository $tourRepository,
        PaginatorInterface $paginator
    ): Response {
        $rawQ = $request->query->get('q');
        $q = is_string($rawQ) ? trim($rawQ) : null;

        if ($q !== null) {
            $q = mb_substr($q, 0, 60);
            $q = preg_replace('/[^\pL\pN\s\-_]/u', '', $q) ?? '';
            $q = $q !== '' ? $q : null;
        }

        $queryBuilder = $tourRepository->createQueryBuilder('t')
            ->where('t.isActive = :active')
            ->setParameter('active', true)
            ->orderBy('t.createdAt', 'DESC');

        if ($q) {
            $queryBuilder
                ->andWhere('t.title LIKE :q')
                ->setParameter('q', '%' . $q . '%');
        }

        $tours = $paginator->paginate(
            $queryBuilder,
            $request->query->getInt('page', 1),
            2 // ← set to 2 to test pagination, change to 9 after
        );

        return $this->render('FrontOffice/tour.html.twig', [
            'tours' => $tours,
            'q'     => $q,
        ]);
    }

    // ======================= DETAIL PAGE =======================
    #[Route('/tour/{id}', name: 'fo_tour_detail', requirements: ['id' => '\d+'])]
    public function detail(
        Tour $tour,
        TourRepository $tourRepository,
        GuideAvailabilityRepository $availabilityRepo,
        EntityManagerInterface $em
    ): Response {
        // ── Track TourView ─────────────────────────────────────────────────
        $view = new TourView();
        $view->setTour($tour);
        $em->persist($view);
        $tour->incrementViews();
        $em->flush();

        // ── Related tours (same category, exclude current) ─────────────────
        $relatedTours = $tourRepository->createQueryBuilder('t')
            ->where('t.category = :cat')
            ->andWhere('t.id != :id')
            ->andWhere('t.isActive = :active')
            ->setParameter('cat', $tour->getCategory())
            ->setParameter('id', $tour->getId())
            ->setParameter('active', true)
            ->setMaxResults(3)
            ->getQuery()
            ->getResult();

        // ── Available slots — filter out full ones ─────────────────────────
        $today = new \DateTimeImmutable('today');
        $rawAvailabilities = $availabilityRepo->createQueryBuilder('a')
            ->where('a.guide = :guide')
            ->andWhere('a.isAvailable = true')
            ->andWhere('a.date >= :today')
            ->setParameter('guide', $tour->getGuide())
            ->setParameter('today', $today)
            ->orderBy('a.date', 'ASC')
            ->setMaxResults(10)
            ->getQuery()
            ->getResult();

        $availabilities = array_values(array_filter(
            $rawAvailabilities,
            fn($slot) => !$slot->isFull()
        ));
>>>>>>> Stashed changes

        return $this->render('FrontOffice/tour_detail.html.twig', [
            'tour'           => $tour,
            'guide'          => $tour->getGuide(),
            'relatedTours'   => $relatedTours,
            'availabilities' => $availabilities,
        ]);
    }
<<<<<<< Updated upstream
}
=======
}
>>>>>>> Stashed changes
