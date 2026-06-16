<?php

namespace App\Command;

use Symfony\Component\Console\Attribute\AsCommand;
use Symfony\Component\Console\Command\Command;
use Symfony\Component\Console\Input\InputInterface;
use Symfony\Component\Console\Input\InputOption;
use Symfony\Component\Console\Output\OutputInterface;
use Symfony\Component\Console\Style\SymfonyStyle;
use Symfony\Component\Mailer\MailerInterface;
use Symfony\Component\Mime\Address;
use Symfony\Component\Mime\Email;

#[AsCommand(
    name: 'app:test-mail',
    description: 'Teste l\'envoi d\'un email (Mailtrap / SMTP)',
)]
class TestMailCommand extends Command
{
    public function __construct(
        private MailerInterface $mailer,
        private string $mailerDsn,
        private string $mailerFrom,
    ) {
        parent::__construct();
    }

    protected function configure(): void
    {
        $this->addOption('to', 't', InputOption::VALUE_OPTIONAL, 'Email destinataire (défaut: MAILER_FROM)', null);
    }

    protected function execute(InputInterface $input, OutputInterface $output): int
    {
        $io = new SymfonyStyle($input, $output);
        $to = $input->getOption('to') ?? $this->mailerFrom;

        $io->title('Test envoi email');
        $io->table(
            ['Variable', 'Valeur'],
            [
                ['MAILER_DSN', $this->maskDsn($this->mailerDsn)],
                ['MAILER_FROM', $this->mailerFrom],
                ['Destinataire test', $to],
            ]
        );

        if ($this->mailerDsn === '' || str_contains($this->mailerDsn, 'MAILER_DSN')) {
            $io->error('MAILER_DSN est vide ou non défini. Vérifiez votre fichier .env ou .env.local.');
            $io->note('Mailtrap : Email Testing → Sandboxes → votre inbox → Integration → SMTP → copiez le DSN.');
            return Command::FAILURE;
        }

        $email = (new Email())
            ->from(new Address($this->mailerFrom, 'VoyagePlatform Test'))
            ->to($to)
            ->subject('[Test] Mailtrap / Symfony Mailer')
            ->text('Ceci est un email de test. Si vous le recevez, la configuration Mailtrap est correcte.');

        try {
            set_time_limit(60);
            $this->mailer->send($email);
            $io->success('Email envoyé avec succès. Vérifiez votre boîte Mailtrap (inbox correspondant au DSN).');
            return Command::SUCCESS;
        } catch (\Throwable $e) {
            $io->error('Erreur lors de l\'envoi : ' . $e->getMessage());
            $io->section('Détails');
            $io->text($e->getFile() . ':' . $e->getLine());
            $io->text($e->getTraceAsString());
            $io->note('Vérifiez : 1) Identifiants SMTP dans Mailtrap (Integration). 2) Port 2525 ou 587. 3) Pas de pare-feu bloquant.');
            return Command::FAILURE;
        }
    }

    private function maskDsn(string $dsn): string
    {
        if (strlen($dsn) < 20) {
            return $dsn ? '(défini)' : '(vide)';
        }
        return preg_replace_callback('#://([^:]+):([^@]+)@#', fn ($m) => '://' . substr($m[1], 0, 4) . '***:' . substr($m[2], 0, 2) . '***@', $dsn) ?: $dsn;
    }
}
