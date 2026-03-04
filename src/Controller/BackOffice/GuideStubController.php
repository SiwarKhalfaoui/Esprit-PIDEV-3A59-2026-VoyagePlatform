<?php

namespace App\Controller\BackOffice;

use App\Entity\BookingTour;
use App\Entity\Guide;
use App\Entity\MessageTour;
use Doctrine\ORM\EntityManagerInterface;
use Symfony\Bundle\FrameworkBundle\Controller\AbstractController;
use Symfony\Component\HttpFoundation\Request;
use Symfony\Component\HttpFoundation\Response;
use Symfony\Component\Routing\Attribute\Route;

#[Route('/guide')]
class GuideStubController extends AbstractController
{
    private function getGuideOrDeny(): Guide
    {
        $guide = $this->getUser();
        if (!$guide instanceof Guide) {
            throw $this->createAccessDeniedException('Guide login required.');
        }
        return $guide;
    }

    #[Route('/bookings', name: 'guide_bookings', methods: ['GET'])]
    public function bookings(Request $request, EntityManagerInterface $em): Response
    {
        $guide  = $this->getGuideOrDeny();
        $status = $request->query->get('status', 'all');

        $qb = $em->getRepository(BookingTour::class)->createQueryBuilder('b')
            ->where('b.guide = :guide')
            ->setParameter('guide', $guide)
            ->orderBy('b.createdAt', 'DESC');

        if ($status !== 'all') {
            $qb->andWhere('b.status = :status')->setParameter('status', $status);
        }

        $bookings = $qb->getQuery()->getResult();

        $stats = [
            'pending'   => $em->getRepository(BookingTour::class)->count(['guide' => $guide, 'status' => 'pending']),
            'confirmed' => $em->getRepository(BookingTour::class)->count(['guide' => $guide, 'status' => 'confirmed']),
            'cancelled' => $em->getRepository(BookingTour::class)->count(['guide' => $guide, 'status' => 'cancelled']),
        ];

        $savedMsg = match($request->query->get('saved')) {
            'confirmed' => '✓ Booking confirmed!',
            'cancelled' => '✓ Booking cancelled.',
            default     => null
        };

        return $this->render('BackOffice/guide/bookings/index.html.twig', [
            'guide'         => $guide,
            'bookings'      => $bookings,
            'currentStatus' => $status,
            'stats'         => $stats,
            'savedMsg'      => $savedMsg,
        ]);
    }

    #[Route('/bookings/{id}/confirm', name: 'guide_booking_confirm', methods: ['POST'], requirements: ['id' => '\d+'])]
    public function confirmBooking(int $id, EntityManagerInterface $em): Response
    {
        $guide   = $this->getGuideOrDeny();
        $booking = $em->getRepository(BookingTour::class)->find($id);

        if (!$booking || $booking->getGuide() !== $guide) {
            throw $this->createAccessDeniedException();
        }

        $booking->setStatus('confirmed');
        $em->flush();

        return $this->redirectToRoute('guide_bookings', ['saved' => 'confirmed']);
    }

    #[Route('/bookings/{id}/cancel', name: 'guide_booking_cancel', methods: ['POST'], requirements: ['id' => '\d+'])]
    public function cancelBooking(int $id, EntityManagerInterface $em): Response
    {
        $guide   = $this->getGuideOrDeny();
        $booking = $em->getRepository(BookingTour::class)->find($id);

        if (!$booking || $booking->getGuide() !== $guide) {
            throw $this->createAccessDeniedException();
        }

        $booking->setStatus('cancelled');
        $em->flush();

        return $this->redirectToRoute('guide_bookings', ['saved' => 'cancelled']);
    }

