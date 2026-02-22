<?php

namespace App\Controller\FrontOffice;

use App\Entity\Tour;
use App\Repository\TourRepository;
use Doctrine\ORM\EntityManagerInterface;
use Symfony\Bundle\FrameworkBundle\Controller\AbstractController;
use Symfony\Component\HttpFoundation\Response;
use Symfony\Component\Routing\Attribute\Route;
use Knp\Component\Pager\PaginatorInterface;
use Symfony\Component\HttpFoundation\Request;
use Symfony\Bridge\Doctrine\Attribute\MapEntity;

class TourController extends AbstractController
{
    // ======================= INDEX PAGE =======================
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
            'tours' => $pagination,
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

        return $this->render('FrontOffice/tour_detail.html.twig', [
            'tour' => $tour,
            'guide' => $guide,
            'relatedTours' => $relatedTours,
        ]);
    }
}
