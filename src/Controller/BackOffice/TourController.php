<?php

namespace App\Controller\BackOffice;

use App\Entity\Tour;
use App\Form\BackOffice\TourType;
use Doctrine\ORM\EntityManagerInterface;
use Symfony\Bundle\FrameworkBundle\Controller\AbstractController;
use Symfony\Component\HttpFoundation\Request;
use Symfony\Component\HttpFoundation\Response;
use Symfony\Component\Routing\Attribute\Route;
use Symfony\Component\HttpFoundation\File\Exception\FileException;
use Knp\Component\Pager\PaginatorInterface;

#[Route('BackOffice/tour')]
final class TourController extends AbstractController
{
  #[Route(name: 'app_tour_index', methods: ['GET'])]
public function index(Request $request, EntityManagerInterface $entityManager, PaginatorInterface $paginator): Response
{
    // Step 1: Create query builder
    $queryBuilder = $entityManager->getRepository(Tour::class)
        ->createQueryBuilder('t')
        ->orderBy('t.createdAt', 'DESC'); // newest first

    // Step 2: Paginate
    $pagination = $paginator->paginate(
        $queryBuilder,                      // query builder
        $request->query->getInt('page', 1), // current page, default 1
        10                                  // items per page
    );

    // Step 3: Render
    return $this->render('BackOffice/tour/index.html.twig', [
        'tours' => $pagination,
    ]);
}


    #[Route('/new', name: 'app_tour_new', methods: ['GET', 'POST'])]
    public function new(Request $request, EntityManagerInterface $entityManager): Response
    {
        $tour = new Tour();
        $form = $this->createForm(TourType::class, $tour);
        $form->handleRequest($request);

        if ($form->isSubmitted() && $form->isValid()) {

            foreach ($tour->getPhotos() as $photo) {
                $file = $photo->getImageFile(); 

                if ($file) {
                    $fileName = uniqid().'.'.$file->guessExtension();

                    try {
                        $file->move(
                            $this->getParameter('photos_directory'), 
                            $fileName
                        );
                    } catch (FileException $e) {
                        $this->addFlash('error', 'Could not upload image: '.$e->getMessage());
                    }

                    $photo->setImage($fileName);
                }
            }

            $entityManager->persist($tour);
            $entityManager->flush();

            $this->addFlash('success', 'Tour created successfully!');

            return $this->redirectToRoute('app_tour_index');
        }

        return $this->render('BackOffice/tour/new.html.twig', [
            'tour' => $tour,
            'form' => $form->createView(),
        ]);
    }

    #[Route('/{id}', name: 'app_tour_show', methods: ['GET'])]
    public function show(Tour $tour): Response
    {
        return $this->render('BackOffice/tour/show.html.twig', [
            'tour' => $tour,
        ]);
    }

    #[Route('/{id}/edit', name: 'app_tour_edit', methods: ['GET', 'POST'])]
    public function edit(Request $request, Tour $tour, EntityManagerInterface $entityManager): Response
    {
        $form = $this->createForm(TourType::class, $tour);
        $form->handleRequest($request);

        if ($form->isSubmitted() && $form->isValid()) {

            // 🔥 Handle image uploads during edit
            foreach ($tour->getPhotos() as $photo) {
                $file = $photo->getImageFile();

                if ($file) {
                    $fileName = uniqid().'.'.$file->guessExtension();

                    try {
                        $file->move(
                            $this->getParameter('photos_directory'),
                            $fileName
                        );
                    } catch (FileException $e) {
                        $this->addFlash('error', 'Could not upload image: '.$e->getMessage());
                    }

                    $photo->setImage($fileName);
                }
            }

            $entityManager->flush();

            $this->addFlash('success', 'Tour updated successfully!');

            return $this->redirectToRoute('app_tour_index');
        }

        return $this->render('BackOffice/tour/edit.html.twig', [
            'tour' => $tour,
            'form' => $form->createView(),
        ]);
    }

    #[Route('/{id}', name: 'app_tour_delete', methods: ['POST'])]
    public function delete(Request $request, Tour $tour, EntityManagerInterface $entityManager): Response
    {
        if ($this->isCsrfTokenValid('delete'.$tour->getId(), $request->request->get('_token'))) {
            $entityManager->remove($tour);
            $entityManager->flush();

            $this->addFlash('success', 'Tour deleted successfully!');
        }

        return $this->redirectToRoute('app_tour_index');
    }
}
