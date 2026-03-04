<?php

namespace App\Controller\FrontOffice;

use App\Entity\Tour;
use App\Repository\TourRepository;
use Doctrine\ORM\EntityManagerInterface;
use Symfony\Bundle\FrameworkBundle\Controller\AbstractController;
use Symfony\Component\HttpFoundation\Request;
use Symfony\Component\HttpFoundation\Response;
use Symfony\Component\Routing\Attribute\Route;
use Knp\Component\Pager\PaginatorInterface;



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

    #[Route('/tour/{id}', name: 'fo_tour_show')]
    public function show(Tour $tour): Response
    {
        return $this->render('FrontOffice/tour_detail.html.twig', [
            'tour' => $tour,
        ]);
    }
#[Route('/tours', name: 'fo_tour_list')]
public function list(Request $request, PaginatorInterface $paginator, TourRepository $tourRepository): Response
{
    $location = $request->query->get('location');

    $qb = $tourRepository->createQueryBuilder('t')
        ->orderBy('t.createdAt', 'DESC');

    if ($location) {
        $qb->where('t.location LIKE :location')
           ->setParameter('location', '%' . $location . '%');
    }

    $query = $qb->getQuery();

    // Get requested page number from query, default to 1
    $requestedPage = max(1, $request->query->getInt('page', 1));

    // Paginate results
    $pagination = $paginator->paginate(
        $query,
        $requestedPage,
        6 // items per page
    );

    // If the requested page exceeds the total pages, redirect to the last page
    if ($pagination->getCurrentPageNumber() > $pagination->getTotalItemCount() / 6 && $pagination->getTotalItemCount() > 0) {
        $lastPage = ceil($pagination->getTotalItemCount() / 6);
        return $this->redirectToRoute('fo_tour_list', [
            'page' => $lastPage,
            'location' => $location,
        ]);
    }

    return $this->render('FrontOffice/tour.html.twig', [
        'tours' => $pagination,
        'location' => $location,
    ]);
}

#[Route('/tour/{id}', name: 'fo_tour_detail', requirements: ['id' => '\d+'])]
    public function detail(Tour $tour, TourRepository $tourRepository): Response
    {
        // Get the related guide
        $guide = $tour->getGuide();

        // Optionally, get related tours (same category)
        $relatedTours = $tourRepository->findBy(['category' => $tour->getCategory()], null, 3);

        return $this->render('FrontOffice/tour_detail.html.twig', [
            'tour' => $tour,
            'guide' => $guide,
            'relatedTours' => $relatedTours,
        ]);
    }

}

   
