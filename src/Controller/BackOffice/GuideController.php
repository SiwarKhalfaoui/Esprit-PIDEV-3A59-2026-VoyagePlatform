<?php

namespace App\Controller\BackOffice;

use App\Entity\Guide;
use App\Form\BackOffice\GuideType;
use Doctrine\ORM\EntityManagerInterface;
use Knp\Component\Pager\PaginatorInterface;
use Psr\Log\LoggerInterface;
use Symfony\Bundle\FrameworkBundle\Controller\AbstractController;
use Symfony\Component\HttpFoundation\File\Exception\FileException;
use Symfony\Component\HttpFoundation\File\UploadedFile;
use Symfony\Component\HttpFoundation\JsonResponse;
use Symfony\Component\HttpFoundation\Request;
use Symfony\Component\HttpFoundation\Response;
use Symfony\Component\Mailer\MailerInterface;
use Symfony\Component\Mime\Email;
use Symfony\Component\Routing\Attribute\Route;

#[Route('BackOffice/guide')]
final class GuideController extends AbstractController
{
    // ── Helpers ───────────────────────────────────────────────────────────────

    private function uploadPhoto(UploadedFile $file, LoggerInterface $logger): ?string
    {
        $targetDir = (string) $this->getParameter('guides_photo_directory');
        $ext       = $file->guessExtension() ?: 'bin';
        $fileName  = bin2hex(random_bytes(16)) . '.' . $ext;

        try {
            $file->move($targetDir, $fileName);
            return $fileName;
        } catch (FileException $e) {
            $logger->error('Guide photo upload failed', ['exception' => $e->getMessage()]);
            return null;
        }
    }

    private function deletePhotoFile(string $fileName): void
    {
        $path = rtrim((string) $this->getParameter('guides_photo_directory'), '/') . '/' . $fileName;
        if (file_exists($path)) {
            @unlink($path);
        }
    }

    private function hashAndSetPassword(Guide $guide, string $plainPassword): void
    {
        $hashed = password_hash($plainPassword, PASSWORD_BCRYPT);
        $guide->setPassword($hashed);
    }

    private function sendCredentialEmail(
        MailerInterface $mailer,
        Guide $guide,
        string $plainPassword,
        LoggerInterface $logger
    ): void {
        try {
            $email = (new Email())
                ->from('mariemmadeni25@gmail.com')
                ->to($guide->getEmail())
                ->subject('Your VoyagePlatform Guide Account Credentials')
                ->html(sprintf('
                    <div style="font-family:Arial,sans-serif;max-width:520px;margin:auto;padding:32px;border:1px solid #e5e7eb;border-radius:12px;">
                        <h2 style="color:#4f46e5;">Welcome to VoyagePlatform, %s!</h2>
                        <p>Your guide account has been created by the admin. Here are your login credentials:</p>
                        <table style="width:100%%;background:#f8fafc;border-radius:8px;padding:16px;margin:16px 0;border-collapse:collapse;">
                            <tr>
                                <td style="padding:8px 12px;color:#6b7280;font-weight:600;">Username</td>
                                <td style="padding:8px 12px;font-weight:700;color:#0f172a;">%s</td>
                            </tr>
                            <tr>
                                <td style="padding:8px 12px;color:#6b7280;font-weight:600;">Password</td>
                                <td style="padding:8px 12px;font-weight:700;color:#0f172a;">%s</td>
                            </tr>
                        </table>
                        <p>You can login at:
                            <a href="http://127.0.0.1:8000/guide/login" style="color:#4f46e5;font-weight:700;">
                                http://127.0.0.1:8000/guide/login
                            </a>
                        </p>
                        <p style="color:#e53e3e;font-size:.88rem;margin-top:16px;">
                            ⚠️ Please keep these credentials safe and do not share them.
                        </p>
                        <hr style="border:0;border-top:1px solid #e5e7eb;margin:24px 0;">
                        <p style="color:#6b7280;font-size:.82rem;">VoyagePlatform — Projet ESPRIT</p>
                    </div>
                ',
                    htmlspecialchars($guide->getFirstName() . ' ' . $guide->getLastName()),
                    htmlspecialchars($guide->getUsername() ?? ''),
                    htmlspecialchars($plainPassword)
                ));

            $mailer->send($email);
            $logger->info('Credentials email sent to guide: ' . $guide->getEmail());

        } catch (\Throwable $e) {
            // Log the real error so we can see it in dev toolbar
            $logger->error('Failed to send guide credentials email', [
                'guide_email' => $guide->getEmail(),
                'error'       => $e->getMessage(),
            ]);
        }
    }

    // ── Actions ───────────────────────────────────────────────────────────────

    #[Route(name: 'app_guide_index', methods: ['GET'])]
    public function index(Request $request, EntityManagerInterface $em, PaginatorInterface $paginator): Response
    {
        $qb = $em->getRepository(Guide::class)
            ->createQueryBuilder('g')
            ->orderBy('g.createdAt', 'DESC');

        $pagination = $paginator->paginate($qb, $request->query->getInt('page', 1), 10);

        $savedMsg = match($request->query->get('saved')) {
            'created'  => '✓ Guide created successfully! Credentials sent by email.',
            'updated'  => '✓ Guide updated successfully!',
            'deleted'  => '✓ Guide deleted successfully!',
            'hasTours' => '✗ Cannot delete: this guide has tours assigned.',
            'csrf'     => '✗ Invalid CSRF token.',
            default    => null,
        };

        return $this->render('BackOffice/guide/index.html.twig', [
            'guides'   => $pagination,
            'savedMsg' => $savedMsg,
        ]);
    }

