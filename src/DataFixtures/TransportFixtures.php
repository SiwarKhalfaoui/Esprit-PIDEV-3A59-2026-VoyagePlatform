<?php

namespace App\DataFixtures;

use App\Entity\Transport;
use App\Entity\TransportSchedule;
use Doctrine\Bundle\FixturesBundle\Fixture;
use Doctrine\Persistence\ObjectManager;

class TransportFixtures extends Fixture
{
    public function load(ObjectManager $manager): void
    {
        // Transport 1 : Avion Paris-Tunis
        $transport1 = new Transport();
        $transport1->setType('plane');
        $transport1->setCompanyName('Air France');
        $transport1->setDepartureCity('Paris');
        $transport1->setArrivalCity('Tunis');
        $transport1->setPrice('250.00');
        $transport1->setDurationMinutes(150);
        $transport1->setAvailableSeats(180);
        $transport1->setDescription('Vol direct Paris-Tunis avec Air France. Repas inclus et divertissements à bord.');
        $transport1->setImageUrl('https://images.unsplash.com/photo-1436491865332-7a61a109cc05?w=500');
        $manager->persist($transport1);

        $schedule1 = new TransportSchedule();
        $schedule1->setTransport($transport1);
        $schedule1->setDepartureDate(new \DateTime('2026-02-15'));
        $schedule1->setDepartureTime(new \DateTime('2026-02-15 08:00'));
        $schedule1->setArrivalTime(new \DateTime('2026-02-15 10:30'));
        $schedule1->setAvailableSeats(180);
        $schedule1->setStatus('scheduled');
        $manager->persist($schedule1);

        // Transport 2 : Avion Tunis-Paris
        $transport2 = new Transport();
        $transport2->setType('plane');
        $transport2->setCompanyName('Tunisair');
        $transport2->setDepartureCity('Tunis');
        $transport2->setArrivalCity('Paris');
        $transport2->setPrice('220.00');
        $transport2->setDurationMinutes(140);
        $transport2->setAvailableSeats(150);
        $transport2->setDescription('Vol régulier Tunis-Paris avec Tunisair. Service de qualité.');
        $transport2->setImageUrl('https://images.unsplash.com/photo-1464037866556-6812c9d1c72e?w=500');
        $manager->persist($transport2);

        $schedule2 = new TransportSchedule();
        $schedule2->setTransport($transport2);
        $schedule2->setDepartureDate(new \DateTime('2026-02-16'));
        $schedule2->setDepartureTime(new \DateTime('2026-02-16 14:00'));
        $schedule2->setArrivalTime(new \DateTime('2026-02-16 16:20'));
        $schedule2->setAvailableSeats(150);
        $schedule2->setStatus('scheduled');
        $manager->persist($schedule2);

        // Transport 3 : Train Paris-Lyon
        $transport3 = new Transport();
        $transport3->setType('train');
        $transport3->setCompanyName('SNCF');
        $transport3->setDepartureCity('Paris');
        $transport3->setArrivalCity('Lyon');
        $transport3->setPrice('85.00');
        $transport3->setDurationMinutes(120);
        $transport3->setAvailableSeats(400);
        $transport3->setDescription('TGV direct Paris-Lyon. Wifi gratuit à bord et prises électriques.');
        $transport3->setImageUrl('https://images.unsplash.com/photo-1474487548417-781cb71495f3?w=500');
        $manager->persist($transport3);

        $schedule3 = new TransportSchedule();
        $schedule3->setTransport($transport3);
        $schedule3->setDepartureDate(new \DateTime('2026-02-20'));
        $schedule3->setDepartureTime(new \DateTime('2026-02-20 07:00'));
        $schedule3->setArrivalTime(new \DateTime('2026-02-20 09:00'));
        $schedule3->setAvailableSeats(400);
        $schedule3->setStatus('scheduled');
        $manager->persist($schedule3);

        // Transport 4 : Bus Paris-Bruxelles
        $transport4 = new Transport();
        $transport4->setType('bus');
        $transport4->setCompanyName('FlixBus');
        $transport4->setDepartureCity('Paris');
        $transport4->setArrivalCity('Bruxelles');
        $transport4->setPrice('25.00');
        $transport4->setDurationMinutes(240);
        $transport4->setAvailableSeats(50);
        $transport4->setDescription('Bus confortable Paris-Bruxelles. Prises électriques et Wifi gratuit.');
        $transport4->setImageUrl('https://images.unsplash.com/photo-1570125909232-eb263c188f7e?w=500');
        $manager->persist($transport4);

        // Transport 5 : Bus Lyon-Marseille
        $transport5 = new Transport();
        $transport5->setType('bus');
        $transport5->setCompanyName('Eurolines');
        $transport5->setDepartureCity('Lyon');
        $transport5->setArrivalCity('Marseille');
        $transport5->setPrice('15.00');
        $transport5->setDurationMinutes(180);
        $transport5->setAvailableSeats(45);
        $transport5->setDescription('Liaison économique Lyon-Marseille. Départs fréquents.');
        $transport5->setImageUrl('https://images.unsplash.com/photo-1544620347-c4fd4a3d5957?w=500');
        $manager->persist($transport5);

        // Transport 6 : Ferry Marseille-Ajaccio
        $transport6 = new Transport();
        $transport6->setType('ferry');
        $transport6->setCompanyName('Corsica Ferries');
        $transport6->setDepartureCity('Marseille');
        $transport6->setArrivalCity('Ajaccio');
        $transport6->setPrice('120.00');
        $transport6->setDurationMinutes(660);
        $transport6->setAvailableSeats(300);
        $transport6->setDescription('Traversée Marseille-Ajaccio. Cabines disponibles, restaurant à bord.');
        $transport6->setImageUrl('https://images.unsplash.com/photo-1580411288063-e0c5e00f4b66?w=500');
        $manager->persist($transport6);

        // Transport 7 : Location de voiture
        $transport7 = new Transport();
        $transport7->setType('car_rental');
        $transport7->setCompanyName('Hertz');
        $transport7->setDepartureCity('Paris Aéroport CDG');
        $transport7->setArrivalCity('Paris Aéroport CDG');
        $transport7->setPrice('45.00');
        $transport7->setDurationMinutes(1440);
        $transport7->setAvailableSeats(5);
        $transport7->setDescription('Location de voiture économique. Kilométrage illimité, assurance incluse.');
        $transport7->setImageUrl('https://images.unsplash.com/photo-1549317661-bd32c8ce0db2?w=500');
        $manager->persist($transport7);

        $manager->flush();
    }
}