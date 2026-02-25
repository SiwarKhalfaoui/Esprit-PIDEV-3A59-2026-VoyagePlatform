<?php

namespace App\Controller;

use App\Entity\RecommendationFeedback;
use App\Repository\RecommendationFeedbackRepository;
use App\Repository\RecommendationRepository;
use Doctrine\ORM\EntityManagerInterface;
use Symfony\Bundle\FrameworkBundle\Controller\AbstractController;
use Symfony\Component\HttpFoundation\Request;
use Symfony\Component\HttpFoundation\Response;
use Symfony\Component\Routing\Attribute\Route;

final class AdminRecommendationFeedbackController extends AbstractController
{
    #[Route('/admin/feedbacks', name: 'admin_feedback_index')]
    public function index(RecommendationFeedbackRepository $repo): Response
    {
        return $this->render('admin_recommendation_feedback/index.html.twig', [
            'feedbacks' => $repo->findAll(),
        ]);
    }

    #[Route('/admin/feedbacks/new', name: 'admin_feedback_new')]
    public function new(
        Request $request,
        EntityManagerInterface $em,
        RecommendationRepository $recommendationRepo
    ): Response {
        if ($request->isMethod('POST')) {
            $feedback = new RecommendationFeedback();

            $feedback->setRecommendation(
                $recommendationRepo->find($request->request->get('recommendation'))
            );

            $feedback->setLiked($request->request->get('liked') === '1');
            $feedback->setComment($request->request->get('comment'));
            $feedback->setCreatedAt(new \DateTimeImmutable());

            $em->persist($feedback);
            $em->flush();

            return $this->redirectToRoute('admin_feedback_index');
        }

        return $this->render('admin_recommendation_feedback/new.html.twig', [
            'recommendations' => $recommendationRepo->findAll(),
        ]);
    }

    #[Route('/admin/feedbacks/edit/{id}', name: 'admin_feedback_edit')]
    public function edit(
        RecommendationFeedback $feedback,
        Request $request,
        EntityManagerInterface $em
    ): Response {
        if ($request->isMethod('POST')) {
            $feedback->setLiked($request->request->get('liked') === '1');
            $feedback->setComment($request->request->get('comment'));

            $em->flush();

            return $this->redirectToRoute('admin_feedback_index');
        }

        return $this->render('admin_recommendation_feedback/edit.html.twig', [
            'feedback' => $feedback,
        ]);
    }

    #[Route('/admin/feedbacks/delete/{id}', name: 'admin_feedback_delete')]
    public function delete(
        RecommendationFeedback $feedback,
        EntityManagerInterface $em
    ): Response {
        $em->remove($feedback);
        $em->flush();

        return $this->redirectToRoute('admin_feedback_index');
    }
}