    #[Route('/messages', name: 'guide_messages', methods: ['GET'])]
    public function messages(Request $request, EntityManagerInterface $em): Response
    {
        $guide = $this->getGuideOrDeny();

        $bookings = $em->getRepository(BookingTour::class)->createQueryBuilder('b')
            ->where('b.guide = :guide')
            ->andWhere('b.status != :cancelled')
            ->setParameter('guide', $guide)
            ->setParameter('cancelled', 'cancelled')
            ->orderBy('b.createdAt', 'DESC')
            ->getQuery()
            ->getResult();

        $activeUuid    = $request->query->get('uuid');
        $activeBooking = null;

        if ($activeUuid) {
            $activeBooking = $em->getRepository(BookingTour::class)->findOneBy([
                'meetingLink' => $activeUuid,
                'guide'       => $guide,
            ]);
            if ($activeBooking) {
                $em->createQuery(
                    'UPDATE App\Entity\MessageTour m SET m.isRead = true
                     WHERE m.bookingTour = :b AND m.senderType = :t AND m.isRead = false'
                )->setParameter('b', $activeBooking)->setParameter('t', 'traveler')->execute();
            }
        } elseif (!empty($bookings)) {
            $activeBooking = $bookings[0];
            $activeUuid    = $activeBooking->getMeetingLink();
        }

        // ── Single DQL query instead of nested loop ──
        try {
            $unreadCount = (int) $em->createQuery(
                'SELECT COUNT(m.id)
                 FROM App\Entity\MessageTour m
                 JOIN m.bookingTour b
                 WHERE b.guide = :guide
                   AND m.senderType = :type
                   AND m.isRead = false'
            )->setParameter('guide', $guide)->setParameter('type', 'traveler')->getSingleScalarResult();
        } catch (\Throwable) {
            $unreadCount = 0;
        }

        return $this->render('BackOffice/guide/messages/index.html.twig', [
            'guide'         => $guide,
            'bookings'      => $bookings,
            'activeBooking' => $activeBooking,
            'activeUuid'    => $activeUuid,
            'unreadCount'   => $unreadCount,
        ]);
    }

    #[Route('/profile', name: 'guide_profile', methods: ['GET'])]
    public function profile(): Response
    {
        $guide = $this->getGuideOrDeny();
        return $this->render('BackOffice/guide/profile/index.html.twig', ['guide' => $guide]);
    }

    #[Route('/profile/save', name: 'guide_profile_save', methods: ['POST'])]
    public function profileSave(Request $request, EntityManagerInterface $em): Response
    {
        $guide = $this->getGuideOrDeny();

        if (!$this->isCsrfTokenValid('guide_profile', $request->request->get('_csrf_token'))) {
            return $this->redirectToRoute('guide_profile');
        }

        $guide->setFirstName(trim(strip_tags($request->request->get('firstName', ''))));
        $guide->setLastName(trim(strip_tags($request->request->get('lastName', ''))));
        $guide->setEmail(trim($request->request->get('email', '')));
        $guide->setPhone(trim(strip_tags($request->request->get('phone', ''))));
        $guide->setLanguages(trim(strip_tags($request->request->get('languages', ''))));
        $guide->setBio(trim(strip_tags($request->request->get('bio', ''))));

        if (method_exists($guide, 'setExperienceYears')) {
            $guide->setExperienceYears((int) $request->request->get('experienceYears', 0));
        }

        $newPwd = $request->request->get('newPassword', '');
        if ($newPwd !== '' && strlen($newPwd) >= 6) {
            $guide->setPassword(password_hash($newPwd, PASSWORD_BCRYPT));
        }

        $photoFile = $request->files->get('photo');
        if ($photoFile) {
            $dir = $this->getParameter('guides_photo_directory');
            $fn  = bin2hex(random_bytes(16)) . '.' . ($photoFile->guessExtension() ?: 'jpg');
            if ($guide->getPhoto()) {
                $old = rtrim($dir, '/') . '/' . $guide->getPhoto();
                if (file_exists($old)) {
                    @unlink($old);
                }
            }
            $photoFile->move($dir, $fn);
            $guide->setPhoto($fn);
        }

        $em->flush();
        return $this->redirectToRoute('guide_profile', ['saved' => 'ok']);
    }

    // ── NO guide_logout here — it belongs to LoginGuideController only ──
}