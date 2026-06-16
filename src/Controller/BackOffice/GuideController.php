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
use Symfony\Component\PasswordHasher\Hasher\UserPasswordHasherInterface;
use Symfony\Component\Routing\Attribute\Route;

#[Route('/BackOffice/guide')]
final class GuideController extends AbstractController
{
    // ── Photo helpers ─────────────────────────────────────────────────────────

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
        if (file_exists($path)) { @unlink($path); }
    }

    // ── Index ─────────────────────────────────────────────────────────────────

    #[Route('', name: 'app_guide_index', methods: ['GET'])]
    public function index(Request $request, EntityManagerInterface $em, PaginatorInterface $paginator): Response
    {
        $qb = $em->getRepository(Guide::class)->createQueryBuilder('g')->orderBy('g.createdAt', 'DESC');
        $pagination = $paginator->paginate($qb, $request->query->getInt('page', 1), 10);

        $savedMsg = match($request->query->get('saved')) {
            'created'  => 'Guide created and welcome email sent!',
            'updated'  => 'Guide updated successfully!',
            'deleted'  => 'Guide deleted successfully!',
            'hasTours' => 'Cannot delete: this guide has tours assigned.',
            default    => null,
        };

        return $this->render('BackOffice/guide/index.html.twig', [
            'guides'   => $pagination,
            'savedMsg' => $savedMsg,
        ]);
    }

    // ── New ───────────────────────────────────────────────────────────────────

    #[Route('/new', name: 'app_guide_new', methods: ['GET', 'POST'])]
    public function new(
        Request $request,
        EntityManagerInterface $em,
        LoggerInterface $logger,
        UserPasswordHasherInterface $hasher,
        MailerInterface $mailer
    ): Response {
        $guide = new Guide();
        $form  = $this->createForm(GuideType::class, $guide, ['is_new' => true]);
        $form->handleRequest($request);

        if ($form->isSubmitted() && $form->isValid()) {
            // Hash password using Symfony UserPasswordHasher (works with UserInterface)
            $plain = $form->get('plainPassword')->getData();
            if ($plain) {
                $guide->setPassword($hasher->hashPassword($guide, $plain));
            }

            $photoFile = $form->get('photoFile')->getData();
            if ($photoFile) {
                $fn = $this->uploadPhoto($photoFile, $logger);
                if ($fn) { $guide->setPhoto($fn); }
            }

            $em->persist($guide);
            $em->flush();

            // Welcome email with credentials
            try {
                $email = (new Email())
                    ->from('mariemmadeni25@gmail.com')
                    ->to((string) $guide->getEmail())
                    ->subject('Welcome to Trava — Your Guide Account')
                    ->html($this->renderView('emails/guide_welcome.html.twig', [
                        'guide'         => $guide,
                        'username'      => $guide->getUsername(),
                        'plainPassword' => $plain,
                        'loginUrl'      => $request->getSchemeAndHttpHost() . '/guide/login',
                    ]));
                $mailer->send($email);
            } catch (\Throwable $e) {
                dump($e->getMessage(), $e->getFile(), $e->getLine());
                die();
            }

            return $this->redirectToRoute('app_guide_index', ['saved' => 'created']);
        }

        return $this->render('BackOffice/guide/new.html.twig', ['guide' => $guide, 'form' => $form]);
    }

    // ── Edit ──────────────────────────────────────────────────────────────────

    #[Route('/{id}/edit', name: 'app_guide_edit', methods: ['GET', 'POST'])]
    public function edit(
        Request $request,
        Guide $guide,
        EntityManagerInterface $em,
        LoggerInterface $logger,
        UserPasswordHasherInterface $hasher
    ): Response {
        $form = $this->createForm(GuideType::class, $guide, ['is_new' => false]);
        $form->handleRequest($request);

        if ($form->isSubmitted() && $form->isValid()) {
            $plain = $form->get('plainPassword')->getData();
            if ($plain) {
                $guide->setPassword($hasher->hashPassword($guide, $plain));
            }

            $photoFile = $form->get('photoFile')->getData();
            if ($photoFile) {
                if ($guide->getPhoto()) { $this->deletePhotoFile($guide->getPhoto()); }
                $fn = $this->uploadPhoto($photoFile, $logger);
                if ($fn) { $guide->setPhoto($fn); }
            }

            $em->flush();
            return $this->redirectToRoute('app_guide_index', ['saved' => 'updated']);
        }

        return $this->render('BackOffice/guide/edit.html.twig', ['guide' => $guide, 'form' => $form]);
    }

    // ── Show ──────────────────────────────────────────────────────────────────

    #[Route('/{id}', name: 'app_guide_show', methods: ['GET'])]
    public function show(Guide $guide): Response
    {
        return $this->render('BackOffice/guide/show.html.twig', ['guide' => $guide]);
    }

    // ── Delete ────────────────────────────────────────────────────────────────

    #[Route('/{id}', name: 'app_guide_delete', methods: ['POST'])]
    public function delete(Request $request, Guide $guide, EntityManagerInterface $em): Response
    {
        if ($this->isCsrfTokenValid('delete' . $guide->getId(), $request->request->get('_token'))) {
            if ($em->getRepository(\App\Entity\Tour::class)->count(['guide' => $guide]) > 0) {
                return $this->redirectToRoute('app_guide_index', ['saved' => 'hasTours']);
            }
            if ($guide->getPhoto()) { $this->deletePhotoFile($guide->getPhoto()); }
            $em->remove($guide);
            $em->flush();
            return $this->redirectToRoute('app_guide_index', ['saved' => 'deleted']);
        }
        return $this->redirectToRoute('app_guide_index');
    }

    // ── Check (AJAX: has tours?) ──────────────────────────────────────────────

    #[Route('/{id}/check', name: 'app_guide_check', methods: ['GET'])]
    public function checkGuide(Guide $guide, EntityManagerInterface $em): JsonResponse
    {
        return $this->json(['hasTours' => $em->getRepository(\App\Entity\Tour::class)->count(['guide' => $guide]) > 0]);
    }
}