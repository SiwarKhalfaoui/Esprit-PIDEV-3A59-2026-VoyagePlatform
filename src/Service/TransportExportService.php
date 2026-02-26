<?php

namespace App\Service;

use App\Entity\Transport;
use Symfony\Component\HttpFoundation\StreamedResponse;

class TransportExportService
{
    public function exportToCsv(array $transports): StreamedResponse
    {
        $response = new StreamedResponse();
        $response->setCallback(function () use ($transports) {
            $handle = fopen('php://output', 'w+');
            fputs($handle, "\xEF\xBB\xBF");
            fputcsv($handle, ['ID', 'Type', 'Compagnie', 'Départ', 'Arrivée', 'Prix (€)', 'Durée (min)', 'Sièges', 'Horaires', 'Créé le'], ';');
            foreach ($transports as $transport) {
                fputcsv($handle, [
                    $transport->getId(),
                    $transport->getTypeLabel(),
                    $transport->getCompanyName(),
                    $transport->getDepartureCity(),
                    $transport->getArrivalCity(),
                    $transport->getPrice(),
                    $transport->getDurationMinutes() ?? 'N/A',
                    $transport->getAvailableSeats(),
                    $transport->getSchedules()->count(),
                    $transport->getCreatedAt()->format('d/m/Y H:i')
                ], ';');
            }
            fclose($handle);
        });
        $response->headers->set('Content-Type', 'text/csv; charset=utf-8');
        $response->headers->set('Content-Disposition', 'attachment; filename="transports_' . date('Y-m-d_His') . '.csv"');
        return $response;
    }

    public function exportToPdf(array $transports): string
    {
        $pdf = new \TCPDF('P', 'mm', 'A4', true, 'UTF-8', false);
        $pdf->SetCreator('VoyagePlatform');
        $pdf->SetTitle('Catalogue des Transports');
        $pdf->setPrintHeader(false);
        $pdf->setPrintFooter(false);
        $pdf->SetMargins(15, 15, 15);
        $pdf->SetAutoPageBreak(true, 15);
        $pdf->AddPage();
        $pdf->SetFont('helvetica', 'B', 18);
        $pdf->Cell(0, 10, 'Catalogue des Transports', 0, 1, 'C');
        $pdf->SetFont('helvetica', '', 10);
        $pdf->Cell(0, 5, 'Généré le ' . date('d/m/Y à H:i') . ' - ' . count($transports) . ' transport(s)', 0, 1, 'C');
        $pdf->Ln(10);
        $pdf->SetFont('helvetica', 'B', 9);
        $pdf->Cell(15, 7, 'Type', 1, 0, 'C', true);
        $pdf->Cell(45, 7, 'Compagnie', 1, 0, 'C', true);
        $pdf->Cell(35, 7, 'Trajet', 1, 0, 'C', true);
        $pdf->Cell(20, 7, 'Prix (€)', 1, 0, 'C', true);
        $pdf->Cell(25, 7, 'Durée', 1, 0, 'C', true);
        $pdf->Cell(20, 7, 'Sièges', 1, 1, 'C', true);
        $pdf->SetFont('helvetica', '', 8);
        foreach ($transports as $t) {
            $pdf->Cell(15, 6, $t->getTypeLabel(), 1, 0, 'C');
            $pdf->Cell(45, 6, $t->getCompanyName(), 1, 0, 'L');
            $pdf->Cell(35, 6, $t->getDepartureCity() . ' → ' . $t->getArrivalCity(), 1, 0, 'L');
            $pdf->Cell(20, 6, $t->getPrice(), 1, 0, 'R');
            $pdf->Cell(25, 6, $t->getDurationFormatted(), 1, 0, 'C');
            $pdf->Cell(20, 6, $t->getAvailableSeats(), 1, 1, 'C');
        }
        return $pdf->Output('', 'S');
    }
}
