<?php

namespace App\Service;

use App\Repository\AccommodationRepository;
use App\Repository\DestinationRepository;

class TravelSearchService
{
    public function __construct(
        private DestinationRepository $destinationRepo,
        private AccommodationRepository $accommodationRepo
    ) {
    }

    /**
     * Search destinations by query and/or country
     */
    public function searchDestinations(?string $q, ?string $country, int $limit = 10): array
    {
        $qb = $this->destinationRepo->createQueryBuilder('d');

        $conditions = [];
        $params = [];

        if ($q !== null && trim($q) !== '') {
            $conditions[] = 'LOWER(d.name) LIKE :q OR LOWER(d.description) LIKE :q';
            $params['q'] = '%' . mb_strtolower(trim($q)) . '%';
        }

        if ($country !== null && trim($country) !== '') {
            $conditions[] = 'LOWER(d.country) LIKE :country';
            $params['country'] = '%' . mb_strtolower(trim($country)) . '%';
        }

        if (!empty($conditions)) {
            $qb->where(implode(' OR ', $conditions));
            foreach ($params as $key => $value) {
                $qb->setParameter($key, $value);
            }
        }

        $qb->setMaxResults($limit);
        $results = $qb->getQuery()->getResult();

        return array_map(fn($d) => [
            'id'          => $d->getId(),
            'name'        => $d->getName(),
            'country'     => $d->getCountry(),
            'description' => $d->getDescription(),
            'slug'        => $d->getSlug(),
        ], $results);
    }

    /**
     * Search accommodations by query, type, destination name, and/or max price
     */
    public function searchAccommodations(
    ?string $q,
    ?string $type,
    ?string $destinationName,
    ?float $maxPrice,
    int $limit = 10
): array {
    $qb = $this->accommodationRepo->createQueryBuilder('a')
        ->leftJoin('a.destination', 'd')
        ->leftJoin('a.rooms', 'r')
        ->addSelect('d')
        ->addSelect('r');

    $conditions = [];
    $params = [];

    if ($q !== null && trim($q) !== '') {
        // ✅ removed a.description (it doesn't exist in your entity)
        $conditions[] = '(LOWER(a.name) LIKE :q OR LOWER(a.address) LIKE :q)';
        $params['q'] = '%' . mb_strtolower(trim($q)) . '%';
    }

    if ($type !== null && trim($type) !== '') {
        $conditions[] = 'LOWER(a.type) LIKE :type';
        $params['type'] = '%' . mb_strtolower(trim($type)) . '%';
    }

    if ($destinationName !== null && trim($destinationName) !== '') {
        $conditions[] = 'LOWER(d.name) LIKE :destName';
        $params['destName'] = '%' . mb_strtolower(trim($destinationName)) . '%';
    }

    if ($maxPrice !== null && $maxPrice > 0) {
        $conditions[] = 'a.price <= :maxPrice';
        $params['maxPrice'] = $maxPrice;
    }

    if (!empty($conditions)) {
        $qb->where(implode(' OR ', $conditions));
        foreach ($params as $key => $value) {
            $qb->setParameter($key, $value);
        }
    }

    $qb->setMaxResults($limit);
    $results = $qb->getQuery()->getResult();

    return array_map(function ($a) {
        $destination = $a->getDestination();
        $rooms = [];

        foreach ($a->getRooms() as $room) {
            $rooms[] = [
                'id'          => $room->getId(),
                'roomnumber'  => $room->getRoomnumber(),
                'capacity'    => $room->getCapacity(),
                'price'       => $room->getPrice(),
                'isAvailable' => $room->isAvailable(),
            ];
        }

        return [
            'id'          => $a->getId(),
            'name'        => $a->getName(),
            'type'        => $a->getType(),
            'price'       => $a->getPrice(),
            'address'     => $a->getAddress(),
            // ✅ keep key but set null since entity has no description
            'description' => null,
            'slug'        => $a->getSlug(),
            'destination' => $destination ? [
                'id'   => $destination->getId(),
                'name' => $destination->getName(),
                'slug' => $destination->getSlug(),
            ] : null,
            'rooms'       => $rooms,
        ];
    }, $results);
}
}