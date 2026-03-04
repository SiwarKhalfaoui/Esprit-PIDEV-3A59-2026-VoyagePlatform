<?php

declare(strict_types=1);

namespace DoctrineMigrations;

use Doctrine\DBAL\Schema\Schema;
use Doctrine\Migrations\AbstractMigration;

/**
 * Auto-generated Migration: Please modify to your needs!
 */
final class Version20260211203955 extends AbstractMigration
{
    public function getDescription(): string
    {
        return '';
    }

    public function up(Schema $schema): void
    {
        // this up() migration is auto-generated, please modify it to your needs
        $this->addSql('CREATE TABLE guide (id INT AUTO_INCREMENT NOT NULL, first_name VARCHAR(100) NOT NULL, last_name VARCHAR(100) NOT NULL, bio LONGTEXT NOT NULL, languages VARCHAR(255) NOT NULL, email VARCHAR(150) NOT NULL, phone VARCHAR(30) NOT NULL, created_at DATETIME NOT NULL, PRIMARY KEY (id)) DEFAULT CHARACTER SET utf8mb4');
        $this->addSql('CREATE TABLE guide_experience (id INT AUTO_INCREMENT NOT NULL, title VARCHAR(150) NOT NULL, description LONGTEXT NOT NULL, guide_id INT NOT NULL, INDEX IDX_4CB401AED7ED1D4B (guide_id), PRIMARY KEY (id)) DEFAULT CHARACTER SET utf8mb4');
        $this->addSql('CREATE TABLE tour (id INT AUTO_INCREMENT NOT NULL, title VARCHAR(150) NOT NULL, description LONGTEXT NOT NULL, price NUMERIC(10, 2) NOT NULL, duration VARCHAR(100) NOT NULL, location VARCHAR(150) NOT NULL, created_at DATETIME NOT NULL, is_active TINYINT NOT NULL, guide_id INT NOT NULL, category_id INT NOT NULL, INDEX IDX_6AD1F969D7ED1D4B (guide_id), INDEX IDX_6AD1F96912469DE2 (category_id), PRIMARY KEY (id)) DEFAULT CHARACTER SET utf8mb4');
        $this->addSql('CREATE TABLE tour_booking (id INT AUTO_INCREMENT NOT NULL, booking_date DATETIME NOT NULL, number_of_places INT NOT NULL, status VARCHAR(20) NOT NULL, schedule_id INT NOT NULL, INDEX IDX_A0E6685FA40BC2D5 (schedule_id), PRIMARY KEY (id)) DEFAULT CHARACTER SET utf8mb4');
        $this->addSql('CREATE TABLE tour_category (id INT AUTO_INCREMENT NOT NULL, name VARCHAR(100) NOT NULL, PRIMARY KEY (id)) DEFAULT CHARACTER SET utf8mb4');
        $this->addSql('CREATE TABLE tour_photo (id INT AUTO_INCREMENT NOT NULL, image VARCHAR(255) NOT NULL, caption VARCHAR(255) DEFAULT NULL, tour_id INT DEFAULT NULL, INDEX IDX_2FF8943015ED8D43 (tour_id), PRIMARY KEY (id)) DEFAULT CHARACTER SET utf8mb4');
        $this->addSql('CREATE TABLE tour_schedule (id INT AUTO_INCREMENT NOT NULL, date DATE NOT NULL, start_time TIME NOT NULL, max_places INT NOT NULL, tour_id INT NOT NULL, INDEX IDX_C0C748C815ED8D43 (tour_id), PRIMARY KEY (id)) DEFAULT CHARACTER SET utf8mb4');
        $this->addSql('CREATE TABLE transport (id INT AUTO_INCREMENT NOT NULL, type VARCHAR(50) NOT NULL, company_name VARCHAR(255) NOT NULL, departure_city VARCHAR(100) NOT NULL, arrival_city VARCHAR(100) NOT NULL, price NUMERIC(10, 2) NOT NULL, duration_minutes INT DEFAULT NULL, available_seats INT NOT NULL, description LONGTEXT DEFAULT NULL, image_url VARCHAR(500) DEFAULT NULL, image_name VARCHAR(255) DEFAULT NULL, image_size INT DEFAULT NULL, updated_at DATETIME DEFAULT NULL, created_at DATETIME NOT NULL, PRIMARY KEY (id)) DEFAULT CHARACTER SET utf8mb4');
        $this->addSql('CREATE TABLE transport_schedule (id INT AUTO_INCREMENT NOT NULL, departure_date DATE NOT NULL, departure_time DATETIME NOT NULL, arrival_time DATETIME NOT NULL, available_seats INT NOT NULL, status VARCHAR(50) NOT NULL, transport_id INT NOT NULL, INDEX IDX_901604B19909C13F (transport_id), PRIMARY KEY (id)) DEFAULT CHARACTER SET utf8mb4');
        $this->addSql('CREATE TABLE messenger_messages (id BIGINT AUTO_INCREMENT NOT NULL, body LONGTEXT NOT NULL, headers LONGTEXT NOT NULL, queue_name VARCHAR(190) NOT NULL, created_at DATETIME NOT NULL, available_at DATETIME NOT NULL, delivered_at DATETIME DEFAULT NULL, INDEX IDX_75EA56E0FB7336F0E3BD61CE16BA31DBBF396750 (queue_name, available_at, delivered_at, id), PRIMARY KEY (id)) DEFAULT CHARACTER SET utf8mb4');
        $this->addSql('ALTER TABLE guide_experience ADD CONSTRAINT FK_4CB401AED7ED1D4B FOREIGN KEY (guide_id) REFERENCES guide (id)');
        $this->addSql('ALTER TABLE tour ADD CONSTRAINT FK_6AD1F969D7ED1D4B FOREIGN KEY (guide_id) REFERENCES guide (id)');
        $this->addSql('ALTER TABLE tour ADD CONSTRAINT FK_6AD1F96912469DE2 FOREIGN KEY (category_id) REFERENCES tour_category (id)');
        $this->addSql('ALTER TABLE tour_booking ADD CONSTRAINT FK_A0E6685FA40BC2D5 FOREIGN KEY (schedule_id) REFERENCES tour_schedule (id)');
        $this->addSql('ALTER TABLE tour_photo ADD CONSTRAINT FK_2FF8943015ED8D43 FOREIGN KEY (tour_id) REFERENCES tour (id)');
        $this->addSql('ALTER TABLE tour_schedule ADD CONSTRAINT FK_C0C748C815ED8D43 FOREIGN KEY (tour_id) REFERENCES tour (id)');
        $this->addSql('ALTER TABLE transport_schedule ADD CONSTRAINT FK_901604B19909C13F FOREIGN KEY (transport_id) REFERENCES transport (id)');
    }

