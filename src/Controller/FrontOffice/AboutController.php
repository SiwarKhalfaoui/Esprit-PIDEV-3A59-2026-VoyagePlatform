<?php

namespace App\Controller\FrontOffice;

use Symfony\Bundle\FrameworkBundle\Controller\AbstractController;
use Symfony\Component\HttpFoundation\Response;
use Symfony\Component\Routing\Attribute\Route;


class AboutController extends AbstractController
{
    #[Route('/about', name: 'fo_about')]
    public function index(): Response
    {
        return $this->render('FrontOffice/about.html.twig');
    }
}
