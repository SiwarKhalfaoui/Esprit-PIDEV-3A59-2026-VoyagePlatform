<?php

namespace App\Controller;

use App\Entity\Recommendation;
use App\Repository\DestinationRepository;
use App\Repository\RecommendationRepository;
use App\Repository\UserRepository;
use Doctrine\ORM\EntityManagerInterface;
use Symfony\Bundle\FrameworkBundle\Controller\AbstractController;
use Symfony\Component\HttpFoundation\Request;
use Symfony\Component\HttpFoundation\Response;
use Symfony\Component\Routing\Attribute\Route;

final class AdminRecommendationController extends AbstractController
{
    #[Route('/admin/recommendations', name: 'admin_recommendation_index')]
    public function index(RecommendationRepository $repo): Response
    {
        return $this->render('admin_recommendation/index.html.twig', [
            'recommendations' => $repo->findAll(),
        ]);
    }

    #[Route('/admin/recommendations/new', name: 'admin_recommendation_new')]
    public function new(
        Request $request,
        EntityManagerInterface $em,
        UserRepository $userRepo,
        DestinationRepository $destinationRepo
    ): Response {
        if ($request->isMethod('POST')) {
            $rec = new Recommendation();

            $rec->setUser($userRepo->find($request->request->get('user')));
            $rec->setDestination($destinationRepo->find($request->request->get('destination')));
            $rec->setScore($request->request->get('score'));
            $rec->setReason($request->request->get('reason'));
            $rec->setCreatedAt(new \DateTimeImmutable());

            $em->persist($rec);
            $em->flush();

            return $this->redirectToRoute('admin_recommendation_index');
        }

        return $this->render('admin_recommendation/new.html.twig', [
            'users' => $userRepo->findAll(),
            'destinations' => $destinationRepo->findAll(),
        ]);
    }

    #[Route('/admin/recommendations/edit/{id}', name: 'admin_recommendation_edit')]
    public function edit(
        Recommendation $rec,
        Request $request,
        EntityManagerInterface $em
    ): Response {
        if ($request->isMethod('POST')) {
            $rec->setScore($request->request->get('score'));
            $rec->setReason($request->request->get('reason'));

            $em->flush();

            return $this->redirectToRoute('admin_recommendation_index');
        }

        return $this->render('admin_recommendation/edit.html.twig', [
            'rec' => $rec,
        ]);
    }

    #[Route('/admin/recommendations/delete/{id}', name: 'admin_recommendation_delete')]
    public function delete(
        Recommendation $rec,
        EntityManagerInterface $em
    ): Response {
        $em->remove($rec);
        $em->flush();

        return $this->redirectToRoute('admin_recommendation_index');
    }
}
