<?php

namespace App\Controller;

use App\Entity\Trip;
use App\Form\TripType;
use App\Repository\TripRepository;
use Doctrine\ORM\EntityManagerInterface;
use Symfony\Bundle\FrameworkBundle\Controller\AbstractController;
use Symfony\Component\HttpFoundation\Request;
use Symfony\Component\HttpFoundation\Response;
use Symfony\Component\Routing\Attribute\Route;

// ✅ Add these:
use App\Model\TripSearch;
use App\Form\TripSearchType;
// If you plan to use KnpPaginator, uncomment the next line and inject it:
// use Knp\Component\Pager\PaginatorInterface;

#[Route('/trip')]
final class TripController extends AbstractController
{
    #[Route(name: 'app_trip_index', methods: ['GET'])]
    public function index(
        Request $request,
        TripRepository $tripRepository
        // , PaginatorInterface $paginator // <- if using KnpPaginator
    ): Response {
        // Build search model and bind from GET
        $search = new TripSearch();
        $search->page = max(1, (int) $request->query->get('page', 1));

        $form = $this->createForm(TripSearchType::class, $search, [
            'method' => 'GET',
        ]);
        $form->handleRequest($request);

        // Build filtered query
        $qb = $tripRepository->createFilteredQueryBuilder($search);

        // OPTION A: without paginator
        $trips = $qb->getQuery()->getResult();

        // OPTION B: with KnpPaginator (uncomment if installed)
        /*
        $pagination = $paginator->paginate(
            $qb,             // Query|QueryBuilder
            $search->page,   // current page
            10               // per page
        );
        */

        return $this->render('trip/index.html.twig', [
            'form'  => $form,     // so you can render the search form
            'trips' => $trips,    // remove if you use pagination
            // 'pagination' => $pagination, // uncomment if using paginator
        ]);
    }

    #[Route('/new', name: 'app_trip_new', methods: ['GET', 'POST'])]
    public function new(Request $request, EntityManagerInterface $entityManager): Response
    {
        $trip = new Trip();
        $form = $this->createForm(TripType::class, $trip);
        $form->handleRequest($request);

        if ($form->isSubmitted() && $form->isValid()) {
            $entityManager->persist($trip);
            $entityManager->flush();

            $this->addFlash('success', 'Voyage créé avec succès.');
            return $this->redirectToRoute('app_trip_index', [], Response::HTTP_SEE_OTHER);
        }

        return $this->render('trip/new.html.twig', [
            'trip' => $trip,
            'form' => $form,
        ]);
    }

    #[Route('/{id}', name: 'app_trip_show', methods: ['GET'])]
    public function show(Trip $trip): Response
    {
        return $this->render('trip/show.html.twig', [
            'trip' => $trip,
        ]);
    }

    #[Route('/{id}/edit', name: 'app_trip_edit', methods: ['GET', 'POST'])]
    public function edit(Request $request, Trip $trip, EntityManagerInterface $entityManager): Response
    {
        $form = $this->createForm(TripType::class, $trip);
        $form->handleRequest($request);

        if ($form->isSubmitted() && $form->isValid()) {
            $entityManager->flush();

            $this->addFlash('success', 'Voyage modifié avec succès.');
            return $this->redirectToRoute('app_trip_index', [], Response::HTTP_SEE_OTHER);
        }

        return $this->render('trip/edit.html.twig', [
            'trip' => $trip,
            'form' => $form,
        ]);
    }

    #[Route('/{id}', name: 'app_trip_delete', methods: ['POST'])]
    public function delete(Request $request, Trip $trip, EntityManagerInterface $entityManager): Response
    {
        if ($this->isCsrfTokenValid('delete'.$trip->getId(), $request->getPayload()->getString('_token'))) {
            $entityManager->remove($trip);
            $entityManager->flush();
            $this->addFlash('success', 'Voyage supprimé avec succès.');
        }

        return $this->redirectToRoute('app_trip_index', [], Response::HTTP_SEE_OTHER);
    }
}