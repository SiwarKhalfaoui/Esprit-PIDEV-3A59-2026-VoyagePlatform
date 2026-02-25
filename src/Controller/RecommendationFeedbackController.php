<?php

namespace App\Controller;

use App\Entity\Recommendation;
use App\Entity\RecommendationFeedback;
use App\Repository\RecommendationFeedbackRepository;
use App\Service\ContentModerationService;
use App\Service\FeedbackAIService;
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
        ContentModerationService $moderationService,
        FeedbackAIService $aiService
    ): Response {
        $this->denyAccessUnlessGranted('IS_AUTHENTICATED_FULLY');

        $user    = $this->getUser();
        $comment = (string) $request->request->get('comment');
        $liked   = (bool) $request->request->get('liked');

        // Find existing feedback (1 feedback per user per recommendation)
        $feedback = $feedbackRepo->findOneBy([
            'recommendation' => $recommendation,
            'user'           => $user,
        ]);

        /* ===============================
           🔴 STEP 1 — API MODERATION
           =============================== */
        if ($moderationService->containsBadContent($comment)) {

            // Remove existing feedback if it exists
            if ($feedback) {
                $em->remove($feedback);
                $em->flush();
            }

            $this->addFlash(
                'error',
                'Your comment contained inappropriate language and was rejected automatically.'
            );

            return $this->redirectToRoute('app_recommendation');
        }

        /* ===============================
           🧠 STEP 2 — SCORE ADJUSTMENT
           =============================== */

        // Prefer the explicit user 'liked' choice for deterministic score changes.
        // liked=true  => positive (+5)
        // liked=false => negative (-5)
        $currentScore = $recommendation->getScore() ?? 0.0;

        $scoreBefore = $currentScore;

        if ($liked) {
            $recommendation->setScore(min(100, $currentScore + 5));
        } else {
            $recommendation->setScore(max(0, $currentScore - 5));
        }

        $em->persist($recommendation);

        // Log before/after for debugging
        try {
            $logger = $this->container->get('logger');
            $logger->debug('RecommendationFeedbackController: score change', [
                'recommendation_id' => $recommendation->getId(),
                'score_before' => $scoreBefore,
                'score_after' => $recommendation->getScore(),
                'liked' => $liked,
                'comment' => $comment,
            ]);
        } catch (\Throwable $e) {
        }
        // neutral → no change

        /* ===============================
           📝 STEP 3 — SAVE FEEDBACK
           =============================== */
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

        $this->addFlash(
            'success',
            'Feedback submitted. AI analyzed your comment automatically.'
        );

        return $this->redirectToRoute('app_recommendation');
    }
}