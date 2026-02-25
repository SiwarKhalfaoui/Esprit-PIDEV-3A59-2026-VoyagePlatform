<?php

namespace App\Service;

use App\Repository\DestinationRepository;
use App\Repository\AccommodationRepository;

class TravelSearchService
{
    public function __construct(
        private DestinationRepository    $destinationRepo,
        private AccommodationRepository  $accommodationRepo
    ) {}

    public function searchDestinations(?string $q, ?string $country = null, int $limit = 5): array
    {
        $qb = $this->destinationRepo->createQueryBuilder('d');

        if ($q && trim($q) !== '') {
            $qb->andWhere('LOWER(d.name) LIKE :q OR LOWER(d.country) LIKE :q')
               ->setParameter('q', '%' . mb_strtolower(trim($q)) . '%');
        }

        if ($country && trim($country) !== '') {
            $qb->andWhere('LOWER(d.country) LIKE :c')
               ->setParameter('c', '%' . mb_strtolower(trim($country)) . '%');
        }

        $rows = $qb->orderBy('d.name', 'ASC')
                   ->setMaxResults($limit)
                   ->getQuery()
                   ->getResult();

        return array_map(static fn($d) => [
            'id'          => $d->getId(),
            'name'        => $d->getName(),
            'country'     => $d->getCountry(),
            'description' => $d->getDescription(),
        ], $rows);
    }

    public function searchAccommodations(
        ?string $q,
        ?string $type            = null,
        ?string $destinationName = null,
        ?float  $maxPrice        = null,
        int     $limit           = 5
    ): array {
        $qb = $this->accommodationRepo->createQueryBuilder('a')
            ->leftJoin('a.destination', 'd')
            ->addSelect('d');

        if ($q && trim($q) !== '') {
            $qb->andWhere('
                LOWER(a.name) LIKE :q OR
                LOWER(a.address) LIKE :q OR
                LOWER(a.type) LIKE :q OR
                LOWER(d.name) LIKE :q OR
                LOWER(d.country) LIKE :q
            ')
            ->setParameter('q', '%' . mb_strtolower(trim($q)) . '%');
        }

        if ($type && trim($type) !== '') {
            $qb->andWhere('LOWER(a.type) LIKE :t')
               ->setParameter('t', '%' . mb_strtolower(trim($type)) . '%');
        }

        if ($destinationName && trim($destinationName) !== '') {
            $qb->andWhere('LOWER(d.name) LIKE :dn OR LOWER(d.country) LIKE :dn')
               ->setParameter('dn', '%' . mb_strtolower(trim($destinationName)) . '%');
        }

        if ($maxPrice !== null) {
            $qb->andWhere('a.price <= :p')
               ->setParameter('p', $maxPrice);
        }

        $rows = $qb->orderBy('a.price', 'ASC')
                   ->setMaxResults($limit)
                   ->getQuery()
                   ->getResult();

        return array_map(static fn($a) => [
            'id'          => $a->getId(),
            'name'        => $a->getName(),
            'type'        => $a->getType(),
            'address'     => $a->getAddress(),
            'price'       => $a->getPrice(),
            'destination' => $a->getDestination() ? [
                'id'      => $a->getDestination()->getId(),
                'name'    => $a->getDestination()->getName(),
                'country' => $a->getDestination()->getCountry(),
            ] : null,
        ], $rows);
    }
}