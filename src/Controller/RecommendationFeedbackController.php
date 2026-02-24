<?php

namespace App\Controller;

use App\Entity\Recommendation;
use App\Entity\RecommendationFeedback;
use Doctrine\ORM\EntityManagerInterface;
use Symfony\Bundle\FrameworkBundle\Controller\AbstractController;
use Symfony\Component\HttpFoundation\Request;
use Symfony\Component\HttpFoundation\Response;
use Symfony\Component\Routing\Attribute\Route;

class RecommendationFeedbackController extends AbstractController
{
    #[Route('/recommendation/{id}/feedback', name: 'front_recommendation_feedback', methods: ['POST'])]
    public function add(
        Recommendation $recommendation,
        Request $request,
        EntityManagerInterface $em
    ): Response {
        $this->denyAccessUnlessGranted('IS_AUTHENTICATED_FULLY');

        $feedback = new RecommendationFeedback();
        $feedback->setRecommendation($recommendation);
        $feedback->setUser($this->getUser());
        $feedback->setRating((int)$request->request->get('rating'));
        $feedback->setComment($request->request->get('comment'));
        $feedback->setCreatedAt(new \DateTimeImmutable());

        $em->persist($feedback);
        $em->flush();

        return $this->redirectToRoute('front_destinations');
    }
}