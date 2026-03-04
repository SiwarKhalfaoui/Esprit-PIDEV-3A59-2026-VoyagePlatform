<?php

namespace App\Controller\BackOffice;

use App\Entity\Guide;
use App\Form\BackOffice\GuideType;
use Doctrine\ORM\EntityManagerInterface;
use Symfony\Bundle\FrameworkBundle\Controller\AbstractController;
use Symfony\Component\HttpFoundation\Request;
use Symfony\Component\HttpFoundation\Response;
use Symfony\Component\Routing\Attribute\Route;
use Knp\Component\Pager\PaginatorInterface;
use Symfony\Component\HttpFoundation\JsonResponse;
use Symfony\Component\PasswordHasher\Hasher\UserPasswordHasherInterface;
use Symfony\Component\Form\FormError;

#[Route('BackOffice/guide')]
final class GuideController extends AbstractController
{
   #[Route(name: 'app_guide_index', methods: ['GET'])]
public function index(
    Request $request,
    EntityManagerInterface $entityManager,
    PaginatorInterface $paginator
): Response
{
    $queryBuilder = $entityManager
        ->getRepository(Guide::class)
        ->createQueryBuilder('g')
        ->orderBy('g.createdAt', 'DESC');

    $pagination = $paginator->paginate(
        $queryBuilder,
        $request->query->getInt('page', 1),
        10
    );

    return $this->render('BackOffice/guide/index.html.twig', [
        'guides' => $pagination
    ]);
}

    #[Route('/new', name: 'app_guide_new', methods: ['GET', 'POST'])]
    public function new(Request $request, EntityManagerInterface $entityManager, UserPasswordHasherInterface $passwordHasher): Response
    {
        $guide = new Guide();
        $form = $this->createForm(GuideType::class, $guide);
        $form->handleRequest($request);

        if ($form->isSubmitted() && $form->isValid()) {
            // Ensure a password is provided when creating a new guide
            $plainPasswordCheck = $form->get('plainPassword')->getData();
            if (!$plainPasswordCheck) {
                $form->get('plainPassword')->addError(new FormError('Please provide a password for the guide.'));
            }

            // If there are now errors, re-render the form
            if (count($form->getErrors(true)) > 0) {
                return $this->render('BackOffice/guide/new.html.twig', [
                    'guide' => $guide,
                    'form' => $form->createView(),
                ]);
            }
            // Handle uploaded profile photo (unmapped `photoFile` field)
            $photoFile = $form->get('photoFile')->getData();
            if ($photoFile) {
                $uploadsDir = $this->getParameter('kernel.project_dir') . '/public/uploads/guides';
                if (!is_dir($uploadsDir)) {
                    @mkdir($uploadsDir, 0755, true);
                }
                $filename = bin2hex(random_bytes(10)) . '.' . ($photoFile->guessExtension() ?: 'jpg');
                $photoFile->move($uploadsDir, $filename);
                $guide->setPhoto($filename);
            }

            // Validate and set password — password column is NOT NULL in DB
            $plainPassword = $form->get('plainPassword')->getData();
            if ($plainPassword === null || $plainPassword === '') {
                $form->get('plainPassword')->addError(new FormError('Please provide a password.'));
            } else {
                $guide->setPassword($passwordHasher->hashPassword($guide, $plainPassword));

                $entityManager->persist($guide);
                $entityManager->flush();

                return $this->redirectToRoute('app_guide_index', [], Response::HTTP_SEE_OTHER);
            }
        }

        return $this->render('BackOffice/guide/new.html.twig', [
            'guide' => $guide,
            'form' => $form->createView(),
        ]);
    }

    #[Route('/{id}', name: 'app_guide_show', methods: ['GET'])]
    public function show(Guide $guide): Response
    {
        return $this->render('BackOffice/guide/show.html.twig', [
            'guide' => $guide,
        ]);
    }

    #[Route('/{id}/edit', name: 'app_guide_edit', methods: ['GET', 'POST'])]
    public function edit(Request $request, Guide $guide, EntityManagerInterface $entityManager, UserPasswordHasherInterface $passwordHasher): Response
    {
        $form = $this->createForm(GuideType::class, $guide);
        $form->handleRequest($request);

        if ($form->isSubmitted() && $form->isValid()) {
            // Handle uploaded profile photo (unmapped `photoFile` field)
            $photoFile = $form->get('photoFile')->getData();
            if ($photoFile) {
                $uploadsDir = $this->getParameter('kernel.project_dir') . '/public/uploads/guides';
                if (!is_dir($uploadsDir)) {
                    @mkdir($uploadsDir, 0755, true);
                }
                $filename = bin2hex(random_bytes(10)) . '.' . ($photoFile->guessExtension() ?: 'jpg');
                $photoFile->move($uploadsDir, $filename);
                $guide->setPhoto($filename);
            }

            // Hash and set password when provided via the unmapped `plainPassword` field
            $plainPassword = $form->get('plainPassword')->getData();
            if ($plainPassword) {
                $guide->setPassword($passwordHasher->hashPassword($guide, $plainPassword));
            }

            $entityManager->flush();

            return $this->redirectToRoute('app_guide_index', [], Response::HTTP_SEE_OTHER);
        }

        return $this->render('BackOffice/guide/edit.html.twig', [
            'guide' => $guide,
            'form' => $form->createView(),
        ]);
    }

    #[Route('/{id}', name: 'app_guide_delete', methods: ['POST'])]
public function delete(Request $request, Guide $guide, EntityManagerInterface $entityManager): Response
{
    // Fix CSRF check
    if ($this->isCsrfTokenValid('delete'.$guide->getId(), $request->request->get('_token'))) {

        // Check if any Tours reference this guide
        $toursCount = $entityManager->getRepository(\App\Entity\Tour::class)
            ->count(['guide' => $guide]);

        if ($toursCount > 0) {
            // Show error message if guide is linked to tours
            $this->addFlash('error', 'Cannot delete this guide because it is associated with one or more tours.');
        } else {
            // Safe to delete
            $entityManager->remove($guide);
            $entityManager->flush();
            $this->addFlash('success', 'Guide deleted successfully.');
        }
    } else {
        $this->addFlash('error', 'Invalid CSRF token.');
    }

    return $this->redirectToRoute('app_guide_index', [], Response::HTTP_SEE_OTHER);
}

#[Route('/{id}/check', name: 'app_guide_check', methods: ['GET'])]
public function checkGuide(Guide $guide, EntityManagerInterface $entityManager): JsonResponse
{
    $toursCount = $entityManager->getRepository(\App\Entity\Tour::class)
        ->count(['guide' => $guide]);

    return $this->json(['hasTours' => $toursCount > 0]);
}


}
