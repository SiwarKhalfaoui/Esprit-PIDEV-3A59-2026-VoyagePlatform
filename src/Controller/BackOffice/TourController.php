<?php

namespace App\Controller\BackOffice;

use App\Entity\Tour;
use App\Entity\TourPhoto;
use App\Form\BackOffice\TourType;
use Doctrine\ORM\EntityManagerInterface;
use Knp\Component\Pager\PaginatorInterface;
use Psr\Log\LoggerInterface;
use Symfony\Bundle\FrameworkBundle\Controller\AbstractController;
use Symfony\Component\Form\FormInterface;
use Symfony\Component\HttpFoundation\File\Exception\FileException;
use Symfony\Component\HttpFoundation\File\UploadedFile;
use Symfony\Component\HttpFoundation\Request;
use Symfony\Component\HttpFoundation\Response;
use Symfony\Component\Routing\Attribute\Route;

#[Route('/BackOffice/tour')]
final class TourController extends AbstractController
{
    private function uploadImage(UploadedFile $file, string $targetDir, LoggerInterface $logger): ?string
    {
        $ext      = $file->guessExtension() ?: 'bin';
        $fileName = bin2hex(random_bytes(16)) . '.' . $ext;
        try {
            $file->move($targetDir, $fileName);
            return $fileName;
        } catch (FileException $e) {
            $logger->error('Image upload failed', [
                'exception'    => $e->getMessage(),
                'originalName' => $file->getClientOriginalName(),
                'targetDir'    => $targetDir,
            ]);
            return null;
        }
    }

    private function collectFormErrors(FormInterface $form): array
    {
        $errors = [];
        foreach ($form->getErrors(true) as $error) {
            $errors[] = $error->getMessage();
        }
        return array_values(array_unique(array_filter($errors)));
    }

    private function handleBulkImages(FormInterface $form, Tour $tour, EntityManagerInterface $em, LoggerInterface $logger): void
    {
        $targetDir = (string) $this->getParameter('photos_directory');
        /** @var UploadedFile[]|null $files */
        $files = $form->get('bulkImages')->getData();
        if (!$files) return;

        foreach ($files as $file) {
            $fileName = $this->uploadImage($file, $targetDir, $logger);
            if ($fileName) {
                $photo = new TourPhoto();
                $photo->setImage($fileName);
                $tour->addPhoto($photo);
                $em->persist($photo);
            } else {
                $this->addFlash('warning', 'One image could not be uploaded and was skipped.');
            }
        }
    }

    private function handleDeletePhotos(Request $request, Tour $tour, EntityManagerInterface $em): void
    {
        $idsToDelete = $request->request->all('delete_photos');
        if (empty($idsToDelete)) return;

        $photosDir = (string) $this->getParameter('photos_directory');
        foreach ($tour->getPhotos() as $photo) {
            if (in_array((string) $photo->getId(), array_map('strval', $idsToDelete), true)) {
                if ($photo->getImage()) {
                    $filePath = rtrim($photosDir, '/') . '/' . $photo->getImage();
                    if (file_exists($filePath)) @unlink($filePath);
                }
                $tour->removePhoto($photo);
                $em->remove($photo);
            }
        }
    }

    // ── Actions ───────────────────────────────────────────────────────────────

    #[Route(name: 'app_tour_index', methods: ['GET'])]
    public function index(Request $request, EntityManagerInterface $em, PaginatorInterface $paginator): Response
    {
        $qb = $em->getRepository(Tour::class)
            ->createQueryBuilder('t')
            ->orderBy('t.createdAt', 'DESC');

        $pagination = $paginator->paginate($qb, $request->query->getInt('page', 1), 10);

        $savedMsg = match($request->query->get('saved')) {
            'created' => '✓ Tour created successfully!',
            'updated' => '✓ Tour updated successfully!',
            'deleted' => '✓ Tour deleted successfully!',
            default   => null,
        };

        return $this->render('BackOffice/tour/index.html.twig', [
            'tours'    => $pagination,
            'savedMsg' => $savedMsg,
        ]);
    }

    #[Route('/new', name: 'app_tour_new', methods: ['GET', 'POST'])]
    public function new(Request $request, EntityManagerInterface $em, LoggerInterface $logger): Response
    {
        $tour = new Tour();
        $form = $this->createForm(TourType::class, $tour);
        $form->handleRequest($request);

        if ($form->isSubmitted()) {
            if ($form->isValid()) {
                $this->handleBulkImages($form, $tour, $em, $logger);
                $em->persist($tour);
                $em->flush();

                return $this->redirectToRoute('app_tour_index', ['saved' => 'created']);
            }

            $errors = $this->collectFormErrors($form);
            $this->addFlash('error', $errors[0] ?? 'Please check required fields.');
        }

        return $this->render('BackOffice/tour/new.html.twig', [
            'tour' => $tour,
            'form' => $form->createView(),
        ]);
    }

    #[Route('/{id}/edit', name: 'app_tour_edit', methods: ['GET', 'POST'], requirements: ['id' => '\d+'])]
    public function edit(Request $request, Tour $tour, EntityManagerInterface $em, LoggerInterface $logger): Response
    {
        $form = $this->createForm(TourType::class, $tour);
        $form->handleRequest($request);

        if ($form->isSubmitted()) {
            if ($form->isValid()) {
                $this->handleDeletePhotos($request, $tour, $em);
                $this->handleBulkImages($form, $tour, $em, $logger);
                $em->flush();

                return $this->redirectToRoute('app_tour_index', ['saved' => 'updated']);
            }

            $errors = $this->collectFormErrors($form);
            $this->addFlash('error', $errors[0] ?? 'Please check required fields.');
        }

        return $this->render('BackOffice/tour/edit.html.twig', [
            'tour' => $tour,
            'form' => $form->createView(),
        ]);
    }

    #[Route('/{id}', name: 'app_tour_delete', methods: ['POST'], requirements: ['id' => '\d+'])]
    public function delete(Request $request, Tour $tour, EntityManagerInterface $em): Response
    {
        if ($this->isCsrfTokenValid('delete'.$tour->getId(), (string) $request->request->get('_token'))) {
            $photosDir = (string) $this->getParameter('photos_directory');
            foreach ($tour->getPhotos() as $photo) {
                if ($photo->getImage()) {
                    $filePath = rtrim($photosDir, '/') . '/' . $photo->getImage();
                    if (file_exists($filePath)) @unlink($filePath);
                }
            }
            $em->remove($tour);
            $em->flush();
            return $this->redirectToRoute('app_tour_index', ['saved' => 'deleted']);
        }

        $this->addFlash('error', 'Invalid CSRF token.');
        return $this->redirectToRoute('app_tour_index');
    }

    #[Route('/{id}', name: 'app_tour_show', methods: ['GET'], requirements: ['id' => '\d+'])]
    public function show(Tour $tour): Response
    {
        return $this->render('BackOffice/tour/show.html.twig', ['tour' => $tour]);
    }
}
