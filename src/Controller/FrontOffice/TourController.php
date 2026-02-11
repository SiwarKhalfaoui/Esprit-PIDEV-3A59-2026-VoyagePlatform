<?php

namespace App\Controller\FrontOffice;

use Symfony\Bundle\FrameworkBundle\Controller\AbstractController;
use Symfony\Component\HttpFoundation\Response;
use Symfony\Component\Routing\Attribute\Route;


class TourController extends AbstractController
{
    #[Route('/tour', name: 'fo_tour')]
    public function index(): Response
    {
        return $this->render('FrontOffice/tour.html.twig');
    }
}
