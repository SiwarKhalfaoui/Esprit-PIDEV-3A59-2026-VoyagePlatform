<?php

namespace App\Controller;

use App\Entity\Recommendation;
use App\Entity\RecommendationFeedback;
use Doctrine\ORM\EntityManagerInterface;
use Symfony\Bundle\FrameworkBundle\Controller\AbstractController;
use Symfony\Component\HttpFoundation\Request;
use Symfony\Component\HttpFoundation\Response;
use Symfony\Component\Routing\Annotation\Route;
use App\Repository\RecommendationFeedbackRepository;

class RecommendationFeedbackController extends AbstractController
{
    #[Route('/recommendation/{id}/feedback', name: 'front_recommendation_feedback', methods: ['POST'])]
    public function submit(
        Recommendation $recommendation,
        Request $request,
        EntityManagerInterface $em,
        RecommendationFeedbackRepository $feedbackRepo
    ): Response {
        $this->denyAccessUnlessGranted('IS_AUTHENTICATED_FULLY');

        $user = $this->getUser();

        $existing = $feedbackRepo->findOneBy([
            'recommendation' => $recommendation,
            'user' => $user,
        ]);

        if ($existing) {
            $existing->setLiked((bool) $request->request->get('liked'));
            $existing->setComment($request->request->get('comment'));
            $existing->setCreatedAt(new \DateTimeImmutable());
            $em->flush();
        } else {
            $feedback = new RecommendationFeedback();
            $feedback->setRecommendation($recommendation);
            $feedback->setUser($user);
            $feedback->setLiked((bool) $request->request->get('liked'));
            $feedback->setComment($request->request->get('comment'));
            $feedback->setCreatedAt(new \DateTimeImmutable());

            $em->persist($feedback);
            $em->flush();
        }

        return $this->redirectToRoute('app_recommendation');
    }
}