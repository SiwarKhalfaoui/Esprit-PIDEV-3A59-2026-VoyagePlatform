<?php

declare(strict_types=1);

namespace DoctrineMigrations;

use Doctrine\DBAL\Schema\Schema;
use Doctrine\Migrations\AbstractMigration;

/**
 * Auto-generated Migration: Please modify to your needs!
 */
final class Version20260211175243 extends AbstractMigration
{
    public function getDescription(): string
    {
        return '';
    }

    public function up(Schema $schema): void
    {
        // this up() migration is auto-generated, please modify it to your needs
        $this->addSql('CREATE TABLE booking (id INT AUTO_INCREMENT NOT NULL, booking_reference VARCHAR(50) NOT NULL, customer_name VARCHAR(255) NOT NULL, customer_email VARCHAR(255) NOT NULL, customer_phone VARCHAR(50) NOT NULL, number_of_passengers INT NOT NULL, total_price NUMERIC(10, 2) NOT NULL, status VARCHAR(50) NOT NULL, special_requests LONGTEXT DEFAULT NULL, created_at DATETIME NOT NULL, updated_at DATETIME DEFAULT NULL, transport_id INT NOT NULL, schedule_id INT NOT NULL, UNIQUE INDEX UNIQ_E00CEDDE3D918210 (booking_reference), INDEX IDX_E00CEDDE9909C13F (transport_id), INDEX IDX_E00CEDDEA40BC2D5 (schedule_id), PRIMARY KEY (id)) DEFAULT CHARACTER SET utf8mb4');
        $this->addSql('CREATE TABLE transport (id INT AUTO_INCREMENT NOT NULL, type VARCHAR(50) NOT NULL, company_name VARCHAR(255) NOT NULL, departure_city VARCHAR(100) NOT NULL, arrival_city VARCHAR(100) NOT NULL, price NUMERIC(10, 2) NOT NULL, duration_minutes INT DEFAULT NULL, available_seats INT NOT NULL, description LONGTEXT DEFAULT NULL, image_url VARCHAR(500) DEFAULT NULL, image_name VARCHAR(255) DEFAULT NULL, image_size INT DEFAULT NULL, updated_at DATETIME DEFAULT NULL, created_at DATETIME NOT NULL, amenities JSON DEFAULT NULL, PRIMARY KEY (id)) DEFAULT CHARACTER SET utf8mb4');
        $this->addSql('CREATE TABLE transport_schedule (id INT AUTO_INCREMENT NOT NULL, departure_date DATE NOT NULL, departure_time DATETIME NOT NULL, arrival_time DATETIME NOT NULL, available_seats INT NOT NULL, status VARCHAR(50) NOT NULL, transport_id INT NOT NULL, INDEX IDX_901604B19909C13F (transport_id), PRIMARY KEY (id)) DEFAULT CHARACTER SET utf8mb4');
        $this->addSql('CREATE TABLE messenger_messages (id BIGINT AUTO_INCREMENT NOT NULL, body LONGTEXT NOT NULL, headers LONGTEXT NOT NULL, queue_name VARCHAR(190) NOT NULL, created_at DATETIME NOT NULL, available_at DATETIME NOT NULL, delivered_at DATETIME DEFAULT NULL, INDEX IDX_75EA56E0FB7336F0E3BD61CE16BA31DBBF396750 (queue_name, available_at, delivered_at, id), PRIMARY KEY (id)) DEFAULT CHARACTER SET utf8mb4');
        $this->addSql('ALTER TABLE booking ADD CONSTRAINT FK_E00CEDDE9909C13F FOREIGN KEY (transport_id) REFERENCES transport (id)');
        $this->addSql('ALTER TABLE booking ADD CONSTRAINT FK_E00CEDDEA40BC2D5 FOREIGN KEY (schedule_id) REFERENCES transport_schedule (id)');
        $this->addSql('ALTER TABLE transport_schedule ADD CONSTRAINT FK_901604B19909C13F FOREIGN KEY (transport_id) REFERENCES transport (id)');
    }

    public function down(Schema $schema): void
    {
        // this down() migration is auto-generated, please modify it to your needs
        $this->addSql('ALTER TABLE booking DROP FOREIGN KEY FK_E00CEDDE9909C13F');
        $this->addSql('ALTER TABLE booking DROP FOREIGN KEY FK_E00CEDDEA40BC2D5');
        $this->addSql('ALTER TABLE transport_schedule DROP FOREIGN KEY FK_901604B19909C13F');
        $this->addSql('DROP TABLE booking');
        $this->addSql('DROP TABLE transport');
        $this->addSql('DROP TABLE transport_schedule');
        $this->addSql('DROP TABLE messenger_messages');
    }
}