   #[Route('/new', name: 'app_guide_new', methods: ['GET', 'POST'])]
public function new(
    Request $request,
    EntityManagerInterface $em,
    LoggerInterface $logger,
    MailerInterface $mailer
): Response {
    $guide = new Guide();
    $form  = $this->createForm(GuideType::class, $guide, ['is_edit' => false]);
    $form->handleRequest($request);

    if ($form->isSubmitted() && $form->isValid()) {

        // ── Grab plain password BEFORE hashing ────────────────────────────
        $plainPassword = (string) $form->get('plainPassword')->getData();

        // ── Hash and store ────────────────────────────────────────────────
        if ($plainPassword !== '') {
            $this->hashAndSetPassword($guide, $plainPassword);
        }

        // ── Upload photo ──────────────────────────────────────────────────
        /** @var UploadedFile|null $photoFile */
        $photoFile = $form->get('photoFile')->getData();
        if ($photoFile) {
            $fileName = $this->uploadPhoto($photoFile, $logger);
            if ($fileName) {
                $guide->setPhoto($fileName);
            }
        }

        // ── Persist ───────────────────────────────────────────────────────
        $em->persist($guide);
        $em->flush();

        // ── DEBUG: send email and show error directly on screen ───────────
        if ($plainPassword !== '') {
            try {
                $email = (new \Symfony\Component\Mime\Email())
                    ->from('mariemmadeni25@gmail.com')
                    ->to($guide->getEmail())
                    ->subject('Your VoyagePlatform Guide Account Credentials')
                    ->html(sprintf('
                        <div style="font-family:Arial,sans-serif;padding:32px;">
                            <h2 style="color:#4f46e5;">Welcome %s!</h2>
                            <p><strong>Username:</strong> %s</p>
                            <p><strong>Password:</strong> %s</p>
                            <p>Login at: <a href="http://127.0.0.1:8000/guide/login">http://127.0.0.1:8000/guide/login</a></p>
                        </div>
                    ',
                        htmlspecialchars($guide->getFirstName() . ' ' . $guide->getLastName()),
                        htmlspecialchars($guide->getUsername() ?? ''),
                        htmlspecialchars($plainPassword)
                    ));

                $mailer->send($email);

                // ── If we reach here, email was sent ──────────────────────
                $this->addFlash('success', '✓ Email sent successfully to ' . $guide->getEmail());

            } catch (\Throwable $e) {
                // ── Show the REAL error on screen ─────────────────────────
                $this->addFlash('error', 'EMAIL ERROR: ' . $e->getMessage());
                $logger->error('Email failed', ['error' => $e->getMessage()]);
            }
        } else {
            $this->addFlash('error', 'DEBUG: plainPassword was empty — no email sent');
        }

        return $this->redirectToRoute('app_guide_index', ['saved' => 'created']);
    }

    return $this->render('BackOffice/guide/new.html.twig', [
        'guide' => $guide,
        'form'  => $form,
    ]);
}
    #[Route('/{id}/edit', name: 'app_guide_edit', methods: ['GET', 'POST'], requirements: ['id' => '\d+'])]
    public function edit(
        Request $request,
        Guide $guide,
        EntityManagerInterface $em,
        LoggerInterface $logger,
        MailerInterface $mailer
    ): Response {
        $form = $this->createForm(GuideType::class, $guide, ['is_edit' => true]);
        $form->handleRequest($request);

        if ($form->isSubmitted() && $form->isValid()) {

            // Only update password if a new one was typed
            $plainPassword = (string) $form->get('plainPassword')->getData();
            if ($plainPassword !== '') {
                $this->hashAndSetPassword($guide, $plainPassword);
            }

            /** @var UploadedFile|null $photoFile */
            $photoFile = $form->get('photoFile')->getData();
            if ($photoFile) {
                if ($guide->getPhoto()) {
                    $this->deletePhotoFile($guide->getPhoto());
                }
                $fileName = $this->uploadPhoto($photoFile, $logger);
                if ($fileName) {
                    $guide->setPhoto($fileName);
                }
            }

            $em->flush();

            return $this->redirectToRoute('app_guide_index', ['saved' => 'updated']);
        }

        return $this->render('BackOffice/guide/edit.html.twig', [
            'guide' => $guide,
            'form'  => $form,
        ]);
    }

    #[Route('/{id}', name: 'app_guide_show', methods: ['GET'], requirements: ['id' => '\d+'])]
    public function show(Guide $guide): Response
    {
        return $this->render('BackOffice/guide/show.html.twig', ['guide' => $guide]);
    }

    #[Route('/{id}', name: 'app_guide_delete', methods: ['POST'], requirements: ['id' => '\d+'])]
    public function delete(Request $request, Guide $guide, EntityManagerInterface $em): Response
    {
        if ($this->isCsrfTokenValid('delete'.$guide->getId(), $request->request->get('_token'))) {
            $toursCount = $em->getRepository(\App\Entity\Tour::class)->count(['guide' => $guide]);

            if ($toursCount > 0) {
                return $this->redirectToRoute('app_guide_index', ['saved' => 'hasTours']);
            }

            if ($guide->getPhoto()) {
                $this->deletePhotoFile($guide->getPhoto());
            }

            $em->remove($guide);
            $em->flush();

            return $this->redirectToRoute('app_guide_index', ['saved' => 'deleted']);
        }

        return $this->redirectToRoute('app_guide_index', ['saved' => 'csrf']);
    }

    #[Route('/{id}/check', name: 'app_guide_check', methods: ['GET'], requirements: ['id' => '\d+'])]
    public function checkGuide(Guide $guide, EntityManagerInterface $em): JsonResponse
    {
        $toursCount = $em->getRepository(\App\Entity\Tour::class)->count(['guide' => $guide]);
        return $this->json(['hasTours' => $toursCount > 0]);
    }
}