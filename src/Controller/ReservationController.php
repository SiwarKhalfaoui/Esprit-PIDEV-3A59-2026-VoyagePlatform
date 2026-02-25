<?php

namespace App\Controller;

use App\Entity\Reservation;
use App\Form\ReservationType;
use App\Repository\ReservationRepository;
use Doctrine\ORM\EntityManagerInterface;
use Symfony\Bundle\FrameworkBundle\Controller\AbstractController;
use Symfony\Component\HttpFoundation\Request;
use Symfony\Component\HttpFoundation\Response;
use Symfony\Component\Routing\Attribute\Route;

#[Route('/reservation')]
final class ReservationController extends AbstractController
{
    #[Route(name: 'app_reservation_index', methods: ['GET'])]
    public function index(ReservationRepository $reservationRepository): Response
    {
        // Back-office: list all reservations
        return $this->render('reservation/index.html.twig', [
            'reservations' => $reservationRepository->findAll(),
        ]);
    }

    #[Route('/my', name: 'app_reservation_my', methods: ['GET'])]
    public function my(ReservationRepository $reservationRepository): Response
    {
        $this->denyAccessUnlessGranted('IS_AUTHENTICATED_FULLY');

        $reservations = $reservationRepository->findBy(
            ['user' => $this->getUser()],
            ['dateReservation' => 'DESC']
        );

        return $this->render('reservation/my.html.twig', [
            'reservations' => $reservations,
        ]);
    }

    #[Route('/new', name: 'app_reservation_new', methods: ['GET', 'POST'])]
    public function new(Request $request, EntityManagerInterface $entityManager): Response
    {
        $this->denyAccessUnlessGranted('IS_AUTHENTICATED_FULLY');

        $reservation = new Reservation();
        $form = $this->createForm(ReservationType::class, $reservation);
        $form->handleRequest($request);

        if ($form->isSubmitted() && $form->isValid()) {

            // Server-side assignments (no HTML/JS validation)
            $reservation->setUser($this->getUser());
            $reservation->setDateReservation(new \DateTimeImmutable());
            $reservation->setStatus('pending');

            // Compute total price: currently based on Trip price only
            $TripPrice = $reservation->getTrip() ? (float) $reservation->getTrip()->getPrice() : 0.0;

            // If you add Room later:
            $roomPrice = method_exists($reservation, 'getRoom') && $reservation->getRoom()
                ? (float) $reservation->getRoom()->getPricePerNight()
                : 0.0;

            $reservation->setTotalPrice($TripPrice + $roomPrice);

            $entityManager->persist($reservation);
            $entityManager->flush();

            $this->addFlash('success', 'Réservation créée avec succès.');
            return $this->redirectToRoute('app_reservation_my', [], Response::HTTP_SEE_OTHER);
        }

        return $this->render('reservation/new.html.twig', [
            'reservation' => $reservation,
            'form' => $form,
        ]);
    }

    #[Route('/{id}', name: 'app_reservation_show', methods: ['GET'])]
    public function show(Reservation $reservation): Response
    {
        return $this->render('reservation/show.html.twig', [
            'reservation' => $reservation,
        ]);
    }

    #[Route('/{id}/edit', name: 'app_reservation_edit', methods: ['GET', 'POST'])]
    public function edit(Request $request, Reservation $reservation, EntityManagerInterface $entityManager): Response
    {
        $form = $this->createForm(ReservationType::class, $reservation);
        $form->handleRequest($request);

        if ($form->isSubmitted() && $form->isValid()) {

            // Recompute total if Trip/room changed
            $TripPrice = $reservation->getTrip() ? (float) $reservation->getTrip()->getPrice() : 0.0;
            $roomPrice = method_exists($reservation, 'getRoom') && $reservation->getRoom()
                ? (float) $reservation->getRoom()->getPricePerNight()
                : 0.0;

            $reservation->setTotalPrice($TripPrice + $roomPrice);

            $entityManager->flush();
            $this->addFlash('success', 'Réservation mise à jour.');
            return $this->redirectToRoute('app_reservation_my', [], Response::HTTP_SEE_OTHER);
        }

        return $this->render('reservation/edit.html.twig', [
            'reservation' => $reservation,
            'form' => $form,
        ]);
    }

    #[Route('/{id}', name: 'app_reservation_delete', methods: ['POST'])]
    public function delete(Request $request, Reservation $reservation, EntityManagerInterface $entityManager): Response
    {
        if ($this->isCsrfTokenValid('delete'.$reservation->getId(), $request->getPayload()->getString('_token'))) {
            $entityManager->remove($reservation);
            $entityManager->flush();
            $this->addFlash('info', 'Réservation supprimée.');
        }

        return $this->redirectToRoute('app_reservation_my', [], Response::HTTP_SEE_OTHER);
    }
}