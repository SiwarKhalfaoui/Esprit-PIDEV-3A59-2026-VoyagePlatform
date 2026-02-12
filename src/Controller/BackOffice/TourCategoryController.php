<?php

namespace App\Controller\BackOffice;

use App\Entity\TourCategory;
use App\Form\BackOffice\TourCategoryType;
use Doctrine\ORM\EntityManagerInterface;
use Symfony\Bundle\FrameworkBundle\Controller\AbstractController;
use Symfony\Component\HttpFoundation\Request;
use Symfony\Component\HttpFoundation\Response;
use Symfony\Component\Routing\Attribute\Route;
use Knp\Component\Pager\PaginatorInterface;
use Symfony\Component\HttpFoundation\JsonResponse;

#[Route('BackOffice/tour/category')]
final class TourCategoryController extends AbstractController
{

#[Route(name: 'app_tour_category_index', methods: ['GET'])]
public function index(
    EntityManagerInterface $entityManager,
    Request $request,
    PaginatorInterface $paginator
): Response {

    $query = $entityManager
        ->getRepository(TourCategory::class)
        ->createQueryBuilder('c')
        ->orderBy('c.id', 'DESC')
        ->getQuery();

    $tourCategories = $paginator->paginate(
        $query,
        $request->query->getInt('page', 1),
        5
    );

    return $this->render('BackOffice/tour_category/index.html.twig', [
        'tour_categories' => $tourCategories,
    ]);
}


    #[Route('/new', name: 'app_tour_category_new', methods: ['GET', 'POST'])]
    public function new(Request $request, EntityManagerInterface $entityManager): Response
    {
        $tourCategory = new TourCategory();
        $form = $this->createForm(TourCategoryType::class, $tourCategory);
        $form->handleRequest($request);

        if ($form->isSubmitted() && $form->isValid()) {
            $entityManager->persist($tourCategory);
            $entityManager->flush();

            return $this->redirectToRoute('app_tour_category_index', [], Response::HTTP_SEE_OTHER);
        }

        return $this->render('BackOffice/tour_category/new.html.twig', [
            'tour_category' => $tourCategory,
            'form' => $form,
        ]);
    }

    #[Route('/{id}', name: 'app_tour_category_show', methods: ['GET'])]
    public function show(TourCategory $tourCategory): Response
    {
        return $this->render('BackOffice/tour_category/show.html.twig', [
            'tour_category' => $tourCategory,
        ]);
    }

    #[Route('/{id}/edit', name: 'app_tour_category_edit', methods: ['GET', 'POST'])]
    public function edit(Request $request, TourCategory $tourCategory, EntityManagerInterface $entityManager): Response
    {
        $form = $this->createForm(TourCategoryType::class, $tourCategory);
        $form->handleRequest($request);

        if ($form->isSubmitted() && $form->isValid()) {
            $entityManager->flush();

            return $this->redirectToRoute('app_tour_category_index', [], Response::HTTP_SEE_OTHER);
        }

        return $this->render('BackOffice/tour_category/edit.html.twig', [
            'tour_category' => $tourCategory,
            'form' => $form,
        ]);
    }

 #[Route('/{id}', name: 'app_tour_category_delete', methods: ['POST'])]
public function delete(Request $request, TourCategory $tourCategory, EntityManagerInterface $entityManager): Response
{
    // Correct CSRF check
    if ($this->isCsrfTokenValid('delete'.$tourCategory->getId(), $request->request->get('_token'))) {

        // Check if any Tours reference this category
        $toursCount = $entityManager->getRepository(\App\Entity\Tour::class)
            ->count(['category' => $tourCategory]);

        if ($toursCount > 0) {
            // Show error message if category is linked to tours
            $this->addFlash('error', 'Cannot delete this category because it is associated with one or more tours.');
        } else {
            // Safe to delete
            $entityManager->remove($tourCategory);
            $entityManager->flush();
            $this->addFlash('success', 'Category deleted successfully.');
        }
    } else {
        $this->addFlash('error', 'Invalid CSRF token.');
    }

    return $this->redirectToRoute('app_tour_category_index', [], Response::HTTP_SEE_OTHER);
}

#[Route('/{id}/check', name: 'app_tour_category_check', methods: ['GET'])]
public function checkCategory(TourCategory $tourCategory, EntityManagerInterface $entityManager): JsonResponse
{
    $toursCount = $entityManager->getRepository(\App\Entity\Tour::class)
        ->count(['category' => $tourCategory]);

    return $this->json(['hasTours' => $toursCount > 0]);
}



}
