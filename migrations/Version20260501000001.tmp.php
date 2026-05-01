<?php

declare(strict_types=1);

namespace DoctrineMigrations;

use Doctrine\DBAL\Schema\Schema;
use Doctrine\Migrations\AbstractMigration;

/**
 * Auto-generated Migration: Please modify to your needs!
 */
final class Version20260501000001 extends AbstractMigration
{
    public function getDescription(): string
    {
        return 'Rename User entity properties from French to English: nom -> lastName, prenom -> firstName';
    }

    public function up(Schema $schema): void
    {
        // Rename columns from French to English
        $this->addSql('ALTER TABLE `user` CHANGE `nom` `last_name` VARCHAR(50) NOT NULL');
        $this->addSql('ALTER TABLE `user` CHANGE `prenom` `first_name` VARCHAR(50) NOT NULL');
    }

    public function down(Schema $schema): void
    {
        // Rename columns back to French
        $this->addSql('ALTER TABLE `user` CHANGE `last_name` `nom` VARCHAR(50) NOT NULL');
        $this->addSql('ALTER TABLE `user` CHANGE `first_name` `prenom` VARCHAR(50) NOT NULL');
    }
}
