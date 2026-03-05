<?php

namespace App\Tests\Service;

use App\Entity\Transport;
use App\Entity\TransportSchedule;
use App\Service\TransportManager;
use PHPUnit\Framework\TestCase;

/**
 * Tests unitaires pour le service TransportManager.
 * Valide les règles métier du module Gestion Transport.
 *
 * Exécution : php bin/phpunit tests/Service/TransportManagerTest.php
 */
class TransportManagerTest extends TestCase
{
    private TransportManager $manager;

    /**
     * Appelé avant chaque test — instancie le service.
     */
    protected function setUp(): void
    {
        $this->manager = new TransportManager();
    }

    // =========================================================
    // Helpers : crée des objets valides pour éviter la répétition
    // =========================================================

    private function makeValidTransport(): Transport
    {
        $transport = new Transport();
        $transport->setType('bus');
        $transport->setCompanyName('Transtu Express');
        $transport->setDepartureCity('Tunis');
        $transport->setArrivalCity('Sousse');
        $transport->setPrice('150.00');
        $transport->setAvailableSeats(50);
        return $transport;
    }

    private function makeValidSchedule(): TransportSchedule
    {
        $schedule = new TransportSchedule();
        $schedule->setDepartureTime(new \DateTime('tomorrow 08:00'));
        $schedule->setArrivalTime(new \DateTime('tomorrow 10:00'));
        $schedule->setDepartureDate(new \DateTime('tomorrow'));
        $schedule->setAvailableSeats(50);
        $schedule->setStatus('scheduled');
        return $schedule;
    }

    // =========================================================
    // TEST 1 — Un transport valide doit passer la validation
    // =========================================================

    public function testValidTransportPassesValidation(): void
    {
        $transport = $this->makeValidTransport();
        $result = $this->manager->validateTransport($transport);
        $this->assertTrue($result);
    }

    // =========================================================
    // TEST 2 — Un type de transport invalide doit être rejeté
    // =========================================================

    public function testInvalidTypeThrowsException(): void
    {
        $this->expectException(\InvalidArgumentException::class);
        $this->expectExceptionMessageMatches('/Type de transport invalide/');

        $transport = $this->makeValidTransport();
        $transport->setType('helicopter'); // pas dans la liste autorisée

        $this->manager->validateTransport($transport);
    }

    // =========================================================
    // TEST 3 — Un prix négatif ou nul doit être rejeté
    // =========================================================

    public function testNegativePriceThrowsException(): void
    {
        $this->expectException(\InvalidArgumentException::class);
        $this->expectExceptionMessageMatches('/prix doit être strictement supérieur à 0/');

        $transport = $this->makeValidTransport();
        $transport->setPrice('-50.00');

        $this->manager->validateTransport($transport);
    }

    // =========================================================
    // TEST 4 — Un prix supérieur à 10 000 € doit être rejeté
    // =========================================================

    public function testPriceExceedingMaxThrowsException(): void
    {
        $this->expectException(\InvalidArgumentException::class);
        $this->expectExceptionMessageMatches('/ne peut pas dépasser/');

        $transport = $this->makeValidTransport();
        $transport->setPrice('15000.00');

        $this->manager->validateTransport($transport);
    }

    // =========================================================
    // TEST 5 — Départ et arrivée identiques doivent être rejetés
    // =========================================================

    public function testSameDepartureAndArrivalCityThrowsException(): void
    {
        $this->expectException(\InvalidArgumentException::class);
        $this->expectExceptionMessageMatches('/identiques/');

        $transport = $this->makeValidTransport();
        $transport->setDepartureCity('Tunis');
        $transport->setArrivalCity('Tunis'); // même ville

        $this->manager->validateTransport($transport);
    }

    // =========================================================
    // TEST 6 — Un nombre de sièges à 0 doit être rejeté
    // =========================================================

    public function testZeroSeatsThrowsException(): void
    {
        $this->expectException(\InvalidArgumentException::class);
        $this->expectExceptionMessageMatches('/sièges doit être compris entre/');

        $transport = $this->makeValidTransport();
        $transport->setAvailableSeats(0);

        $this->manager->validateTransport($transport);
    }

    // =========================================================
    // TEST 7 — Un horaire avec arrivée avant départ doit être rejeté
    // =========================================================

    public function testArrivalBeforeDepartureThrowsException(): void
    {
        $this->expectException(\InvalidArgumentException::class);
        $this->expectExceptionMessageMatches('/heure d\'arrivée doit être postérieure/');

        $schedule = $this->makeValidSchedule();
        $schedule->setDepartureTime(new \DateTime('tomorrow 10:00'));
        $schedule->setArrivalTime(new \DateTime('tomorrow 08:00')); // arrivée AVANT départ

        $this->manager->validateSchedule($schedule);
    }

    // =========================================================
    // TEST 8 — Une date de départ dans le passé doit être rejetée
    // =========================================================

    public function testPastDepartureDateThrowsException(): void
    {
        $this->expectException(\InvalidArgumentException::class);
        $this->expectExceptionMessageMatches('/ne peut pas être dans le passé/');

        $schedule = $this->makeValidSchedule();
        $schedule->setDepartureDate(new \DateTime('2020-01-01')); // date passée

        $this->manager->validateSchedule($schedule);
    }

    // =========================================================
    // TEST 9 — La remise ne s'applique pas si le prix ≤ 100 €
    // =========================================================

    public function testDiscountNotApplicableOnLowPriceThrowsException(): void
    {
        $this->expectException(\InvalidArgumentException::class);
        $this->expectExceptionMessageMatches('/remise ne peut être appliquée/');

        $transport = $this->makeValidTransport();
        $transport->setPrice('80.00'); // prix trop bas pour une remise

        $this->manager->applyDiscount($transport, 10);
    }

    // =========================================================
    // TEST 10 — La remise correcte doit retourner le bon montant
    // =========================================================

    public function testDiscountCalculationIsCorrect(): void
    {
        $transport = $this->makeValidTransport();
        $transport->setPrice('200.00');

        $discountedPrice = $this->manager->applyDiscount($transport, 20); // 20% de remise

        // 200 - 20% = 160
        $this->assertEquals(160.00, $discountedPrice);
    }
}