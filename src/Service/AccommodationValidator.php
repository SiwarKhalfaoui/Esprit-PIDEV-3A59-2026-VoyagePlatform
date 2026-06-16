<?php

namespace App\Service;

use App\Entity\Accommodation;
use InvalidArgumentException;

class AccommodationValidator
{
    public function validate(Accommodation $accommodation): void
    {
        // Rule 1: Name must not be empty
        if (empty(trim((string) $accommodation->getName()))) {
            throw new InvalidArgumentException("Accommodation name cannot be empty.");
        }

        // Rule 2: Destination must not be null
        if ($accommodation->getDestination() === null) {
            throw new InvalidArgumentException("Accommodation must belong to a destination.");
        }
    }
}