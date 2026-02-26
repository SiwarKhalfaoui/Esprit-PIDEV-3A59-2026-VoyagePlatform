<?php

namespace App\Controller\Guide;

use App\Entity\Guide;
use App\Entity\GuideAvailability;
use Doctrine\ORM\EntityManagerInterface;
use Symfony\Bundle\FrameworkBundle\Controller\AbstractController;
use Symfony\Component\HttpFoundation\JsonResponse;
use Symfony\Component\HttpFoundation\Request;
use Symfony\Component\Routing\Attribute\Route;

#[Route('/guide/availability')]
class GuideAvailabilityController extends AbstractController
{
    // ── Guard: only authenticated guides ──────────────────────────────────────

    private function getGuideOrDeny(): Guide
    {
        $guide = $this->getUser();
        if (!$guide instanceof Guide) {
            throw $this->createAccessDeniedException('Guide login required.');
        }
        return $guide;
    }

    // ── Calendar page ─────────────────────────────────────────────────────────

    #[Route('', name: 'guide_availability_index', methods: ['GET'])]
    public function index(): Response
    {
        $this->getGuideOrDeny();

        return $this->render('guide/availability/index.html.twig');
    }

    // ── JSON: load all slots for FullCalendar ─────────────────────────────────

    #[Route('/events', name: 'guide_availability_events', methods: ['GET'])]
    public function events(Request $request, EntityManagerInterface $em): JsonResponse
    {
        $guide = $this->getGuideOrDeny();

        $start = $request->query->get('start');
        $end   = $request->query->get('end');

        $qb = $em->getRepository(GuideAvailability::class)
            ->createQueryBuilder('a')
            ->where('a.guide = :guide')
            ->setParameter('guide', $guide);

        if ($start) {
            $qb->andWhere('a.date >= :start')->setParameter('start', new \DateTimeImmutable($start));
        }
        if ($end) {
            $qb->andWhere('a.date <= :end')->setParameter('end', new \DateTimeImmutable($end));
        }

        $slots = $qb->getQuery()->getResult();

        $events = array_map(function (GuideAvailability $a) {
            $date  = $a->getDate()?->format('Y-m-d');
            $start = $a->getStartTime()?->format('H:i:s');
            $end   = $a->getEndTime()?->format('H:i:s');

            $remaining = $a->getRemainingSpots();
            $isFull    = $a->isFull();

            return [
                'id'             => $a->getId(),
                'title'          => $isFull
                    ? '⛔ Full (' . $a->getMaxPeople() . ' people)'
                    : '✅ ' . $a->getStartTime()?->format('H:i') . ' – ' . $a->getEndTime()?->format('H:i') . ' · ' . $remaining . ' spots',
                'start'          => $date . 'T' . $start,
                'end'            => $date . 'T' . $end,
                'backgroundColor'=> $isFull ? '#fee2e2' : ($a->isAvailable() ? '#d1fae5' : '#fef3c7'),
                'borderColor'    => $isFull ? '#ef4444' : ($a->isAvailable() ? '#10b981' : '#f59e0b'),
                'textColor'      => '#0f172a',
                'extendedProps'  => [
                    'maxPeople'   => $a->getMaxPeople(),
                    'remaining'   => $remaining,
                    'isAvailable' => $a->isAvailable(),
                    'isFull'      => $isFull,
                ],
            ];
        }, $slots);

        return $this->json($events);
    }

    // ── JSON: create slot ─────────────────────────────────────────────────────

    #[Route('/create', name: 'guide_availability_create', methods: ['POST'])]
    public function create(Request $request, EntityManagerInterface $em): JsonResponse
    {
        $guide = $this->getGuideOrDeny();

        $data = json_decode($request->getContent(), true);

        $errors = $this->validateSlotData($data);
        if ($errors) {
            return $this->json(['error' => implode(', ', $errors)], 422);
        }

        try {
            $slot = new GuideAvailability();
            $slot->setGuide($guide);
            $slot->setDate(new \DateTimeImmutable($data['date']));
            $slot->setStartTime(new \DateTimeImmutable('1970-01-01 ' . $data['startTime']));
            $slot->setEndTime(new \DateTimeImmutable('1970-01-01 ' . $data['endTime']));
            $slot->setMaxPeople((int) ($data['maxPeople'] ?? 10));
            $slot->setIsAvailable((bool) ($data['isAvailable'] ?? true));

            $em->persist($slot);
            $em->flush();

            return $this->json(['success' => true, 'id' => $slot->getId()]);
        } catch (\Throwable $e) {
            return $this->json(['error' => 'Failed to save slot: ' . $e->getMessage()], 500);
        }
    }

    // ── JSON: get single slot for editing ─────────────────────────────────────

