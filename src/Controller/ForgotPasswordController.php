<?php

namespace App\Controller;

use App\Entity\User;
use App\Form\ForgotPasswordFormType;
use App\Repository\UserRepository;
use Doctrine\ORM\EntityManagerInterface;
use Symfony\Bridge\Twig\Mime\TemplatedEmail;
use Symfony\Bundle\FrameworkBundle\Controller\AbstractController;
use Symfony\Component\HttpFoundation\Request;
use Symfony\Component\HttpFoundation\Response;
use Symfony\Component\Mailer\MailerInterface;
use Symfony\Component\Mime\Address;
use Symfony\Component\Routing\Attribute\Route;
use Symfony\Component\Routing\Generator\UrlGeneratorInterface;

class ForgotPasswordController extends AbstractController
{
    private const TOKEN_VALIDITY = '+1 hour';

    #[Route('/forgot-password', name: 'app_forgot_password', methods: ['GET', 'POST'])]
    public function request(
        Request $request,
        UserRepository $userRepository,
        EntityManagerInterface $entityManager,
        MailerInterface $mailer,
        UrlGeneratorInterface $urlGenerator,
    ): Response {
        $form = $this->createForm(ForgotPasswordFormType::class);
        $form->handleRequest($request);

        if ($form->isSubmitted() && $form->isValid()) {
            $email = (string) $form->get('email')->getData();
            $user  = $userRepository->findOneBy(['email' => $email]);

    
            $this->addFlash('success', 'Si un compte existe avec cette adresse, vous recevrez un email pour réinitialiser votre mot de passe.');

            if ($user instanceof User) {
                $token = bin2hex(random_bytes(32));
                $user->setResetToken($token);
                $user->setResetTokenExpiresAt(new \DateTimeImmutable(self::TOKEN_VALIDITY));
                $entityManager->flush();

                $fromEmail   = $this->getParameter('mailer_from');
                $fromAddress = new Address($fromEmail, 'VoyagePlatform');

                $displayName = trim(($user->getFirstName() ?? '') . ' ' . ($user->getLastName() ?? '')) ?: $user->getEmail();
                $emailMessage = (new TemplatedEmail())
                    ->from($fromAddress)
                    ->to(new Address($user->getEmail(), $displayName))
                    ->subject('Réinitialisation de votre mot de passe')
                    ->htmlTemplate('security/reset_password_email.html.twig')
                    ->context([
                        'user'      => $user,
                        'resetUrl'  => $this->generateUrl(
                            'app_reset_password',
                            ['token' => $token],
                            UrlGeneratorInterface::ABSOLUTE_URL
                        ),
                        'expiresAt' => $user->getResetTokenExpiresAt(),
                    ]);

                try {
                    set_time_limit(60);
                    $mailer->send($emailMessage);
                } catch (\Throwable $e) {
                    $msg = 'Impossible d\'envoyer l\'email. Vérifiez MAILER_DSN dans .env.local.';
                    if ($this->getParameter('kernel.environment') === 'dev') {
                        $msg .= ' Erreur : ' . $e->getMessage();
                    }
                    $this->addFlash('error', $msg);
                }
            }

            return $this->redirectToRoute('app_forgot_password');
        }

        return $this->render('security/forgot_password.html.twig', [
            'form' => $form,
        ]);
    }

    // ⚠️ The reset password route has been moved to ResetPasswordController
    // to avoid duplicate route conflicts.
}