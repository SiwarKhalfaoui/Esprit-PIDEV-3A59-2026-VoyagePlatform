<?php

namespace App\Controller;

use App\Entity\Recommendation; // Import the Recommendation Entity
use App\Entity\User; // Import the User Entity
use App\Repository\DestinationRepository; // Import Destination Repository
use App\Repository\RecommendationRepository; // <--- THIS WAS THE MISSING ONE CAUSING YOUR ERROR
use Doctrine\ORM\EntityManagerInterface; // Import EntityManager
use Symfony\Bundle\FrameworkBundle\Controller\AbstractController;
use Symfony\Component\HttpFoundation\Response;
use Symfony\Component\Routing\Attribute\Route;
use Symfony\Component\HttpFoundation\Request;
use App\Repository\UserRepository;

final class RecommendationController extends AbstractController
{

#[Route('/recommendations', name: 'app_recommendation')]
public function index(RecommendationRepository $repo): Response
{
    return $this->render('recommendation/index.html.twig', [
        'recommendations' => $repo->findAll(),
    ]);
}
#[Route('/recommendations/generate/{id}', name: 'app_recommendation_generate')]
public function generate(
    User $user,
    EntityManagerInterface $em,
    DestinationRepository $destinationRepo
): Response {
    $destinations = $destinationRepo->findAll();

    foreach ($destinations as $destination) {
        $rec = new Recommendation();
        $rec->setUser($user);
        $rec->setDestination($destination);
        $rec->setScore(rand(60, 100));
        $rec->setReason('Based on your preferences');

        $em->persist($rec);
    }

    $em->flush();

    return $this->redirectToRoute('app_recommendation');
}

///////////////////////////////// create new  ///////////////////////////////////////////

#[Route('/recommendations/new', name: 'app_recommendation_new')]
public function new(
    Request $request,
    EntityManagerInterface $em,
    UserRepository $userRepo,
    DestinationRepository $destinationRepo
): Response {
    if ($request->isMethod('POST')) {
        $user = $userRepo->find($request->request->get('user'));
        $destination = $destinationRepo->find($request->request->get('destination'));

        $rec = new Recommendation();
        $rec->setUser($user);
        $rec->setDestination($destination);
        $rec->setScore($request->request->get('score'));
        $rec->setReason($request->request->get('reason'));
        
        // --- FIXED LINE BELOW ---
        $rec->setCreatedAt(new \DateTimeImmutable()); 

        $em->persist($rec);
        $em->flush();

        return $this->redirectToRoute('app_recommendation');
    }

    return $this->render('recommendation/new.html.twig', [
        'users' => $userRepo->findAll(),
        'destinations' => $destinationRepo->findAll()
    ]);
}
///////////////////////////////// UPDATE  ///////////////////////////////////////////

#[Route('/recommendations/edit/{id}', name: 'app_recommendation_edit')]
public function edit(
    Recommendation $rec,
    Request $request,
    EntityManagerInterface $em
): Response {
    if ($request->isMethod('POST')) {
        $rec->setScore($request->request->get('score'));
        $rec->setReason($request->request->get('reason'));

        $em->flush();

        return $this->redirectToRoute('app_recommendation');
    }

    return $this->render('recommendation/edit.html.twig', [
        'rec' => $rec
    ]);
}

///////////////////////////////// DELETE  ///////////////////////////////////////////

#[Route('/recommendations/delete/{id}', name: 'app_recommendation_delete')]
public function delete(
    Recommendation $rec,
    EntityManagerInterface $em
): Response {
    $em->remove($rec);
    $em->flush();

    return $this->redirectToRoute('app_recommendation');
}



}
