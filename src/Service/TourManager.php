<?php
namespace App\Service;

use App\Entity\Tour;

class TourManager
{
    public function validate(Tour $tour): bool
    {
        if (empty($tour->getTitle())) {
            throw new \InvalidArgumentException('Le titre du tour est obligatoire');
        }

        if ($tour->getPrice() === null || (float)$tour->getPrice() <= 0) {
            throw new \InvalidArgumentException('Le prix doit être supérieur à zéro');
        }

        return true;
    }
}