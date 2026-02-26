<?php

namespace App\Command;

use Mailtrap\Helper\ResponseHelper;
use Mailtrap\MailtrapClient;
use Mailtrap\Mime\MailtrapEmail;
use Symfony\Component\Console\Attribute\AsCommand;
use Symfony\Component\Console\Command\Command;
use Symfony\Component\Console\Input\InputInterface;
use Symfony\Component\Console\Output\OutputInterface;
use Symfony\Component\Console\Style\SymfonyStyle;
use Symfony\Component\Mime\Address;

#[AsCommand(
    name: 'app:send-mail',
    description: 'Envoie un email de test via l\'API Mailtrap.',
)]
final class SendMailCommand extends Command
{
    public function __construct(
        private string $mailtrapApiKey,
        private string $mailtrapInboxId = '',
    ) {
        parent::__construct();
    }

    protected function execute(InputInterface $input, OutputInterface $output): int
    {
        $io = new SymfonyStyle($input, $output);

        if (empty($this->mailtrapApiKey) || $this->mailtrapApiKey === '<YOUR_API_TOKEN>') {
            $io->error('Définissez MAILTRAP_API_TOKEN dans .env.local (voir https://mailtrap.io/api-tokens)');
            return Command::FAILURE;
        }

        $inboxId = $this->mailtrapInboxId !== '' && is_numeric($this->mailtrapInboxId) ? (int) $this->mailtrapInboxId : null;
        $isSandbox = $inboxId !== null;

        $mailtrap = MailtrapClient::initSendingEmails(
            apiKey: $this->mailtrapApiKey,
            isSandbox: $isSandbox,
            inboxId: $inboxId,
        );

        $email = (new MailtrapEmail())
            ->from(new Address('hello@demomailtrap.co', 'Mailtrap Test'))
            ->to(new Address('jemaaessia49@gmail.com'))
            ->subject('You are awesome!')
            ->category('Integration Test')
            ->text('Congrats for sending test email with Mailtrap!');

        try {
            $response = $mailtrap->send($email);
            $data = ResponseHelper::toArray($response);
            $io->success('Email envoyé avec succès.');
            $io->writeln(json_encode($data, \JSON_PRETTY_PRINT | \JSON_UNESCAPED_UNICODE));
            return Command::SUCCESS;
        } catch (\Throwable $e) {
            $io->error('Erreur : ' . $e->getMessage());
            return Command::FAILURE;
        }
    }
}
