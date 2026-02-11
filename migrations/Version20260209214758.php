<?php

declare(strict_types=1);

namespace DoctrineMigrations;

use Doctrine\DBAL\Schema\Schema;
use Doctrine\Migrations\AbstractMigration;

/**
 * Auto-generated Migration: Please modify to your needs!
 */
final class Version20260209214758 extends AbstractMigration
{
    public function getDescription(): string
    {
        return '';
    }

    public function up(Schema $schema): void
    {
        // this up() migration is auto-generated, please modify it to your needs
        $this->addSql('CREATE TABLE accommodation (id INT AUTO_INCREMENT NOT NULL, name VARCHAR(255) NOT NULL, type VARCHAR(255) NOT NULL, address VARCHAR(255) NOT NULL, price DOUBLE PRECISION NOT NULL, destination_id INT DEFAULT NULL, INDEX IDX_2D385412816C6140 (destination_id), PRIMARY KEY (id)) DEFAULT CHARACTER SET utf8mb4 COLLATE `utf8mb4_unicode_ci`');
        $this->addSql('CREATE TABLE accommodation_amenity (id INT AUTO_INCREMENT NOT NULL, accommodation_id INT DEFAULT NULL, amenity_id INT NOT NULL, INDEX IDX_E7540D998F3692CD (accommodation_id), INDEX IDX_E7540D999F9F1305 (amenity_id), PRIMARY KEY (id)) DEFAULT CHARACTER SET utf8mb4 COLLATE `utf8mb4_unicode_ci`');
        $this->addSql('CREATE TABLE amenity (id INT AUTO_INCREMENT NOT NULL, name VARCHAR(255) NOT NULL, PRIMARY KEY (id)) DEFAULT CHARACTER SET utf8mb4 COLLATE `utf8mb4_unicode_ci`');
        $this->addSql('CREATE TABLE destination (id INT AUTO_INCREMENT NOT NULL, name VARCHAR(255) NOT NULL, country VARCHAR(255) NOT NULL, description LONGTEXT DEFAULT NULL, createdat DATETIME DEFAULT NULL, PRIMARY KEY (id)) DEFAULT CHARACTER SET utf8mb4 COLLATE `utf8mb4_unicode_ci`');
        $this->addSql('CREATE TABLE room (id INT AUTO_INCREMENT NOT NULL, roomnumber INT NOT NULL, capacity INT NOT NULL, price DOUBLE PRECISION NOT NULL, isavailble TINYINT NOT NULL, accommodation_id INT NOT NULL, INDEX IDX_729F519B8F3692CD (accommodation_id), PRIMARY KEY (id)) DEFAULT CHARACTER SET utf8mb4 COLLATE `utf8mb4_unicode_ci`');
        $this->addSql('CREATE TABLE transport (id INT AUTO_INCREMENT NOT NULL, type VARCHAR(50) NOT NULL, company_name VARCHAR(255) NOT NULL, departure_city VARCHAR(100) NOT NULL, arrival_city VARCHAR(100) NOT NULL, price NUMERIC(10, 2) NOT NULL, duration_minutes INT DEFAULT NULL, available_seats INT NOT NULL, description LONGTEXT DEFAULT NULL, image_url VARCHAR(500) DEFAULT NULL, image_name VARCHAR(255) DEFAULT NULL, image_size INT DEFAULT NULL, updated_at DATETIME DEFAULT NULL, created_at DATETIME NOT NULL, PRIMARY KEY (id)) DEFAULT CHARACTER SET utf8mb4 COLLATE `utf8mb4_unicode_ci`');
        $this->addSql('CREATE TABLE transport_schedule (id INT AUTO_INCREMENT NOT NULL, departure_date DATE NOT NULL, departure_time DATETIME NOT NULL, arrival_time DATETIME NOT NULL, available_seats INT NOT NULL, status VARCHAR(50) NOT NULL, transport_id INT NOT NULL, INDEX IDX_901604B19909C13F (transport_id), PRIMARY KEY (id)) DEFAULT CHARACTER SET utf8mb4 COLLATE `utf8mb4_unicode_ci`');
        $this->addSql('CREATE TABLE messenger_messages (id BIGINT AUTO_INCREMENT NOT NULL, body LONGTEXT NOT NULL, headers LONGTEXT NOT NULL, queue_name VARCHAR(190) NOT NULL, created_at DATETIME NOT NULL, available_at DATETIME NOT NULL, delivered_at DATETIME DEFAULT NULL, INDEX IDX_75EA56E0FB7336F0E3BD61CE16BA31DBBF396750 (queue_name, available_at, delivered_at, id), PRIMARY KEY (id)) DEFAULT CHARACTER SET utf8mb4 COLLATE `utf8mb4_unicode_ci`');
        $this->addSql('ALTER TABLE accommodation ADD CONSTRAINT FK_2D385412816C6140 FOREIGN KEY (destination_id) REFERENCES destination (id)');
        $this->addSql('ALTER TABLE accommodation_amenity ADD CONSTRAINT FK_E7540D998F3692CD FOREIGN KEY (accommodation_id) REFERENCES accommodation (id)');
        $this->addSql('ALTER TABLE accommodation_amenity ADD CONSTRAINT FK_E7540D999F9F1305 FOREIGN KEY (amenity_id) REFERENCES amenity (id)');
        $this->addSql('ALTER TABLE room ADD CONSTRAINT FK_729F519B8F3692CD FOREIGN KEY (accommodation_id) REFERENCES accommodation (id)');
        $this->addSql('ALTER TABLE transport_schedule ADD CONSTRAINT FK_901604B19909C13F FOREIGN KEY (transport_id) REFERENCES transport (id)');
    }

    public function down(Schema $schema): void
    {
        // this down() migration is auto-generated, please modify it to your needs
        $this->addSql('ALTER TABLE accommodation DROP FOREIGN KEY FK_2D385412816C6140');
        $this->addSql('ALTER TABLE accommodation_amenity DROP FOREIGN KEY FK_E7540D998F3692CD');
        $this->addSql('ALTER TABLE accommodation_amenity DROP FOREIGN KEY FK_E7540D999F9F1305');
        $this->addSql('ALTER TABLE room DROP FOREIGN KEY FK_729F519B8F3692CD');
        $this->addSql('ALTER TABLE transport_schedule DROP FOREIGN KEY FK_901604B19909C13F');
        $this->addSql('DROP TABLE accommodation');
        $this->addSql('DROP TABLE accommodation_amenity');
        $this->addSql('DROP TABLE amenity');
        $this->addSql('DROP TABLE destination');
        $this->addSql('DROP TABLE room');
        $this->addSql('DROP TABLE transport');
        $this->addSql('DROP TABLE transport_schedule');
        $this->addSql('DROP TABLE messenger_messages');
    }
}
