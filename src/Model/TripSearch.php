<?php

namespace App\Model;

use DateTimeImmutable;

class TripSearch
{
    public ?string $q = null;                 // mot-clé destination
    public ?float $minPrice = null;
    public ?float $maxPrice = null;
    public ?DateTimeImmutable $startFrom = null; // date de début >=
    public ?DateTimeImmutable $endTo = null;     // date de fin   <=
    public ?string $sort = null;              // 'price' | 'startDate' | 'endDate'
    public ?string $direction = null;         // 'asc' | 'desc'
    public int $page = 1;                     // pagination (si KnpPaginator)
}