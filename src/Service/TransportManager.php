<?php

namespace App\Service;

use App\Entity\Transport;
use App\Entity\TransportSchedule;

/**
 * Service métier pour la validation des règles du module Transport.
 * Ce service est pur (pas de dépendances Doctrine) pour faciliter les tests unitaires.
 */
class TransportManager
{
    /** Types de transport autorisés */
    private const VALID_TYPES = ['plane', 'train', 'bus', 'ferry', 'car_rental'];

    /** Prix minimum en euros */
    private const PRICE_MIN = 0;

    /** Prix maximum en euros */
    private const PRICE_MAX = 10000;

    /** Capacité minimum de sièges */
    private const SEATS_MIN = 1;

    /** Capacité maximum de sièges */
    private const SEATS_MAX = 500;

    /**
     * Valide un objet Transport selon les règles métier.
     *
     * @throws \InvalidArgumentException si une règle métier est violée
     */
    public function validateTransport(Transport $transport): bool
    {
        // Règle 1 : Le type est obligatoire et doit être valide
        if (empty($transport->getType()) || !in_array($transport->getType(), self::VALID_TYPES, true)) {
            throw new \InvalidArgumentException(
                'Type de transport invalide. Types acceptés : ' . implode(', ', self::VALID_TYPES)
            );
        }

        // Règle 2 : Le nom de la compagnie doit avoir au moins 2 caractères
        if (empty($transport->getCompanyName()) || strlen(trim($transport->getCompanyName())) < 2) {
            throw new \InvalidArgumentException(
                'Le nom de la compagnie doit contenir au moins 2 caractères.'
            );
        }

        // Règle 3 : Le prix doit être strictement positif
        $price = floatval($transport->getPrice());
        if ($price <= self::PRICE_MIN) {
            throw new \InvalidArgumentException(
                'Le prix doit être strictement supérieur à 0 €.'
            );
        }

        // Règle 4 : Le prix ne doit pas dépasser 10 000 €
        if ($price > self::PRICE_MAX) {
            throw new \InvalidArgumentException(
                'Le prix ne peut pas dépasser ' . self::PRICE_MAX . ' €.'
            );
        }

        // Règle 5 : Le nombre de sièges doit être entre 1 et 500
        $seats = $transport->getAvailableSeats();
        if ($seats === null || $seats < self::SEATS_MIN || $seats > self::SEATS_MAX) {
            throw new \InvalidArgumentException(
                'Le nombre de sièges doit être compris entre ' . self::SEATS_MIN . ' et ' . self::SEATS_MAX . '.'
            );
        }

        // Règle 6 : La ville de départ et d'arrivée ne peuvent pas être identiques
        if (
            !empty($transport->getDepartureCity()) &&
            !empty($transport->getArrivalCity()) &&
            strtolower(trim($transport->getDepartureCity())) === strtolower(trim($transport->getArrivalCity()))
        ) {
            throw new \InvalidArgumentException(
                'La ville de départ et la ville d\'arrivée ne peuvent pas être identiques.'
            );
        }

        return true;
    }

    /**
     * Valide un objet TransportSchedule selon les règles métier.
     *
     * @throws \InvalidArgumentException si une règle métier est violée
     */
    public function validateSchedule(TransportSchedule $schedule): bool
    {
        // Règle 7 : L'heure d'arrivée doit être après l'heure de départ
        if ($schedule->getDepartureTime() && $schedule->getArrivalTime()) {
            if ($schedule->getArrivalTime() <= $schedule->getDepartureTime()) {
                throw new \InvalidArgumentException(
                    'L\'heure d\'arrivée doit être postérieure à l\'heure de départ.'
                );
            }
        }

        // Règle 8 : La date de départ ne peut pas être dans le passé
        if ($schedule->getDepartureDate()) {
            $today = new \DateTime('today');
            if ($schedule->getDepartureDate() < $today) {
                throw new \InvalidArgumentException(
                    'La date de départ ne peut pas être dans le passé.'
                );
            }
        }

        return true;
    }

    /**
     * Calcule le prix avec une remise en pourcentage.
     * La remise ne peut être appliquée que si le prix dépasse 100 €.
     *
     * @throws \InvalidArgumentException si la remise est invalide ou le prix trop bas
     */
    public function applyDiscount(Transport $transport, float $discountPercent): float
    {
        $price = floatval($transport->getPrice());

        if ($price <= 100) {
            throw new \InvalidArgumentException(
                'Une remise ne peut être appliquée que si le prix dépasse 100 €.'
            );
        }

        if ($discountPercent < 0 || $discountPercent > 100) {
            throw new \InvalidArgumentException(
                'Le pourcentage de remise doit être compris entre 0 et 100.'
            );
        }

        return round($price * (1 - $discountPercent / 100), 2);
    }
}