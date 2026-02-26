<?php

namespace App\Command;

use App\Entity\User;
use App\Repository\UserRepository;
use Doctrine\ORM\EntityManagerInterface;
use Symfony\Component\Console\Attribute\AsCommand;
use Symfony\Component\Console\Command\Command;
use Symfony\Component\Console\Input\InputArgument;
use Symfony\Component\Console\Input\InputInterface;
use Symfony\Component\Console\Input\InputOption;
use Symfony\Component\Console\Output\OutputInterface;
use Symfony\Component\Console\Style\SymfonyStyle;
use Symfony\Component\PasswordHasher\Hasher\UserPasswordHasherInterface;

#[AsCommand(
    name: 'app:create-admin',
    description: 'Crée un utilisateur administrateur ou promeut un utilisateur existant par email.',
)]
class CreateAdminCommand extends Command
{
    public function __construct(
        private UserRepository $userRepository,
        private EntityManagerInterface $entityManager,
        private UserPasswordHasherInterface $passwordHasher,
    ) {
        parent::__construct();
    }

    protected function configure(): void
    {
        $this
            ->addArgument('email', InputArgument::REQUIRED, 'Email de l\'utilisateur (existant ou nouveau)')
            ->addOption('password', 'p', InputOption::VALUE_OPTIONAL, 'Mot de passe (obligatoire si nouvel utilisateur)')
            ->addOption('nom', null, InputOption::VALUE_OPTIONAL, 'Nom (pour nouvel utilisateur)', 'Admin')
            ->addOption('prenom', null, InputOption::VALUE_OPTIONAL, 'Prénom (pour nouvel utilisateur)', 'Admin');
    }

    protected function execute(InputInterface $input, OutputInterface $output): int
    {
        $io = new SymfonyStyle($input, $output);
        $email = $input->getArgument('email');

        $user = $this->userRepository->findOneBy(['email' => $email]);

        if ($user) {
            if (\in_array('ROLE_ADMIN', $user->getRoles(), true)) {
                $io->success("L'utilisateur {$email} est déjà administrateur.");
                return Command::SUCCESS;
            }
            $user->setRoles(['ROLE_ADMIN']);
            $this->entityManager->flush();
            $io->success("L'utilisateur {$email} a été promu administrateur.");
            return Command::SUCCESS;
        }

        $password = $input->getOption('password');
        if (!$password || $password === '') {
            $io->error('Aucun utilisateur trouvé avec cet email. Indiquez un mot de passe pour créer un nouvel admin : php bin/console app:create-admin email@example.com --password=VotreMotDePasse');
            return Command::FAILURE;
        }

        $user = new User();
        $user->setEmail($email);
        $user->setNom($input->getOption('nom'));
        $user->setPrenom($input->getOption('prenom'));
        $user->setPassword($this->passwordHasher->hashPassword($user, $password));
        $user->setRoles(['ROLE_ADMIN']);

        $this->entityManager->persist($user);
        $this->entityManager->flush();

        $io->success("Administrateur créé : {$email}. Vous pouvez vous connecter avec cet email et le mot de passe fourni.");

        return Command::SUCCESS;
    }
}
