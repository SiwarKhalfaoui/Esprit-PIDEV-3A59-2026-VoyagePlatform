<?php

namespace App\Controller;

use App\Entity\Recommendation;
use App\Entity\RecommendationFeedback;
use App\Repository\RecommendationFeedbackRepository;
use App\Service\ContentModerationService;
use Doctrine\ORM\EntityManagerInterface;
use Symfony\Bundle\FrameworkBundle\Controller\AbstractController;
use Symfony\Component\HttpFoundation\Request;
use Symfony\Component\HttpFoundation\Response;
use Symfony\Component\Routing\Annotation\Route;

class RecommendationFeedbackController extends AbstractController
{
    #[Route('/recommendation/{id}/feedback', name: 'front_recommendation_feedback', methods: ['POST'])]
    public function submit(
        Recommendation $recommendation,
        Request $request,
        EntityManagerInterface $em,
        RecommendationFeedbackRepository $feedbackRepo,
        ContentModerationService $moderationService
    ): Response {
        $this->denyAccessUnlessGranted('IS_AUTHENTICATED_FULLY');

        $user = $this->getUser();
        $comment = (string) $request->request->get('comment');
        $liked = (bool) $request->request->get('liked');

        // Check if feedback already exists (we need this before moderation so we can remove existing flagged feedback)
        $feedback = $feedbackRepo->findOneBy([
            'recommendation' => $recommendation,
            'user' => $user,
        ]);

        // 🔥 AI MODERATION CHECK — if flagged, remove existing feedback (if any) and reject the submission
        if ($moderationService->containsBadContent($comment)) {
            if ($feedback) {
                $em->remove($feedback);
                $em->flush();
                $this->addFlash('error', 'Your comment contained inappropriate language and was removed.');
            } else {
                $this->addFlash('error', 'Your comment contains inappropriate language and was rejected.');
            }

            return $this->redirectToRoute('app_recommendation');
        }

        if (!$feedback) {
            $feedback = new RecommendationFeedback();
            $feedback->setRecommendation($recommendation);
            $feedback->setUser($user);
        }

        $feedback->setLiked($liked);
        $feedback->setComment($comment);
        $feedback->setCreatedAt(new \DateTimeImmutable());
        $feedback->setApproved(true);

        $em->persist($feedback);
        $em->flush();

        $this->addFlash('success', 'Your feedback has been submitted successfully.');

        return $this->redirectToRoute('app_recommendation');
    }
}