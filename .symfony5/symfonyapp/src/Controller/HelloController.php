<?php

namespace App\Controller;

use Symfony\Bundle\FrameworkBundle\Controller\AbstractController;
use Symfony\Component\HttpFoundation\Response;
use Symfony\Component\Routing\Annotation\Route;

class HelloController extends AbstractController
{
    private array $messages = [
        "Mariem", "Aya", "chayma"
        ];
        
   /* #[Route('/hello/{mariem}', name: 'app_hello')]
    public function index1($mariem): Response
    {
        return $this->render('hello/index.html.twig', [
            'mariem' => $mariem,

        ]);
    }*/
    #[Route('/', name: 'app_index')]
public function index():Response
{
//return new Response("Hello group MDW31");
return new Response("Hello ".implode(', ', $this->messages));
}
#[Route('/messages/{id}', name: 'app_show_one')]
public function showOne($id): Response
{
return new Response($this->messages[$id]);


}}
