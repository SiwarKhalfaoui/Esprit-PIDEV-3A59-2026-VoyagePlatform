<?php

namespace App\Controller;

use Symfony\Bundle\FrameworkBundle\Controller\AbstractController;
use Symfony\Component\HttpFoundation\Response;
use Symfony\Component\Routing\Annotation\Route;

class Report2Controller extends AbstractController
{
    #[Route('/report2', name: 'app_report2')]
    public function index(): Response
    {
        return $this->render('report2/index.html.twig', [
            'controller_name' => 'Report2Controller',
        ]);
    }
}
