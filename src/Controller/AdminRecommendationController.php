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
    public function index(
        Request $request,
        RecommendationRepository $repo,
        UserRepository $userRepo,
        DestinationRepository $destinationRepo
    ): Response {
        // ✅ Fixed: pass all variables the template expects
        $currentQuery        = $request->query->get('q', '');
        $minScore            = $request->query->get('minScore', '');
        $maxScore            = $request->query->get('maxScore', '');
        $currentUserId       = $request->query->get('userId', '');
        $currentDestinationId = $request->query->get('destinationId', '');
        $startDate           = $request->query->get('startDate', '');
        $endDate             = $request->query->get('endDate', '');
        $sort                = $request->query->get('sort', 'createdAt');
        $order               = $request->query->get('order', 'DESC');

        $allowedSorts  = ['createdAt', 'score', 'id'];
        $allowedOrders = ['ASC', 'DESC'];
        if (!in_array($sort, $allowedSorts, true))  { $sort  = 'createdAt'; }
        if (!in_array($order, $allowedOrders, true)) { $order = 'DESC'; }

        $qb = $repo->createQueryBuilder('r')
            ->leftJoin('r.user', 'u')
            ->leftJoin('r.destination', 'd')
            ->addSelect('u', 'd')
            ->orderBy('r.' . $sort, $order);

        if ($currentQuery !== '') {
            $qb->andWhere('u.email LIKE :q OR d.name LIKE :q')
               ->setParameter('q', '%' . $currentQuery . '%');
        }
        if ($minScore !== '') {
            $qb->andWhere('r.score >= :minScore')->setParameter('minScore', (float) $minScore);
        }
        if ($maxScore !== '') {
            $qb->andWhere('r.score <= :maxScore')->setParameter('maxScore', (float) $maxScore);
        }
        if ($currentUserId !== '') {
            $qb->andWhere('u.id = :userId')->setParameter('userId', $currentUserId);
        }
        if ($currentDestinationId !== '') {
            $qb->andWhere('d.id = :destId')->setParameter('destId', $currentDestinationId);
        }
        if ($startDate !== '') {
            $qb->andWhere('r.createdAt >= :startDate')
               ->setParameter('startDate', new \DateTimeImmutable($startDate));
        }
        if ($endDate !== '') {
            $qb->andWhere('r.createdAt <= :endDate')
               ->setParameter('endDate', new \DateTimeImmutable($endDate . ' 23:59:59'));
        }

        return $this->render('admin_recommendation/index.html.twig', [
            'recommendations'      => $qb->getQuery()->getResult(),
            'users'                => $userRepo->findAll(),
            'destinations'         => $destinationRepo->findAll(),
            'currentQuery'         => $currentQuery,
            'minScore'             => $minScore,
            'maxScore'             => $maxScore,
            'currentUserId'        => $currentUserId,
            'currentDestinationId' => $currentDestinationId,
            'startDate'            => $startDate,
            'endDate'              => $endDate,
            'currentSort'          => $sort,
            'currentOrder'         => $order,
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
            $rec->setScore((float) $request->request->get('score'));
            $rec->setReason($request->request->get('reason'));
            $rec->setCreatedAt(new \DateTimeImmutable());

            $em->persist($rec);
            $em->flush();

            return $this->redirectToRoute('admin_recommendation_index');
        }

        return $this->render('admin_recommendation/new.html.twig', [
            'users'        => $userRepo->findAll(),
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
            $rec->setScore((float) $request->request->get('score'));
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