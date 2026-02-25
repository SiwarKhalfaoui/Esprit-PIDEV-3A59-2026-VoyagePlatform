<?php

namespace App\Service;

use App\Entity\Booking;

class PdfTicketService
{
    public function generateTicket(Booking $booking): string
    {
        $pdf = new \TCPDF('L', 'mm', [210, 99], true, 'UTF-8', false);

        $pdf->SetCreator('TRAVA');
        $pdf->SetAuthor('TRAVA');
        $pdf->SetTitle('Ticket - ' . $booking->getBookingReference());
        $pdf->setPrintHeader(false);
        $pdf->setPrintFooter(false);
        $pdf->SetMargins(0, 0, 0);
        $pdf->SetAutoPageBreak(false);
        $pdf->AddPage();

        $transport = $booking->getTransport();
        $schedule  = $booking->getSchedule();

        // Background
        $pdf->SetFillColor(15, 23, 42);
        $pdf->Rect(0, 0, 210, 99, 'F');

        // Accent strip
        $pdf->SetFillColor(99, 102, 241);
        $pdf->Rect(0, 0, 6, 99, 'F');

        // Company / Type
        $pdf->SetFont('helvetica', 'B', 10);
        $pdf->SetTextColor(99, 102, 241);
        $pdf->SetXY(12, 8);
        $pdf->Cell(60, 6, strtoupper($transport->getTypeLabel() . ' - ' . $transport->getCompanyName()), 0, 0, 'L');

        // Booking reference
        $pdf->SetFont('helvetica', 'B', 9);
        $pdf->SetTextColor(148, 163, 184);
        $pdf->SetXY(140, 8);
        $pdf->Cell(60, 6, 'REFERENCE', 0, 0, 'R');
        $pdf->SetFont('helvetica', 'B', 12);
        $pdf->SetTextColor(255, 255, 255);
        $pdf->SetXY(140, 14);
        $pdf->Cell(60, 6, $booking->getBookingReference(), 0, 0, 'R');

        // Departure city
        $pdf->SetFont('helvetica', 'B', 26);
        $pdf->SetTextColor(255, 255, 255);
        $pdf->SetXY(12, 20);
        $pdf->Cell(78, 12, strtoupper($transport->getDepartureCity()), 0, 0, 'L');

        // Arrow — draw lines instead of unicode character
        $pdf->SetDrawColor(99, 102, 241);
        $pdf->SetLineWidth(1.0);
        $pdf->Line(93, 27, 113, 27);          // horizontal line
        $pdf->SetLineWidth(0.6);
        $pdf->Line(110, 24, 113, 27);         // arrow top
        $pdf->Line(110, 30, 113, 27);         // arrow bottom

        // Arrival city
        $pdf->SetFont('helvetica', 'B', 26);
        $pdf->SetTextColor(255, 255, 255);
        $pdf->SetXY(116, 20);
        $pdf->Cell(84, 12, strtoupper($transport->getArrivalCity()), 0, 0, 'R');

        // Divider
        $pdf->SetDrawColor(99, 102, 241);
        $pdf->SetLineWidth(0.4);
        $pdf->Line(12, 37, 198, 37);

        // Info columns
        $labelColor  = [148, 163, 184];
        $valueColor  = [255, 255, 255];
        $accentColor = [99, 102, 241];

        $this->ticketInfoBlock($pdf, 12,  42, 'DATE',      $schedule->getDepartureDate()->format('d M Y'), $labelColor, $valueColor);
        $this->ticketInfoBlock($pdf, 52,  42, 'DEPART',    $schedule->getDepartureTime()->format('H:i'),   $labelColor, $accentColor, 16);
        $this->ticketInfoBlock($pdf, 88,  42, 'ARRIVEE',   $schedule->getArrivalTime()->format('H:i'),     $labelColor, $accentColor, 16);
        $this->ticketInfoBlock($pdf, 124, 42, 'PASSAGERS', (string)$booking->getNumberOfPassengers(),      $labelColor, $valueColor);
        $this->ticketInfoBlock($pdf, 155, 42, 'TOTAL PAYE',
            number_format(floatval($booking->getTotalPrice()), 2) . ' EUR',
            $labelColor, [74, 222, 128], 13);

        // Passenger name
        $pdf->SetFont('helvetica', 'B', 9);
        $pdf->SetTextColor(...$labelColor);
        $pdf->SetXY(12, 68);
        $pdf->Cell(60, 5, 'PASSAGER', 0, 0, 'L');
        $pdf->SetFont('helvetica', 'B', 12);
        $pdf->SetTextColor(...$valueColor);
        $pdf->SetXY(12, 73);
        $pdf->Cell(100, 6, strtoupper($booking->getCustomerName()), 0, 0, 'L');

        // Status badge — draw a filled rectangle with plain text (no emoji)
        $statusColors = [
            'confirmed' => [74, 222, 128],
            'pending'   => [251, 191, 36],
            'cancelled' => [248, 113, 113],
            'completed' => [99, 102, 241],
        ];
        $badgeColor = $statusColors[$booking->getStatus()] ?? [74, 222, 128];

        $pdf->SetFillColor(...$badgeColor);
        $pdf->SetTextColor(15, 23, 42);
        $pdf->SetFont('helvetica', 'B', 9);
        $pdf->RoundedRect(148, 67, 50, 10, 3, '1111', 'F');
        $pdf->SetXY(148, 69.5);
        // Plain text status, no emoji/unicode
        $statusLabel = strtoupper($booking->getStatusLabel());
        $pdf->Cell(50, 6, '[ ' . $statusLabel . ' ]', 0, 0, 'C');

        // Footer
        $pdf->SetFont('helvetica', 'I', 7);
        $pdf->SetTextColor(...$labelColor);
        $pdf->SetXY(12, 89);
        $pdf->Cell(186, 5,
            'Presentez-vous 30 min avant le depart avec une piece d\'identite valide - TRAVA - contact@trava.com',
            0, 0, 'C');

        return $pdf->Output('ticket.pdf', 'S');
    }

    private function ticketInfoBlock(
        \TCPDF $pdf,
        float $x,
        float $y,
        string $label,
        string $value,
        array $labelColor,
        array $valueColor,
        int $valueFontSize = 13
    ): void {
        $pdf->SetFont('helvetica', 'B', 8);
        $pdf->SetTextColor(...$labelColor);
        $pdf->SetXY($x, $y);
        $pdf->Cell(38, 5, $label, 0, 0, 'L');

        $pdf->SetFont('helvetica', 'B', $valueFontSize);
        $pdf->SetTextColor(...$valueColor);
        $pdf->SetXY($x, $y + 6);
        $pdf->Cell(38, 7, $value, 0, 0, 'L');
    }
}