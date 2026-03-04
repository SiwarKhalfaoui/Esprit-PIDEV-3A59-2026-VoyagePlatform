<?php

namespace App\Controller\FrontOffice;

use App\Entity\BookingTour;
use App\Entity\GuideAvailability;
use App\Entity\MessageTour;
use App\Entity\Tour;
use Doctrine\ORM\EntityManagerInterface;
use Symfony\Bundle\FrameworkBundle\Controller\AbstractController;
use Symfony\Component\HttpFoundation\JsonResponse;
use Symfony\Component\HttpFoundation\Request;
use Symfony\Component\HttpFoundation\Response;
use Symfony\Component\Mailer\MailerInterface;
use Symfony\Component\Mime\Email;
use Symfony\Component\Routing\Attribute\Route;

class BookingTourController extends AbstractController
{
    // ── Booking Form ──────────────────────────────────────────────────────────

    #[Route('/tour/{id}/book', name: 'fo_booking_form', methods: ['GET'])]
    public function bookingForm(int $id, EntityManagerInterface $em): Response
    {
        $tour = $em->getRepository(Tour::class)->find($id);
        if (!$tour) { throw $this->createNotFoundException('Tour not found.'); }

        $today = new \DateTimeImmutable('today');
        $rawAvailabilities = $em->getRepository(GuideAvailability::class)
            ->createQueryBuilder('a')
            ->where('a.guide = :guide')
            ->andWhere('a.isAvailable = true')
            ->andWhere('a.date >= :today')
            ->setParameter('guide', $tour->getGuide())
            ->setParameter('today', $today)
            ->orderBy('a.date', 'ASC')
            ->getQuery()->getResult();

        $availabilities = array_values(array_filter($rawAvailabilities, fn($s) => !$s->isFull()));

        return $this->render('FrontOffice/booking/form.html.twig', [
            'tour'           => $tour,
            'availabilities' => $availabilities,
            'stripeKey'      => $_ENV['STRIPE_PUBLIC_KEY'] ?? '',
        ]);
    }

    // ── Stripe: create PaymentIntent ──────────────────────────────────────────


    #[Route('/tour/{id}/create-payment-intent', name: 'fo_payment_intent', methods: ['POST'])]
    public function createPaymentIntent(int $id, Request $request, EntityManagerInterface $em): JsonResponse
    {
        // ── Guard: tour exists ─────────────────────────────────────────────
        $tour = $em->getRepository(Tour::class)->find($id);
        if (!$tour) {
            return $this->json(['error' => 'Tour not found'], 404);
        }

        // ── Guard: Stripe key configured ───────────────────────────────────
        $stripeSecretKey = $_ENV['STRIPE_SECRET_KEY'] ?? '';
        if (empty($stripeSecretKey)) {
            return $this->json(['error' => 'Payment system is not configured. Contact support.'], 500);
        }

        // ── Parse request body ─────────────────────────────────────────────
        $data           = json_decode($request->getContent(), true) ?? [];
        $numberOfPeople = max(1, (int) ($data['numberOfPeople'] ?? 1));

        // ── Compute amount ─────────────────────────────────────────────────
        $priceFloat  = (float) $tour->getPrice();
        $amountCents = (int) round($priceFloat * $numberOfPeople * 100);

        if ($amountCents < 50) { // Stripe minimum is $0.50
            return $this->json(['error' => 'Amount too low for payment processing.'], 400);
        }

        // ── Create PaymentIntent ───────────────────────────────────────────
        try {
            \Stripe\Stripe::setApiKey($stripeSecretKey);

            $intent = \Stripe\PaymentIntent::create([
                'amount'   => $amountCents,
                'currency' => 'usd',
                'metadata' => [
                    'tour_id'    => $tour->getId(),
                    'tour_title' => $tour->getTitle(),
                    'num_people' => $numberOfPeople,
                ],
            ]);

            return $this->json(['clientSecret' => $intent->client_secret]);

        } catch (\Stripe\Exception\AuthenticationException $e) {
            // Wrong API key
            return $this->json(['error' => 'Payment configuration error. Please contact support.'], 500);

        } catch (\Stripe\Exception\ApiConnectionException $e) {
            // Network issue reaching Stripe
            return $this->json(['error' => 'Could not connect to payment service. Please try again.'], 503);

        } catch (\Stripe\Exception\ApiErrorException $e) {
            // Any other Stripe API error
            return $this->json(['error' => $e->getMessage()], 400);

        } catch (\Throwable $e) {
            // Catch-all — log and return generic message
            // If you have a logger injected: $this->logger->error('PaymentIntent error: ' . $e->getMessage());
            return $this->json(['error' => 'Unexpected error: ' . $e->getMessage()], 500);
        }
    }
    // ── Booking submit — called AFTER Stripe confirms payment ────────────────

