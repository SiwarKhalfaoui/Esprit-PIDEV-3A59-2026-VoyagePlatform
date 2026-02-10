<?php

namespace App\Controller\FrontOffice;

use Symfony\Bundle\FrameworkBundle\Controller\AbstractController;
use Symfony\Component\HttpFoundation\Response;
use Symfony\Component\Routing\Attribute\Route;


class HotelController extends AbstractController
{
    #[Route('/hotel', name: 'fo_hotel')]
    public function index(): Response
    {
        return $this->render('FrontOffice/hotel.html.twig');
    }
}
