<?php

namespace App\Controller;

use App\Entity\Recommendation;
use App\Entity\User;
use App\Repository\DestinationRepository;
use App\Repository\RecommendationRepository;
use App\Repository\RecommendationFeedbackRepository;
use Doctrine\ORM\EntityManagerInterface;
use Knp\Component\Pager\PaginatorInterface;
use Symfony\Bundle\FrameworkBundle\Controller\AbstractController;
use Symfony\Component\HttpFoundation\Request;
use Symfony\Component\HttpFoundation\Response;
use Symfony\Component\Routing\Attribute\Route;

final class RecommendationController extends AbstractController
{
    // ===================== LIST + PAGINATION =====================
    #[Route('/recommendations', name: 'app_recommendation')]
    public function index(
        RecommendationRepository $repo,
        RecommendationFeedbackRepository $feedbackRepo,
        PaginatorInterface $paginator,
        Request $request
    ): Response {
        // Build query (DO NOT use findAll)
        $query = $repo->createQueryBuilder('r')
            ->orderBy('r.createdAt', 'DESC')
            ->getQuery();

        // Paginate results
        $recommendations = $paginator->paginate(
            $query,
            $request->query->getInt('page', 1),
            6
        );

        // Get feedbacks of current user (if logged in)
        $userFeedbacks = [];
        $user = $this->getUser();

        if ($user) {
            foreach ($recommendations as $rec) {
                $feedback = $feedbackRepo->findOneBy([
                    'recommendation' => $rec,
                    'user' => $user,
                ]);

                if ($feedback) {
                    $userFeedbacks[$rec->getId()] = $feedback;
                }
            }
        }

        return $this->render('recommendation/index.html.twig', [
            'recommendations' => $recommendations,
            'userFeedbacks' => $userFeedbacks,
        ]);
    }

    // ===================== GENERATE RECOMMENDATIONS =====================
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
            $rec->setCreatedAt(new \DateTimeImmutable());

            $em->persist($rec);
        }

        $em->flush();

        return $this->redirectToRoute('app_recommendation');
    }

    // ===================== CREATE =====================
    #[Route('/recommendations/new', name: 'app_recommendation_new')]
    public function new(
        Request $request,
        EntityManagerInterface $em,
        DestinationRepository $destinationRepo
    ): Response {
        $this->denyAccessUnlessGranted('IS_AUTHENTICATED_FULLY');

        if ($request->isMethod('POST')) {
            $rec = new Recommendation();
            $rec->setUser($this->getUser());
            $rec->setDestination(
                $destinationRepo->find($request->request->get('destination'))
            );
            $rec->setScore((float) $request->request->get('score'));
            $rec->setReason($request->request->get('reason'));
            $rec->setCreatedAt(new \DateTimeImmutable());

            $em->persist($rec);
            $em->flush();

            return $this->redirectToRoute('app_recommendation');
        }

        return $this->render('recommendation/new.html.twig', [
            'destinations' => $destinationRepo->findAll(),
        ]);
    }

    // ===================== EDIT =====================
    #[Route('/recommendations/edit/{id}', name: 'app_recommendation_edit')]
    public function edit(
        Recommendation $rec,
        Request $request,
        EntityManagerInterface $em
    ): Response {
        if ($rec->getUser() !== $this->getUser()) {
            throw $this->createAccessDeniedException('You can only edit your own recommendation.');
        }

        if ($request->isMethod('POST')) {
            $rec->setScore((float) $request->request->get('score'));
            $rec->setReason($request->request->get('reason'));

            $em->flush();

            return $this->redirectToRoute('app_recommendation');
        }

        return $this->render('recommendation/edit.html.twig', [
            'rec' => $rec,
        ]);
    }

    // ===================== DELETE =====================
    #[Route('/recommendations/delete/{id}', name: 'app_recommendation_delete')]
    public function delete(
        Recommendation $rec,
        EntityManagerInterface $em
    ): Response {
        if ($rec->getUser() !== $this->getUser()) {
            throw $this->createAccessDeniedException('You can only delete your own recommendation.');
        }

        $em->remove($rec);
        $em->flush();

        return $this->redirectToRoute('app_recommendation');
    }
}