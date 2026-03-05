<?php

namespace App\Service;

use App\Entity\Destination;
use InvalidArgumentException;

class DestinationValidator
{
    public function validate(Destination $destination): void
    {
        // Rule 1: Name must not be empty
        if (empty(trim($destination->getName()))) {
            throw new InvalidArgumentException("Destination name cannot be empty.");
        }

        // Rule 2: Description must be at least 30 characters
        if (strlen((string)$destination->getDescription()) < 30) {
            throw new InvalidArgumentException("Description must be at least 30 characters.");
        }
    }
}