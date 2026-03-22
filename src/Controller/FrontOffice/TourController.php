<?php

namespace App\Controller\FrontOffice;

use App\Entity\Tour;
use App\Repository\TourRepository;
use Symfony\Bundle\FrameworkBundle\Controller\AbstractController;
use Symfony\Component\HttpFoundation\Request;
use Symfony\Component\HttpFoundation\Response;
use Symfony\Component\Routing\Attribute\Route;
use Knp\Component\Pager\PaginatorInterface;

class TourController extends AbstractController
{
    // ── /tour → redirect to canonical list ───────────────────────────────
    #[Route('/tour', name: 'fo_tour')]
    public function index(Request $request, PaginatorInterface $paginator, TourRepository $tourRepository): Response
    {
        $query = $tourRepository->createQueryBuilder('t')
            ->where('t.isActive = :active')
            ->setParameter('active', true)
            ->orderBy('t.createdAt', 'DESC')
            ->getQuery();

        $pagination = $paginator->paginate(
            $query,
            $request->query->getInt('page', 1),
            6
        );

        return $this->render('FrontOffice/tour.html.twig', [
            'tours'    => $pagination,
            'location' => null,
        ]);
    }

    // ── /tours?location=... ───────────────────────────────────────────────
    #[Route('/tours', name: 'fo_tour_list')]
    public function list(Request $request, PaginatorInterface $paginator, TourRepository $tourRepository): Response
    {
        $location = $request->query->get('location', '');

        $qb = $tourRepository->createQueryBuilder('t')
            ->where('t.isActive = :active')
            ->setParameter('active', true)
            ->orderBy('t.createdAt', 'DESC');

        if ($location !== '') {
            $qb->andWhere('t.location LIKE :location')
               ->setParameter('location', '%' . $location . '%');
        }

        $pagination = $paginator->paginate(
            $qb->getQuery(),
            max(1, $request->query->getInt('page', 1)),
            6
        );

        return $this->render('FrontOffice/tour.html.twig', [
            'tours'    => $pagination,
            'location' => $location,
        ]);
    }

    // ✅ Fixed: removed duplicate fo_tour_show — only fo_tour_detail exists
    // ── /tour/{id} → tour detail page ────────────────────────────────────
    #[Route('/tour/{id}', name: 'fo_tour_detail', requirements: ['id' => '\d+'])]
    public function detail(Tour $tour, TourRepository $tourRepository): Response
    {
        $relatedTours = $tourRepository->findBy(
            ['category' => $tour->getCategory()],
            null,
            3
        );

        return $this->render('FrontOffice/tour_detail.html.twig', [
            'tour'         => $tour,
            'guide'        => $tour->getGuide(),
            'relatedTours' => $relatedTours,
        ]);
    }
}