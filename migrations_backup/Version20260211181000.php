<?php

declare(strict_types=1);

namespace DoctrineMigrations;

use Doctrine\DBAL\Schema\Schema;
use Doctrine\Migrations\AbstractMigration;

final class Version20260211181000 extends AbstractMigration
{
    public function getDescription(): string
    {
        return 'Add transport and transport_schedule tables';
    }

    public function up(Schema $schema): void
    {
        $this->addSql('CREATE TABLE transport (id INT AUTO_INCREMENT NOT NULL, type VARCHAR(50) NOT NULL, company_name VARCHAR(255) NOT NULL, departure_city VARCHAR(100) NOT NULL, arrival_city VARCHAR(100) NOT NULL, price NUMERIC(10, 2) NOT NULL, duration_minutes INT DEFAULT NULL, available_seats INT NOT NULL, description LONGTEXT DEFAULT NULL, image_url VARCHAR(500) DEFAULT NULL, image_name VARCHAR(255) DEFAULT NULL, image_size INT DEFAULT NULL, updated_at DATETIME DEFAULT NULL COMMENT \'(DC2Type:datetime_immutable)\', created_at DATETIME NOT NULL COMMENT \'(DC2Type:datetime_immutable)\', PRIMARY KEY(id)) DEFAULT CHARACTER SET utf8mb4 COLLATE `utf8mb4_unicode_ci` ENGINE = InnoDB');
        $this->addSql('CREATE TABLE transport_schedule (id INT AUTO_INCREMENT NOT NULL, transport_id INT NOT NULL, departure_date DATE NOT NULL, departure_time DATETIME NOT NULL, arrival_time DATETIME NOT NULL, available_seats INT NOT NULL, status VARCHAR(50) NOT NULL, INDEX IDX_TS_TRANSPORT (transport_id), PRIMARY KEY(id)) DEFAULT CHARACTER SET utf8mb4 COLLATE `utf8mb4_unicode_ci` ENGINE = InnoDB');
        $this->addSql('ALTER TABLE transport_schedule ADD CONSTRAINT FK_TS_TRANSPORT FOREIGN KEY (transport_id) REFERENCES transport (id) ON DELETE CASCADE');
    }

    public function down(Schema $schema): void
    {
        $this->addSql('ALTER TABLE transport_schedule DROP FOREIGN KEY FK_TS_TRANSPORT');
        $this->addSql('DROP TABLE transport');
        $this->addSql('DROP TABLE transport_schedule');
    }
}
