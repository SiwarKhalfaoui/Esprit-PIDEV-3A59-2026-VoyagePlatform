<?php

namespace App\Controller\Api;

use App\Entity\Transport;
use App\Entity\TransportSchedule;
use Doctrine\ORM\EntityManagerInterface;
use Symfony\Bundle\FrameworkBundle\Controller\AbstractController;
use Symfony\Component\HttpFoundation\JsonResponse;
use Symfony\Component\HttpFoundation\Request;
use Symfony\Component\Routing\Annotation\Route;

#[Route('/api/transports', name: 'api_transport_')]
class TransportApiController extends AbstractController
{
    private function checkToken(Request $req): bool
    {
        return $req->headers->get('X-API-TOKEN') === 'pidev2025';
    }

    private function serialize(Transport $t): array
    {
        $schedules = [];
        foreach ($t->getSchedules() as $s) {
            $schedules[] = [
                'id'             => $s->getId(),
                'departureDate'  => $s->getDepartureDate()?->format('Y-m-d'),
                'departureTime'  => $s->getDepartureTime()?->format('H:i:s'),
                'arrivalTime'    => $s->getArrivalTime()?->format('H:i:s'),
                'availableSeats' => $s->getAvailableSeats(),
                'status'         => $s->getStatus(),
            ];
        }

        return [
            'id'              => $t->getId(),
            'type'            => $t->getType(),
            'companyName'     => $t->getCompanyName(),
            'departureCity'   => $t->getDepartureCity(),
            'arrivalCity'     => $t->getArrivalCity(),
            'price'           => $t->getPrice(),
            'durationMinutes' => $t->getDurationMinutes(),
            'availableSeats'  => $t->getAvailableSeats(),
            'description'     => $t->getDescription(),
            'amenities'       => $t->getAmenities() ?? [],
            'imageName'       => $t->getImageName(),
            'updatedAt'       => $t->getUpdatedAt()?->format('Y-m-d\TH:i:s'),
            'createdAt'       => $t->getCreatedAt()?->format('Y-m-d\TH:i:s'),
            'schedules'       => $schedules,
        ];
    }

    #[Route('', name: 'list', methods: ['GET'])]
    public function list(Request $request, EntityManagerInterface $em): JsonResponse
    {
        $since = $request->query->get('since');
        $repo  = $em->getRepository(Transport::class);

        if ($since) {
            $date = new \DateTime($since);
            $transports = $repo->createQueryBuilder('t')
                ->where('t.updatedAt >= :since OR t.updatedAt IS NULL')
                ->setParameter('since', $date)
                ->getQuery()->getResult();
        } else {
            $transports = $repo->findAll();
        }

        return new JsonResponse(array_map([$this, 'serialize'], $transports));
    }

    #[Route('/{id}', name: 'show', methods: ['GET'])]
    public function show(Transport $transport): JsonResponse
    {
        return new JsonResponse($this->serialize($transport));
    }

    #[Route('', name: 'create', methods: ['POST'])]
    public function create(Request $request, EntityManagerInterface $em): JsonResponse
    {
        if (!$this->checkToken($request)) {
            return new JsonResponse(['error' => 'Unauthorized'], 401);
        }

        $data = json_decode($request->getContent(), true);
        if (!$data) {
            return new JsonResponse(['error' => 'Invalid JSON'], 400);
        }

        $transport = new Transport();
        $transport->setType($data['type'] ?? 'bus');
        $transport->setCompanyName($data['companyName'] ?? '');
        $transport->setDepartureCity($data['departureCity'] ?? '');
        $transport->setArrivalCity($data['arrivalCity'] ?? '');
        $transport->setPrice((string)($data['price'] ?? '0'));
        $transport->setAvailableSeats((int)($data['availableSeats'] ?? 0));
        $transport->setDurationMinutes($data['durationMinutes'] ?? null);
        $transport->setDescription($data['description'] ?? null);
        $transport->setAmenities($data['amenities'] ?? []);
        $transport->setUpdatedAt(new \DateTimeImmutable());

        $em->persist($transport);
        $em->flush();

        return new JsonResponse(['id' => $transport->getId(), 'status' => 'created'], 201);
    }

    #[Route('/{id}', name: 'update', methods: ['PUT'])]
    public function update(Transport $transport, Request $request, EntityManagerInterface $em): JsonResponse
    {
        if (!$this->checkToken($request)) {
            return new JsonResponse(['error' => 'Unauthorized'], 401);
        }

        $data = json_decode($request->getContent(), true);
        if (!$data) {
            return new JsonResponse(['error' => 'Invalid JSON'], 400);
        }

        if (isset($data['type']))            $transport->setType($data['type']);
        if (isset($data['companyName']))     $transport->setCompanyName($data['companyName']);
        if (isset($data['departureCity']))   $transport->setDepartureCity($data['departureCity']);
        if (isset($data['arrivalCity']))     $transport->setArrivalCity($data['arrivalCity']);
        if (isset($data['price']))           $transport->setPrice((string)$data['price']);
        if (isset($data['availableSeats']))  $transport->setAvailableSeats((int)$data['availableSeats']);
        if (isset($data['durationMinutes'])) $transport->setDurationMinutes($data['durationMinutes']);
        if (isset($data['description']))     $transport->setDescription($data['description']);
        if (isset($data['amenities']))       $transport->setAmenities($data['amenities']);
        $transport->setUpdatedAt(new \DateTimeImmutable());

        $em->flush();

        return new JsonResponse(['status' => 'updated']);
    }

    #[Route('/{id}', name: 'delete', methods: ['DELETE'])]
    public function delete(Transport $transport, Request $request, EntityManagerInterface $em): JsonResponse
    {
        if (!$this->checkToken($request)) {
            return new JsonResponse(['error' => 'Unauthorized'], 401);
        }

        $em->remove($transport);
        $em->flush();

        return new JsonResponse(['status' => 'deleted']);
    }
}