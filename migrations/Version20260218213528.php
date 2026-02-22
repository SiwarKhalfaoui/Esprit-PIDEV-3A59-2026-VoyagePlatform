<?php

declare(strict_types=1);

namespace DoctrineMigrations;

use Doctrine\DBAL\Schema\Schema;
use Doctrine\Migrations\AbstractMigration;

/**
 * Auto-generated Migration: Please modify to your needs!
 */
final class Version20260218213528 extends AbstractMigration
{
    public function getDescription(): string
    {
        return '';
    }

    public function up(Schema $schema): void
    {
        // this up() migration is auto-generated, please modify it to your needs
        $this->addSql('ALTER TABLE tour DROP FOREIGN KEY `FK_6AD1F96912469DE2`');
        $this->addSql('ALTER TABLE tour ADD CONSTRAINT FK_6AD1F96912469DE2 FOREIGN KEY (category_id) REFERENCES tour_category (id) ON DELETE CASCADE');
        $this->addSql('CREATE UNIQUE INDEX UNIQ_6AD1F9692B36786B ON tour (title)');
    }

    public function down(Schema $schema): void
    {
        // this down() migration is auto-generated, please modify it to your needs
        $this->addSql('ALTER TABLE tour DROP FOREIGN KEY FK_6AD1F96912469DE2');
        $this->addSql('DROP INDEX UNIQ_6AD1F9692B36786B ON tour');
        $this->addSql('ALTER TABLE tour ADD CONSTRAINT `FK_6AD1F96912469DE2` FOREIGN KEY (category_id) REFERENCES tour_category (id)');
    }
}