    #[Route('/tour/{id}/book/submit', name: 'fo_booking_submit', methods: ['POST'])]
    public function bookingSubmit(int $id, Request $request, EntityManagerInterface $em, MailerInterface $mailer): Response
    {
        $tour = $em->getRepository(Tour::class)->find($id);
        if (!$tour) { throw $this->createNotFoundException('Tour not found.'); }

        $availabilityId = (int) $request->request->get('availability_id');
        $numberOfPeople = max(1, (int) $request->request->get('number_of_people', 1));
        $travelerName   = trim(strip_tags($request->request->get('traveler_name', '')));
        $travelerEmail  = trim($request->request->get('traveler_email', ''));
        $travelerPhone  = trim($request->request->get('traveler_phone', ''));
        $paymentIntent  = trim($request->request->get('payment_intent_id', ''));

        $availability = $em->getRepository(GuideAvailability::class)->find($availabilityId);
        if (!$availability) {
            return $this->redirectToRoute('fo_booking_form', ['id' => $id]);
        }

        // Verify payment with Stripe
        try {
            \Stripe\Stripe::setApiKey($_ENV['STRIPE_SECRET_KEY'] ?? '');
            $intent = \Stripe\PaymentIntent::retrieve($paymentIntent);
            if ($intent->status !== 'succeeded') {
                throw new \RuntimeException('Payment not confirmed.');
            }
        } catch (\Throwable $e) {
            return $this->render('FrontOffice/booking/form.html.twig', [
                'tour'           => $tour,
                'availabilities' => [],
                'error'          => 'Payment verification failed: ' . $e->getMessage(),
                'stripeKey'      => $_ENV['STRIPE_PUBLIC_KEY'] ?? '',
            ]);
        }

        // Create booking
        $totalPrice = (float) $tour->getPrice() * $numberOfPeople;

        $booking = new BookingTour();
        $booking->setTour($tour);
        $booking->setGuide($tour->getGuide());
        $booking->setAvailability($availability);
        $booking->setTravelerName($travelerName);
        $booking->setTravelerEmail($travelerEmail);
        $booking->setTravelerPhone($travelerPhone);
        $booking->setNumberOfPeople($numberOfPeople);
        $booking->setTotalPrice((string) $totalPrice);
        $booking->setStatus('pending');

        $em->persist($booking);
        $em->flush();

        // Email confirmation to traveler with UUID meeting link
        try {
            $meetingUrl = $request->getSchemeAndHttpHost() . '/tour/booking/' . $booking->getMeetingLink();
            $email = (new Email())
                ->from('noreply@trava.com')
                ->to($travelerEmail)
                ->subject('Booking Confirmation — ' . $tour->getTitle())
                ->html($this->renderView('emails/booking_traveler_confirmation.html.twig', [
                    'booking'    => $booking,
                    'tour'       => $tour,
                    'meetingUrl' => $meetingUrl,
                ]));
            $mailer->send($email);
        } catch (\Throwable) {}

        return $this->redirectToRoute('fo_booking_confirmed', ['uuid' => $booking->getMeetingLink()]);
    }

    // ── Booking Confirmed page ────────────────────────────────────────────────

