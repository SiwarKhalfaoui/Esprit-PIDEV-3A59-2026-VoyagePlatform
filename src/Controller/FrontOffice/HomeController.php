<?php

namespace App\Controller\FrontOffice;

use App\Repository\TourRepository;
use Symfony\Bundle\FrameworkBundle\Controller\AbstractController;
use Symfony\Component\HttpFoundation\Request;
use Symfony\Component\HttpFoundation\Response;
use Symfony\Component\Routing\Annotation\Route;
use Knp\Component\Pager\PaginatorInterface;

class HomeController extends AbstractController
{
    #[Route('/', name: 'fo_home')]
public function index(Request $request, TourRepository $tourRepository, PaginatorInterface $paginator)
{
    $query = $tourRepository->createQueryBuilder('t')
                ->orderBy('t.id', 'DESC')
                ->getQuery();

    $tours = $paginator->paginate(
        $query,                       // query
        $request->query->getInt('page', 1), // current page
        5                             // limit per page
    );

    return $this->render('FrontOffice/index.html.twig', [
        'tours' => $tours,
    ]);
}

}
