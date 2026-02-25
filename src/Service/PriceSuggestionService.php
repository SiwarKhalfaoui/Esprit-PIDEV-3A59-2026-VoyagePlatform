<?php

namespace App\Service;

use App\Entity\TransportSchedule;
use App\Repository\BookingRepository;

/**
 * AI-powered dynamic pricing suggestion engine.
 * Uses demand, timing, and route factors to recommend optimal prices.
 */
class PriceSuggestionService
{
    // Demand multipliers per transport type
    private const TYPE_MULTIPLIERS = [
        'plane'      => 1.35,
        'train'      => 1.10,
        'ferry'      => 1.05,
        'bus'        => 0.95,
        'car_rental' => 1.20,
    ];

    public function __construct(private BookingRepository $bookingRepository) {}

    /**
     * Generate a smart price suggestion with reasoning.
     *
     * @return array{
     *     basePrice: float,
     *     suggestedPrice: float,
     *     confidence: string,
     *     factors: array,
     *     recommendation: string,
     *     savingsPercent: float
     * }
     */
    public function suggest(TransportSchedule $schedule): array
    {
        $transport  = $schedule->getTransport();
        $basePrice  = floatval($transport->getPrice());
        $factors    = [];
        $multiplier = 1.0;

        // ── Factor 1: Days until departure (urgency pricing) ──────────────────
        $daysUntil = (int)(new \DateTime())->diff($schedule->getDepartureDate())->days;

        if ($daysUntil <= 2) {
            $urgencyMultiplier = 1.40;
            $factors[] = ['name' => 'Départ imminent (≤ 2 jours)', 'impact' => '+40%', 'type' => 'negative'];
        } elseif ($daysUntil <= 7) {
            $urgencyMultiplier = 1.20;
            $factors[] = ['name' => 'Départ proche (≤ 7 jours)', 'impact' => '+20%', 'type' => 'negative'];
        } elseif ($daysUntil <= 14) {
            $urgencyMultiplier = 1.05;
            $factors[] = ['name' => 'Réservation anticipée (2 semaines)', 'impact' => '+5%', 'type' => 'neutral'];
        } elseif ($daysUntil >= 60) {
            $urgencyMultiplier = 0.85;
            $factors[] = ['name' => 'Réservation très anticipée (60+ jours)', 'impact' => '-15%', 'type' => 'positive'];
        } else {
            $urgencyMultiplier = 0.95;
            $factors[] = ['name' => 'Réservation anticipée', 'impact' => '-5%', 'type' => 'positive'];
        }
        $multiplier *= $urgencyMultiplier;

        // ── Factor 2: Seat availability (scarcity pricing) ───────────────────
        $totalSeats     = $transport->getAvailableSeats();
        $remainingSeats = $schedule->getAvailableSeats();
        $occupancyRate  = $totalSeats > 0 ? ($totalSeats - $remainingSeats) / $totalSeats : 0;

        if ($occupancyRate >= 0.85) {
            $multiplier *= 1.25;
            $factors[] = ['name' => 'Forte demande (85%+ complet)', 'impact' => '+25%', 'type' => 'negative'];
        } elseif ($occupancyRate >= 0.60) {
            $multiplier *= 1.10;
            $factors[] = ['name' => 'Demande modérée (60%+ complet)', 'impact' => '+10%', 'type' => 'neutral'];
        } elseif ($occupancyRate <= 0.20) {
            $multiplier *= 0.90;
            $factors[] = ['name' => 'Nombreuses places disponibles', 'impact' => '-10%', 'type' => 'positive'];
        }

        // ── Factor 3: Transport type premium ─────────────────────────────────
        $typeMultiplier = self::TYPE_MULTIPLIERS[$transport->getType()] ?? 1.0;
        if ($typeMultiplier !== 1.0) {
            $impact = $typeMultiplier > 1.0
                ? '+' . round(($typeMultiplier - 1) * 100) . '%'
                : round(($typeMultiplier - 1) * 100) . '%';
            $factors[] = [
                'name'   => 'Type de transport : ' . $transport->getTypeLabel(),
                'impact' => $impact,
                'type'   => $typeMultiplier > 1.0 ? 'neutral' : 'positive',
            ];
        }
        $multiplier *= $typeMultiplier;

        // ── Factor 4: Day of week (weekend premium) ───────────────────────────
        $dayOfWeek = (int)$schedule->getDepartureDate()->format('N');
        if (in_array($dayOfWeek, [5, 6, 7])) {
            $multiplier *= 1.12;
            $factors[] = ['name' => 'Départ en week-end', 'impact' => '+12%', 'type' => 'negative'];
        }

        // ── Factor 5: Peak hour (07-09h, 17-19h) ─────────────────────────────
        $hour = (int)$schedule->getDepartureTime()->format('H');
        if (($hour >= 7 && $hour <= 9) || ($hour >= 17 && $hour <= 19)) {
            $multiplier *= 1.08;
            $factors[] = ['name' => 'Heure de pointe', 'impact' => '+8%', 'type' => 'negative'];
        }

        // ── Compute final price ────────────────────────────────────────────────
        $suggestedPrice  = round($basePrice * $multiplier, 2);
        $savingsPercent  = $suggestedPrice < $basePrice
            ? round((($basePrice - $suggestedPrice) / $basePrice) * 100, 1)
            : 0;

        // ── Confidence level ──────────────────────────────────────────────────
        $confidence = count($factors) >= 4 ? 'Élevée' : (count($factors) >= 2 ? 'Moyenne' : 'Faible');

        // ── Human-readable recommendation ─────────────────────────────────────
        if ($suggestedPrice > $basePrice * 1.15) {
            $recommendation = 'Prix en hausse — forte demande détectée. Réservez maintenant avant que le prix augmente davantage.';
        } elseif ($suggestedPrice < $basePrice * 0.90) {
            $recommendation = 'Excellente opportunité — prix réduit grâce à votre anticipation. C\'est le bon moment pour réserver !';
        } else {
            $recommendation = 'Prix stable. Ce trajet est proposé à un tarif équilibré.';
        }

        return [
            'basePrice'      => $basePrice,
            'suggestedPrice' => $suggestedPrice,
            'confidence'     => $confidence,
            'factors'        => $factors,
            'recommendation' => $recommendation,
            'savingsPercent' => $savingsPercent,
            'daysUntil'      => $daysUntil,
            'occupancyRate'  => round($occupancyRate * 100),
        ];
    }
}