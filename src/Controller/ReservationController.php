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
    #[Route('/', name: 'app_reservation_index', methods: ['GET'])]
    public function index(ReservationRepository $repo): Response
    {
        return $this->render('reservation/index.html.twig', [
            'reservations' => $repo->findAll(),
        ]);
    }

    #[Route('/new', name: 'app_reservation_new', methods: ['GET', 'POST'])]
    public function new(Request $request, EntityManagerInterface $em): Response
    {
        $this->denyAccessUnlessGranted('IS_AUTHENTICATED_FULLY');

        $reservation = new Reservation();
        $form = $this->createForm(ReservationType::class, $reservation);
        $form->handleRequest($request);

        if ($form->isSubmitted()) {
            // ✅ Compute total BEFORE validation so the entity Callback passes
            if ($reservation->getTrip() && $reservation->getNbPersons()) {
                $reservation->setTotalPrice(
                    round($reservation->getTrip()->getPrice() * $reservation->getNbPersons(), 2)
                );
            } else {
                $reservation->setTotalPrice(0);
            }

            if ($form->isValid()) {
                $reservation->setUser($this->getUser());
                $reservation->setDateReservation(new \DateTimeImmutable());
                $reservation->setStatus('pending');

                $em->persist($reservation);
                $em->flush();

                $this->addFlash('success', 'Réservation créée avec succès !');

                // 👉 Redirect to index (PRG pattern)
                return $this->redirectToRoute('app_reservation_index', [], Response::HTTP_SEE_OTHER);
            }
        }

        return $this->render('reservation/new.html.twig', [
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
    public function edit(Request $request, Reservation $reservation, EntityManagerInterface $em): Response
    {
        $form = $this->createForm(ReservationType::class, $reservation);
        $form->handleRequest($request);

        if ($form->isSubmitted()) {
            // ✅ Recompute BEFORE validation
            if ($reservation->getTrip() && $reservation->getNbPersons()) {
                $reservation->setTotalPrice(
                    round($reservation->getTrip()->getPrice() * $reservation->getNbPersons(), 2)
                );
            } else {
                $reservation->setTotalPrice(0);
            }

            if ($form->isValid()) {
                $em->flush();

                $this->addFlash('success', 'Réservation mise à jour !');

                // 👉 Redirect to index
                return $this->redirectToRoute('app_reservation_index', [], Response::HTTP_SEE_OTHER);
            }
        }

        return $this->render('reservation/edit.html.twig', [
            'reservation' => $reservation,
            'form' => $form,
        ]);
    }

    #[Route('/{id}', name: 'app_reservation_delete', methods: ['POST'])]
    public function delete(Request $request, Reservation $reservation, EntityManagerInterface $em): Response
    {
        $token = $request->request->get('_token');

        if ($this->isCsrfTokenValid('delete' . $reservation->getId(), $token)) {
            $em->remove($reservation);
            $em->flush();
            $this->addFlash('success', 'Réservation supprimée.');
        } else {
            $this->addFlash('danger', 'Erreur CSRF.');
        }

        return $this->redirectToRoute('app_reservation_index');
    }
}