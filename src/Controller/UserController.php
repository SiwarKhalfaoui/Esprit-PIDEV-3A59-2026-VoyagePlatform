<?php

namespace App\Controller;

use App\Entity\User;
use App\Form\UserType;
use App\Repository\UserRepository;
use App\Service\UserSummaryAiService;
use Doctrine\ORM\EntityManagerInterface;
use Symfony\Bundle\FrameworkBundle\Controller\AbstractController;
use Symfony\Component\HttpFoundation\Request;
use Symfony\Component\HttpFoundation\Response;
use Symfony\Component\PasswordHasher\Hasher\UserPasswordHasherInterface;
use Symfony\Component\Routing\Attribute\Route;

#[Route('/user')]
final class UserController extends AbstractController
{
    #[Route(name: 'app_user_index', methods: ['GET'])]
    public function index(UserRepository $userRepository, Request $request): Response
    {
        $search = $request->query->get('search');
        $order = $request->query->get('order');

        $users = [];

        if ($search) {
            $users = $userRepository->findBySearch($search);
        } elseif ($order) {
            $users = $userRepository->findByOrder($order);
        } else {
            $users = $userRepository->findAll();
        }

        return $this->render('user/index.html.twig', [
            'users' => $users,
            'currentSearch' => $search,
            'currentOrder' => $order
        ]);
    }

    #[Route('/dashboard', name: 'app_user_dashboard', methods: ['GET'])]
    public function dashboard(UserRepository $userRepository): Response
    {
        $totalUsers = $userRepository->count([]);
        $rawRoles = $userRepository->countByRole();
        $statsByRole = [];
        foreach ($rawRoles as $item) {
            $roleName = ($item['role'] === 'ROLE_ADMIN') ? 'Administrateur' : 'Utilisateur';
            $statsByRole[] = [
                'name' => $roleName,
                'count' => $item['count'],
                'rawRole' => $item['role']
            ];
        }
        $latestUsers = $userRepository->findLatestUsers(5);
        $usersWithPhone = $userRepository->createQueryBuilder('u')
            ->select('count(u.id)')
            ->where('u.tel IS NOT NULL AND u.tel != :empty')
            ->setParameter('empty', '')
            ->getQuery()
            ->getSingleScalarResult();

        return $this->render('user/dashboard.html.twig', [
            'stats' => [
                'total' => $totalUsers,
                'byRole' => $statsByRole,
                'latest' => $latestUsers,
                'withPhone' => $usersWithPhone
            ]
        ]);
    }

    #[Route('/new', name: 'app_user_new', methods: ['GET', 'POST'])]
    public function new(Request $request, EntityManagerInterface $entityManager, UserPasswordHasherInterface $userPasswordHasher): Response
    {
        $user = new User();
        $form = $this->createForm(UserType::class, $user, ['password_required' => true]);
        $form->handleRequest($request);

        if ($form->isSubmitted() && $form->isValid()) {
            $plainPassword = $form->get('password')->getData();
            if ($plainPassword) {
                $user->setPassword($userPasswordHasher->hashPassword($user, $plainPassword));
            }
            $entityManager->persist($user);
            $entityManager->flush();

            return $this->redirectToRoute('app_user_index', [], Response::HTTP_SEE_OTHER);
        }

        return $this->render('user/new.html.twig', [
            'user' => $user,
            'form' => $form,
        ]);
    }

    #[Route('/{id}', name: 'app_user_show', methods: ['GET'])]
    public function show(User $user, UserSummaryAiService $userSummaryAi): Response
    {
        $result = $userSummaryAi->getSummary($user);

        return $this->render('user/show.html.twig', [
            'user' => $user,
            'ai_summary' => $result['summary'],
            'ai_error' => $result['error'],
        ]);
    }

    #[Route('/{id}/edit', name: 'app_user_edit', methods: ['GET', 'POST'])]
    public function edit(Request $request, User $user, EntityManagerInterface $entityManager, UserPasswordHasherInterface $userPasswordHasher): Response
    {
        $form = $this->createForm(UserType::class, $user, ['password_required' => false]);
        $form->handleRequest($request);

        if ($form->isSubmitted() && $form->isValid()) {
            $plainPassword = $form->get('password')->getData();
            if ($plainPassword !== null && $plainPassword !== '') {
                $user->setPassword($userPasswordHasher->hashPassword($user, $plainPassword));
            }
            $entityManager->flush();

            return $this->redirectToRoute('app_user_index', [], Response::HTTP_SEE_OTHER);
        }

        return $this->render('user/edit.html.twig', [
            'user' => $user,
            'form' => $form,
        ]);
    }

    #[Route('/{id}', name: 'app_user_delete', methods: ['POST'])]
    public function delete(Request $request, User $user, EntityManagerInterface $entityManager): Response
    {
        if ($this->isCsrfTokenValid('delete'.$user->getId(), $request->getPayload()->getString('_token'))) {
            $entityManager->remove($user);
            $entityManager->flush();
        }

        return $this->redirectToRoute('app_user_index', [], Response::HTTP_SEE_OTHER);
    }
}