    #[Route('/{id}', name: 'guide_availability_get', methods: ['GET'], requirements: ['id' => '\d+'])]
    public function get(GuideAvailability $slot): JsonResponse
    {
        $guide = $this->getGuideOrDeny();

        if ($slot->getGuide() !== $guide) {
            return $this->json(['error' => 'Not your slot.'], 403);
        }

        return $this->json([
            'id'          => $slot->getId(),
            'date'        => $slot->getDate()?->format('Y-m-d'),
            'startTime'   => $slot->getStartTime()?->format('H:i'),
            'endTime'     => $slot->getEndTime()?->format('H:i'),
            'maxPeople'   => $slot->getMaxPeople(),
            'isAvailable' => $slot->isAvailable(),
            'remaining'   => $slot->getRemainingSpots(),
            'isFull'      => $slot->isFull(),
        ]);
    }

    // ── JSON: update slot ─────────────────────────────────────────────────────

    #[Route('/{id}', name: 'guide_availability_update', methods: ['PUT', 'PATCH'], requirements: ['id' => '\d+'])]
    public function update(Request $request, GuideAvailability $slot, EntityManagerInterface $em): JsonResponse
    {
        $guide = $this->getGuideOrDeny();

        if ($slot->getGuide() !== $guide) {
            return $this->json(['error' => 'Not your slot.'], 403);
        }

        $data   = json_decode($request->getContent(), true);
        $errors = $this->validateSlotData($data);
        if ($errors) {
            return $this->json(['error' => implode(', ', $errors)], 422);
        }

        try {
            $slot->setDate(new \DateTimeImmutable($data['date']));
            $slot->setStartTime(new \DateTimeImmutable('1970-01-01 ' . $data['startTime']));
            $slot->setEndTime(new \DateTimeImmutable('1970-01-01 ' . $data['endTime']));
            $slot->setMaxPeople((int) ($data['maxPeople'] ?? $slot->getMaxPeople()));
            $slot->setIsAvailable((bool) ($data['isAvailable'] ?? $slot->isAvailable()));

            $em->flush();

            return $this->json(['success' => true]);
        } catch (\Throwable $e) {
            return $this->json(['error' => 'Failed to update: ' . $e->getMessage()], 500);
        }
    }

    // ── JSON: delete slot ─────────────────────────────────────────────────────

    #[Route('/{id}', name: 'guide_availability_delete', methods: ['DELETE'], requirements: ['id' => '\d+'])]
    public function delete(GuideAvailability $slot, EntityManagerInterface $em): JsonResponse
    {
        $guide = $this->getGuideOrDeny();

        if ($slot->getGuide() !== $guide) {
            return $this->json(['error' => 'Not your slot.'], 403);
        }

        // Don't allow deletion if bookings exist for this slot
        if ($slot->getBookings()->count() > 0) {
            return $this->json(['error' => 'Cannot delete: this slot has bookings attached.'], 409);
        }

        $em->remove($slot);
        $em->flush();

        return $this->json(['success' => true]);
    }

    // ── JSON: toggle availability ─────────────────────────────────────────────

    #[Route('/{id}/toggle', name: 'guide_availability_toggle', methods: ['PATCH'], requirements: ['id' => '\d+'])]
    public function toggle(GuideAvailability $slot, EntityManagerInterface $em): JsonResponse
    {
        $guide = $this->getGuideOrDeny();

        if ($slot->getGuide() !== $guide) {
            return $this->json(['error' => 'Not your slot.'], 403);
        }

        $slot->setIsAvailable(!$slot->isAvailable());
        $em->flush();

        return $this->json(['success' => true, 'isAvailable' => $slot->isAvailable()]);
    }

    // ── Validation helper ─────────────────────────────────────────────────────

    private function validateSlotData(?array $data): array
    {
        $errors = [];

        if (empty($data['date'])) {
            $errors[] = 'Date is required';
        }
        if (empty($data['startTime'])) {
            $errors[] = 'Start time is required';
        }
        if (empty($data['endTime'])) {
            $errors[] = 'End time is required';
        }

        if (!empty($data['startTime']) && !empty($data['endTime'])) {
            $start = strtotime($data['startTime']);
            $end   = strtotime($data['endTime']);
            if ($end <= $start) {
                $errors[] = 'End time must be after start time';
            }
        }

        if (!empty($data['date'])) {
            $date = new \DateTimeImmutable($data['date']);
            if ($date < new \DateTimeImmutable('today')) {
                $errors[] = 'Date cannot be in the past';
            }
        }

        if (isset($data['maxPeople']) && ((int)$data['maxPeople'] < 1)) {
            $errors[] = 'Max people must be at least 1';
        }

        return $errors;
    }
}
