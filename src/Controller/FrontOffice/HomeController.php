<?php

namespace App\Controller\FrontOffice;

use App\Repository\TourRepository;
use App\Repository\DestinationRepository;
use App\Repository\AccommodationRepository;
use Symfony\Bundle\FrameworkBundle\Controller\AbstractController;
use Symfony\Component\HttpFoundation\Request;
use Symfony\Component\HttpFoundation\Response;
use Symfony\Component\Routing\Annotation\Route;
use Knp\Component\Pager\PaginatorInterface;

class HomeController extends AbstractController
{
    #[Route('/', name: 'fo_home')]
    public function index(
        Request $request,
        TourRepository $tourRepository,
        DestinationRepository $destinationRepository,
        AccommodationRepository $accommodationRepository,
        PaginatorInterface $paginator
    ): Response
    {
        // ✅ Tours pagination (UNCHANGED)
        $query = $tourRepository->createQueryBuilder('t')
            ->orderBy('t.id', 'DESC')
            ->getQuery();

        $tours = $paginator->paginate(
            $query,
            $request->query->getInt('page', 1),
            5
        );

        // ✅ Featured Destinations from DB (latest 8)
        $destinations = $destinationRepository->findBy([], ['id' => 'DESC'], 8);

        // ✅ Popular Accommodations from DB (latest 8)
        $accommodations = $accommodationRepository->findBy([], ['id' => 'DESC'], 8);

        return $this->render('FrontOffice/index.html.twig', [
            'tours' => $tours,
            'destinations' => $destinations,
            'accommodations' => $accommodations,
        ]);
    }
}