<?php

namespace App\Controller\FrontOffice;

use Symfony\Bundle\FrameworkBundle\Controller\AbstractController;
use Symfony\Component\HttpFoundation\Response;
use Symfony\Component\Routing\Attribute\Route;


class HotelSingleController extends AbstractController
{
    #[Route('/hotelsingle', name: 'fo_hotel_single')]
    public function index(): Response
    {
        return $this->render('FrontOffice/hotel-single.html.twig');
    }
}
