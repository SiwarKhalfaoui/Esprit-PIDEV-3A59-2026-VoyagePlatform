<?php

namespace App\Service;

use App\Entity\Transport;
use Symfony\Component\HttpFoundation\StreamedResponse;

/**
 * Service for exporting transport data to various formats
 */
class TransportExportService
{
    /**
     * Export transports to CSV
     */
    public function exportToCsv(array $transports): StreamedResponse
    {
        $response = new StreamedResponse();
        $response->setCallback(function () use ($transports) {
            $handle = fopen('php://output', 'w+');

            // UTF-8 BOM for Excel compatibility
            fputs($handle, "\xEF\xBB\xBF");

            // Header row
            fputcsv($handle, [
                'ID',
                'Type',
                'Compagnie',
                'Départ',
                'Arrivée',
                'Prix (€)',
                'Durée (min)',
                'Sièges',
                'Horaires',
                'Créé le'
            ], ';');

            // Data rows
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

    /**
     * Export transports to PDF
     */
    public function exportToPdf(array $transports): string
    {
        $pdf = new \TCPDF(PDF_PAGE_ORIENTATION, PDF_UNIT, PDF_PAGE_FORMAT, true, 'UTF-8', false);

        // Document information
        $pdf->SetCreator('VoyagePlatform');
        $pdf->SetAuthor('ESPRIT Travel Assistant');
        $pdf->SetTitle('Catalogue des Transports');
        $pdf->SetSubject('Liste des transports disponibles');

        // Remove default header/footer
        $pdf->setPrintHeader(false);
        $pdf->setPrintFooter(false);

        // Set margins
        $pdf->SetMargins(15, 15, 15);
        $pdf->SetAutoPageBreak(TRUE, 15);

        // Add a page
        $pdf->AddPage();

        // Set font
        $pdf->SetFont('helvetica', '', 10);

        // Title
        $pdf->SetFont('helvetica', 'B', 18);
        $pdf->SetTextColor(52, 183, 167);
        $pdf->Cell(0, 10, 'Catalogue des Transports', 0, 1, 'C');
        $pdf->Ln(5);

        // Subtitle
        $pdf->SetFont('helvetica', '', 10);
        $pdf->SetTextColor(100, 100, 100);
        $pdf->Cell(0, 5, 'Généré le ' . date('d/m/Y à H:i'), 0, 1, 'C');
        $pdf->Cell(0, 5, count($transports) . ' transport(s) disponible(s)', 0, 1, 'C');
        $pdf->Ln(10);

        // Reset text color
        $pdf->SetTextColor(0, 0, 0);

        // Table header
        $pdf->SetFillColor(52, 183, 167);
        $pdf->SetTextColor(255, 255, 255);
        $pdf->SetFont('helvetica', 'B', 9);

        $pdf->Cell(15, 7, 'Type', 1, 0, 'C', true);
        $pdf->Cell(45, 7, 'Compagnie', 1, 0, 'C', true);
        $pdf->Cell(35, 7, 'Trajet', 1, 0, 'C', true);
        $pdf->Cell(20, 7, 'Prix (€)', 1, 0, 'C', true);
        $pdf->Cell(25, 7, 'Durée', 1, 0, 'C', true);
        $pdf->Cell(20, 7, 'Sièges', 1, 0, 'C', true);
        $pdf->Cell(20, 7, 'Horaires', 1, 1, 'C', true);

        // Table body
        $pdf->SetFillColor(245, 245, 245);
        $pdf->SetTextColor(0, 0, 0);
        $pdf->SetFont('helvetica', '', 8);

        $fill = false;
        foreach ($transports as $transport) {
            $pdf->Cell(15, 6, $this->getTypeEmoji($transport->getType()), 1, 0, 'C', $fill);
            $pdf->Cell(45, 6, $transport->getCompanyName(), 1, 0, 'L', $fill);
            $pdf->Cell(35, 6, $transport->getDepartureCity() . ' → ' . $transport->getArrivalCity(), 1, 0, 'L', $fill);
            $pdf->Cell(20, 6, $transport->getPrice(), 1, 0, 'R', $fill);
            $pdf->Cell(25, 6, $transport->getDurationFormatted(), 1, 0, 'C', $fill);
            $pdf->Cell(20, 6, $transport->getAvailableSeats(), 1, 0, 'C', $fill);
            $pdf->Cell(20, 6, $transport->getSchedules()->count(), 1, 1, 'C', $fill);

            $fill = !$fill;
        }

        // Fix PhpStan: replaced always-true `count($transports) > 0` with strict empty check
        if ($transports !== []) {
            $pdf->Ln(10);
            $pdf->SetFont('helvetica', 'B', 12);
            $pdf->Cell(0, 7, 'Statistiques', 0, 1, 'L');
            $pdf->SetFont('helvetica', '', 9);

            $totalSchedules = 0;
            $totalPrice = 0.0;
            foreach ($transports as $transport) {
                $totalSchedules += $transport->getSchedules()->count();
                $totalPrice += floatval($transport->getPrice());
            }

            $avgPrice = $totalPrice / count($transports);

            $pdf->Cell(0, 5, '• Total de transports: ' . count($transports), 0, 1);
            $pdf->Cell(0, 5, '• Total d\'horaires: ' . $totalSchedules, 0, 1);
            $pdf->Cell(0, 5, '• Prix moyen: ' . number_format($avgPrice, 2) . ' €', 0, 1);
        }

        return $pdf->Output('transports.pdf', 'S');
    }

    private function getTypeEmoji(string $type): string
    {
        return match($type) {
            'plane' => 'Avion',
            'train' => 'Train',
            'bus' => 'Bus',
            'ferry' => 'Ferry',
            'car_rental' => 'Voiture',
            default => $type
        };
    }
}