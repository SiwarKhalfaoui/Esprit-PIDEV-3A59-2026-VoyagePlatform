<?php

namespace App\Controller;

use App\Entity\User;
use App\Form\ForgotPasswordFormType;
use App\Form\ResetPasswordFormType;
use App\Repository\UserRepository;
use Doctrine\ORM\EntityManagerInterface;
use Symfony\Bridge\Twig\Mime\TemplatedEmail;
use Symfony\Bundle\FrameworkBundle\Controller\AbstractController;
use Symfony\Component\HttpFoundation\Request;
use Symfony\Component\HttpFoundation\Response;
use Symfony\Component\Mailer\MailerInterface;
use Symfony\Component\Mime\Address;
use Symfony\Component\PasswordHasher\Hasher\UserPasswordHasherInterface;
use Symfony\Component\Routing\Attribute\Route;
use Psr\Log\LoggerInterface;

class ForgotPasswordController extends AbstractController
{
    private const RESET_TOKEN_TTL = 3600; // 1 heure

    #[Route('/forgot-password', name: 'app_forgot_password', methods: ['GET', 'POST'])]
    public function request(
        Request $request,
        UserRepository $userRepository,
        EntityManagerInterface $entityManager,
        MailerInterface $mailer,
        LoggerInterface $logger
    ): Response {
        $form = $this->createForm(ForgotPasswordFormType::class);
        $form->handleRequest($request);

        if ($form->isSubmitted() && $form->isValid()) {
            $email = $form->get('email')->getData();
            $user = $userRepository->findOneBy(['email' => $email]);

            if ($user instanceof User) {
                $token = bin2hex(random_bytes(32));
                $user->setResetToken($token);
                $user->setResetTokenExpiresAt(new \DateTimeImmutable('+' . self::RESET_TOKEN_TTL . ' seconds'));
                $entityManager->flush();

                $fromEmail = $this->getParameter('mailer_from');
                $fromAddress = new Address($fromEmail, 'VoyagePlatform');

                $displayName = trim(($user->getPrenom() ?? '') . ' ' . ($user->getNom() ?? '')) ?: $user->getEmail();
                $emailMessage = (new TemplatedEmail())
                    ->from($fromAddress)
                    ->to(new Address($user->getEmail(), $displayName))
                    ->subject('Réinitialisation de votre mot de passe')
                    ->htmlTemplate('security/reset_password_email.html.twig')
                    ->context([
                        'user' => $user,
                        'resetUrl' => $this->generateUrl('app_reset_password', ['token' => $token], \Symfony\Component\Routing\Generator\UrlGeneratorInterface::ABSOLUTE_URL),
                        'expiresAt' => $user->getResetTokenExpiresAt(),
                    ]);

                try {
                    set_time_limit(60); // laisse plus de temps pour la connexion SMTP (évite timeout 30s)
                    $mailer->send($emailMessage);
                    $logger->info('Email mot de passe oublié envoyé', ['to' => $user->getEmail()]);
                } catch (\Throwable $e) {
                    $logger->error('Erreur envoi email mot de passe oublié', ['error' => $e->getMessage(), 'to' => $user->getEmail()]);
                    $this->addFlash('error', 'L\'envoi du email a échoué. Réessayez ou contactez le support.');
                    return $this->redirectToRoute('app_forgot_password');
                }
            }

            $this->addFlash('success', 'Si un compte existe pour cet email, vous recevrez un lien pour réinitialiser votre mot de passe.');
            return $this->redirectToRoute('app_login');
        }

        return $this->render('security/forgot_password.html.twig', [
            'form' => $form,
        ]);
    }

    #[Route('/reset-password/{token}', name: 'app_reset_password', methods: ['GET', 'POST'])]
    public function reset(
        string $token,
        Request $request,
        UserRepository $userRepository,
        EntityManagerInterface $entityManager,
        UserPasswordHasherInterface $passwordHasher
    ): Response {
        $user = $userRepository->findOneBy(['resetToken' => $token]);

        if (!$user instanceof User || !$user->isResetTokenValid()) {
            $this->addFlash('error', 'Lien invalide ou expiré.');
            return $this->redirectToRoute('app_forgot_password');
        }

        $form = $this->createForm(ResetPasswordFormType::class);
        $form->handleRequest($request);

        if ($form->isSubmitted() && $form->isValid()) {
            $user->setPassword($passwordHasher->hashPassword($user, $form->get('plainPassword')->getData()));
            $user->setResetToken(null);
            $user->setResetTokenExpiresAt(null);
            $entityManager->flush();

            $this->addFlash('success', 'Votre mot de passe a été réinitialisé. Connectez-vous.');
            return $this->redirectToRoute('app_login');
        }

        return $this->render('security/reset_password.html.twig', [
            'form' => $form,
        ]);
    }
}
