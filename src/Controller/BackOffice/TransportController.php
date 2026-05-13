<?php

namespace App\Controller\BackOffice;

use App\Entity\Transport;
use App\Form\BackOffice\TransportType;
use App\Repository\TransportRepository;
use App\Service\TransportExportService;
use App\Service\TransportStatisticsService;
use Doctrine\ORM\EntityManagerInterface;
use Symfony\Bundle\FrameworkBundle\Controller\AbstractController;
use Symfony\Component\HttpFoundation\Request;
use Symfony\Component\HttpFoundation\Response;
use Symfony\Component\Routing\Attribute\Route;

#[Route('/transport')]
class TransportController extends AbstractController
{
    #[Route('/', name: 'app_transport_index', methods: ['GET'])]
    public function index(Request $request, TransportRepository $transportRepository): Response
    {
        // Get all filter parameters
        $query = $request->query->get('q');
        $type = $request->query->get('type');
        $sortBy = $request->query->get('sort', 'id');
        $order = $request->query->get('order', 'DESC');
        $minPrice = $request->query->get('minPrice');
        $maxPrice = $request->query->get('maxPrice');
        $startDate = $request->query->get('startDate');
        $endDate = $request->query->get('endDate');

        // Apply date range filter if provided
        if ($startDate || $endDate) {
            $start = $startDate ? new \DateTime($startDate) : null;
            $end = $endDate ? new \DateTime($endDate) : null;
            $transports = $transportRepository->findByDateRange($start, $end);
        } else {
            // Use advanced search
            $transports = $transportRepository->searchTransports(
                query: $query,
                type: $type,
                minPrice: $minPrice ? (float)$minPrice : null,
                maxPrice: $maxPrice ? (float)$maxPrice : null,
                sortBy: $sortBy,
                order: $order
            );
        }

        return $this->render('BackOffice/transport/index.html.twig', [
            'transports' => $transports,
            'currentQuery' => $query,
            'currentType' => $type,
            'currentSort' => $sortBy,
            'currentOrder' => $order,
            'minPrice' => $minPrice,
            'maxPrice' => $maxPrice,
            'startDate' => $startDate,
            'endDate' => $endDate,
        ]);
    }

    #[Route('/dashboard', name: 'app_transport_dashboard', methods: ['GET'])]
    public function dashboard(TransportStatisticsService $statsService): Response
    {
        $stats = $statsService->getStatistics();
        
        return $this->render('BackOffice/transport/dashboard.html.twig', [
            'stats' => $stats,
        ]);
    }

    #[Route('/export/csv', name: 'app_transport_export_csv', methods: ['GET'])]
    public function exportCsv(TransportRepository $repository, TransportExportService $exportService): Response
    {
        $transports = $repository->findAll();
        return $exportService->exportToCsv($transports);
    }

    #[Route('/export/pdf', name: 'app_transport_export_pdf', methods: ['GET'])]
    public function exportPdf(TransportRepository $repository, TransportExportService $exportService): Response
    {
        $transports = $repository->findAll();
        $pdfContent = $exportService->exportToPdf($transports);

        return new Response(
            $pdfContent,
            200,
            [
                'Content-Type' => 'application/pdf',
                'Content-Disposition' => 'attachment; filename="transports_' . date('Y-m-d_His') . '.pdf"'
            ]
        );
    }

    #[Route('/new', name: 'app_transport_new', methods: ['GET', 'POST'])]
    public function new(Request $request, EntityManagerInterface $entityManager): Response
    {
        $transport = new Transport();
        $form = $this->createForm(TransportType::class, $transport);
        $form->handleRequest($request);

        if ($form->isSubmitted() && $form->isValid()) {
            // FIX 2: Auto-sync schedule seats from transport capacity if not manually set.
            // This prevents the admin from accidentally leaving seats null or entering
            // a mismatched value vs the transport's actual capacity.
            foreach ($transport->getSchedules() as $schedule) {
                $schedule->setTransport($transport);
                if ($schedule->getAvailableSeats() === null) {
                    $schedule->setAvailableSeats($transport->getAvailableSeats());
                }
            }
            
            $entityManager->persist($transport);
            $entityManager->flush();

            $this->addFlash('success', 'Transport créé avec succès !');

            return $this->redirectToRoute('app_transport_index', [], Response::HTTP_SEE_OTHER);
        }

        return $this->render('BackOffice/transport/new.html.twig', [
            'transport' => $transport,
            'form' => $form,
        ]);
    }

    #[Route('/{id}', name: 'app_transport_show', methods: ['GET'])]
    public function show(Transport $transport): Response
    {
        return $this->render('BackOffice/transport/show.html.twig', [
            'transport' => $transport,
        ]);
    }

    #[Route('/{id}/edit', name: 'app_transport_edit', methods: ['GET', 'POST'])]
    public function edit(Request $request, Transport $transport, EntityManagerInterface $entityManager): Response
    {
        $form = $this->createForm(TransportType::class, $transport);
        $form->handleRequest($request);

        if ($form->isSubmitted() && $form->isValid()) {
            // FIX 2 (edit): Same auto-sync logic applied on edit as well,
            // so newly added schedules during an edit also inherit the correct capacity.
            foreach ($transport->getSchedules() as $schedule) {
                $schedule->setTransport($transport);
                if ($schedule->getAvailableSeats() === null) {
                    $schedule->setAvailableSeats($transport->getAvailableSeats());
                }
            }
            
            $entityManager->flush();

            $this->addFlash('success', 'Transport modifié avec succès !');

            return $this->redirectToRoute('app_transport_index', [], Response::HTTP_SEE_OTHER);
        }

        return $this->render('BackOffice/transport/edit.html.twig', [
            'transport' => $transport,
            'form' => $form,
        ]);
    }

    #[Route('/{id}', name: 'app_transport_delete', methods: ['POST'])]
    public function delete(Request $request, Transport $transport, EntityManagerInterface $entityManager): Response
    {
        if ($this->isCsrfTokenValid('delete'.$transport->getId(), $request->request->get('_token'))) {
            $entityManager->remove($transport);
            $entityManager->flush();
            
            $this->addFlash('success', 'Transport supprimé avec succès !');
        }

        return $this->redirectToRoute('app_transport_index', [], Response::HTTP_SEE_OTHER);
    }
}