    #[Route('/tour/booking/confirmed/{uuid}', name: 'fo_booking_confirmed', methods: ['GET'])]
    public function confirmed(string $uuid, EntityManagerInterface $em): Response
    {
        $booking = $em->getRepository(BookingTour::class)->findOneBy(['meetingLink' => $uuid]);
        if (!$booking) { throw $this->createNotFoundException(); }

        return $this->render('FrontOffice/booking/confirmed.html.twig', ['booking' => $booking]);
    }

    // ── Private meeting + chat page ───────────────────────────────────────────

    #[Route('/tour/booking/{uuid}', name: 'fo_booking_chat', methods: ['GET'])]
    public function chat(string $uuid, EntityManagerInterface $em): Response
    {
        $booking = $em->getRepository(BookingTour::class)->findOneBy(['meetingLink' => $uuid]);
        if (!$booking) { throw $this->createNotFoundException('Meeting link not found or expired.'); }

        return $this->render('FrontOffice/booking/chat.html.twig', [
            'booking' => $booking,
            'tour'    => $booking->getTour(),
            'guide'   => $booking->getGuide(),
        ]);
    }

    // ── Send message (AJAX) ───────────────────────────────────────────────────

    #[Route('/tour/booking/{uuid}/message', name: 'fo_booking_message_send', methods: ['POST'])]
    public function sendMessage(string $uuid, Request $request, EntityManagerInterface $em): JsonResponse
    {
        $booking = $em->getRepository(BookingTour::class)->findOneBy(['meetingLink' => $uuid]);
        if (!$booking) { return $this->json(['success' => false, 'error' => 'Booking not found'], 404); }

        $data       = json_decode($request->getContent(), true) ?? [];
        $content    = trim(strip_tags($data['content'] ?? ''));
        $senderType = in_array($data['senderType'] ?? '', ['guide', 'traveler']) ? $data['senderType'] : 'traveler';
        $senderName = trim(strip_tags($data['senderName'] ?? ($senderType === 'guide' ? (string)$booking->getGuide() : $booking->getTravelerName())));

        if (empty($content) || strlen($content) > 5000) {
            return $this->json(['success' => false, 'error' => 'Invalid message'], 400);
        }

        $message = new MessageTour();
        $message->setBookingTour($booking);
        $message->setSenderType($senderType);
        $message->setSenderName($senderName);
        $message->setContent($content);
        $em->persist($message);
        $em->flush();

        return $this->json([
            'success' => true,
            'message' => [
                'id'         => $message->getId(),
                'content'    => $message->getContent(),
                'senderType' => $message->getSenderType(),
                'senderName' => $message->getSenderName(),
                'time'       => $message->getCreatedAt()->format('H:i'),
            ],
        ]);
    }

    // ── Poll new messages (AJAX — every 3s) ──────────────────────────────────

    #[Route('/tour/booking/{uuid}/messages', name: 'fo_booking_messages_poll', methods: ['GET'])]
    public function pollMessages(string $uuid, Request $request, EntityManagerInterface $em): JsonResponse
    {
        $booking = $em->getRepository(BookingTour::class)->findOneBy(['meetingLink' => $uuid]);
        if (!$booking) { return $this->json(['messages' => []]); }

        $afterId  = (int) $request->query->get('after', 0);
        $messages = $em->getRepository(MessageTour::class)
            ->createQueryBuilder('m')
            ->where('m.bookingTour = :b')->andWhere('m.id > :afterId')
            ->setParameter('b', $booking)->setParameter('afterId', $afterId)
            ->orderBy('m.createdAt', 'ASC')
            ->getQuery()->getResult();

        return $this->json([
            'messages' => array_map(fn(MessageTour $m) => [
                'id'         => $m->getId(),
                'content'    => $m->getContent(),
                'senderType' => $m->getSenderType(),
                'senderName' => $m->getSenderName(),
                'time'       => $m->getCreatedAt()->format('H:i'),
            ], $messages),
        ]);
    }
}