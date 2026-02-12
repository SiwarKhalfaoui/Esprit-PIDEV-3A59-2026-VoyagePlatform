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
    public function new(Request $request, EntityManagerInterface $entityManager): Response
    {
        $guide = new Guide();
        $form = $this->createForm(GuideType::class, $guide);
        $form->handleRequest($request);

        if ($form->isSubmitted() && $form->isValid()) {
            $entityManager->persist($guide);
            $entityManager->flush();

            return $this->redirectToRoute('app_guide_index', [], Response::HTTP_SEE_OTHER);
        }

        return $this->render('BackOffice/guide/new.html.twig', [
            'guide' => $guide,
            'form' => $form,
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
    public function edit(Request $request, Guide $guide, EntityManagerInterface $entityManager): Response
    {
        $form = $this->createForm(GuideType::class, $guide);
        $form->handleRequest($request);

        if ($form->isSubmitted() && $form->isValid()) {
            $entityManager->flush();

            return $this->redirectToRoute('app_guide_index', [], Response::HTTP_SEE_OTHER);
        }

        return $this->render('BackOffice/guide/edit.html.twig', [
            'guide' => $guide,
            'form' => $form,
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
