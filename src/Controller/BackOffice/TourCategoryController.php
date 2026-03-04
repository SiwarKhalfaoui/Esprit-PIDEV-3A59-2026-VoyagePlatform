<?php

namespace App\Controller\BackOffice;

use App\Entity\TourCategory;
use App\Form\BackOffice\TourCategoryType;
use Doctrine\ORM\EntityManagerInterface;
use Knp\Component\Pager\PaginatorInterface;
use Symfony\Bundle\FrameworkBundle\Controller\AbstractController;
use Symfony\Component\Form\FormInterface;
use Symfony\Component\HttpFoundation\JsonResponse;
use Symfony\Component\HttpFoundation\Request;
use Symfony\Component\HttpFoundation\Response;
use Symfony\Component\Routing\Attribute\Route;

#[Route('/BackOffice/tour/category')]
final class TourCategoryController extends AbstractController
{
    private function collectFormErrors(FormInterface $form): array
    {
        $errors = [];
        foreach ($form->getErrors(true) as $error) {
            $errors[] = $error->getMessage();
        }
        return array_values(array_unique(array_filter($errors)));
    }

    #[Route(name: 'app_tour_category_index', methods: ['GET'])]
    public function index(Request $request, EntityManagerInterface $em, PaginatorInterface $paginator): Response
    {
        $qb = $em->getRepository(TourCategory::class)
            ->createQueryBuilder('c')
            ->orderBy('c.id', 'DESC');

        $pagination = $paginator->paginate($qb, $request->query->getInt('page', 1), 10);

        $savedMsg = match($request->query->get('saved')) {
            'created' => '✓ Category created successfully!',
            'updated' => '✓ Category updated successfully!',
            'deleted' => '✓ Category deleted successfully!',
            'hasTours' => '✗ Cannot delete: this category is assigned to one or more tours.',
            'csrf'     => '✗ Invalid CSRF token.',
            default    => null,
        };

        $savedType = in_array($request->query->get('saved'), ['hasTours', 'csrf']) ? 'danger' : 'success';

        return $this->render('BackOffice/tour_category/index.html.twig', [
            'tour_categories' => $pagination,
            'savedMsg'        => $savedMsg,
            'savedType'       => $savedType,
        ]);
    }

    #[Route('/new', name: 'app_tour_category_new', methods: ['GET', 'POST'])]
    public function new(Request $request, EntityManagerInterface $em): Response
    {
        $category = new TourCategory();
        $form     = $this->createForm(TourCategoryType::class, $category);
        $form->handleRequest($request);

        if ($form->isSubmitted() && $form->isValid()) {
            $em->persist($category);
            $em->flush();

            return $this->redirectToRoute('app_tour_category_index', ['saved' => 'created']);
        }

        return $this->render('BackOffice/tour_category/new.html.twig', [
            'tour_category' => $category,
            'form'          => $form,
        ]);
    }

    #[Route('/{id}/edit', name: 'app_tour_category_edit', methods: ['GET', 'POST'])]
    public function edit(Request $request, TourCategory $tourCategory, EntityManagerInterface $em): Response
    {
        $form = $this->createForm(TourCategoryType::class, $tourCategory);
        $form->handleRequest($request);

        if ($form->isSubmitted() && $form->isValid()) {
            $em->flush();

            return $this->redirectToRoute('app_tour_category_index', ['saved' => 'updated']);
        }

        return $this->render('BackOffice/tour_category/edit.html.twig', [
            'tour_category' => $tourCategory,
            'form'          => $form,
        ]);
    }

    #[Route('/{id}', name: 'app_tour_category_show', methods: ['GET'])]
    public function show(TourCategory $tourCategory): Response
    {
        return $this->render('BackOffice/tour_category/show.html.twig', [
            'tour_category' => $tourCategory,
        ]);
    }

    #[Route('/{id}', name: 'app_tour_category_delete', methods: ['POST'])]
    public function delete(Request $request, TourCategory $tourCategory, EntityManagerInterface $em): Response
    {
        if ($this->isCsrfTokenValid('delete'.$tourCategory->getId(), $request->request->get('_token'))) {
            $toursCount = $em->getRepository(\App\Entity\Tour::class)->count(['category' => $tourCategory]);

            if ($toursCount > 0) {
                return $this->redirectToRoute('app_tour_category_index', ['saved' => 'hasTours']);
            }

            $em->remove($tourCategory);
            $em->flush();

            return $this->redirectToRoute('app_tour_category_index', ['saved' => 'deleted']);
        }

        return $this->redirectToRoute('app_tour_category_index', ['saved' => 'csrf']);
    }

    #[Route('/{id}/check', name: 'app_tour_category_check', methods: ['GET'])]
    public function check(TourCategory $tourCategory, EntityManagerInterface $em): JsonResponse
    {
        $count = $em->getRepository(\App\Entity\Tour::class)->count(['category' => $tourCategory]);
        return $this->json(['hasTours' => $count > 0]);
    }
}