    public function down(Schema $schema): void
    {
        // this down() migration is auto-generated, please modify it to your needs
        $this->addSql('ALTER TABLE guide_experience DROP FOREIGN KEY FK_4CB401AED7ED1D4B');
        $this->addSql('ALTER TABLE tour DROP FOREIGN KEY FK_6AD1F969D7ED1D4B');
        $this->addSql('ALTER TABLE tour DROP FOREIGN KEY FK_6AD1F96912469DE2');
        $this->addSql('ALTER TABLE tour_booking DROP FOREIGN KEY FK_A0E6685FA40BC2D5');
        $this->addSql('ALTER TABLE tour_photo DROP FOREIGN KEY FK_2FF8943015ED8D43');
        $this->addSql('ALTER TABLE tour_schedule DROP FOREIGN KEY FK_C0C748C815ED8D43');
        $this->addSql('ALTER TABLE transport_schedule DROP FOREIGN KEY FK_901604B19909C13F');
        $this->addSql('DROP TABLE guide');
        $this->addSql('DROP TABLE guide_experience');
        $this->addSql('DROP TABLE tour');
        $this->addSql('DROP TABLE tour_booking');
        $this->addSql('DROP TABLE tour_category');
        $this->addSql('DROP TABLE tour_photo');
        $this->addSql('DROP TABLE tour_schedule');
        $this->addSql('DROP TABLE transport');
        $this->addSql('DROP TABLE transport_schedule');
        $this->addSql('DROP TABLE messenger_messages');
    }
}
