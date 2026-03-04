<?php

namespace App\Controller\FrontOffice;

use App\Repository\AccommodationRepository;
use Doctrine\ORM\EntityManagerInterface;
use Symfony\Bundle\FrameworkBundle\Controller\AbstractController;
use Symfony\Component\HttpFoundation\Request;
use Symfony\Component\HttpFoundation\Response;
use Symfony\Component\Routing\Annotation\Route;
use Symfony\Component\Security\Http\Attribute\IsGranted;
use Symfony\UX\Turbo\TurboStreamResponse;

#[Route('/favorites')]
class FavoriteACCOMController extends AbstractController
{
    #[Route('', name: 'fo_favorites', methods: ['GET'])]
    #[IsGranted('ROLE_USER')]
    public function index(): Response
    {
        /** @var \App\Entity\User $user */
        $user = $this->getUser();

        return $this->render('FrontOffice/favoritesACCOM.html.twig', [
            'favorites' => $user->getFavoriteAccommodations(),
        ]);
    }

    #[Route('/accommodation/{slug}/toggle', name: 'fo_favorite_toggle', methods: ['POST'])]
    #[IsGranted('ROLE_USER')]
    public function toggle(
        string $slug,
        AccommodationRepository $accommodationRepository,
        EntityManagerInterface $em,
        Request $request
    ): Response {
        /** @var \App\Entity\User $user */
        $user = $this->getUser();

        $accommodation = $accommodationRepository->findOneBy(['slug' => $slug]);

        if (!$accommodation) {
            throw $this->createNotFoundException('Accommodation not found');
        }

        // CSRF
        if (!$this->isCsrfTokenValid('favorite' . $accommodation->getId(), (string) $request->request->get('_token'))) {
            throw $this->createAccessDeniedException('Invalid CSRF token.');
        }

        // Toggle favorite
        if ($user->hasFavoriteAccommodation($accommodation)) {
            $user->removeFavoriteAccommodation($accommodation);
        } else {
            $user->addFavoriteAccommodation($accommodation);
        }

        $em->persist($user);
        $em->flush();

        // Render template to string and return explicit TurboStreamResponse
        $body = $this->renderView('FrontOffice/partials/_favorite_toggle_stream.html.twig', [
            'acc' => $accommodation,
        ]);

        return new TurboStreamResponse($body);
    }
}