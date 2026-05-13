<?php
namespace App\Service;

use App\Entity\Guide;

class GuideManager
{
    public function validate(Guide $guide): bool
    {
        if (empty($guide->getFirstName())) {
            throw new \InvalidArgumentException('Le prénom du guide est obligatoire');
        }

        if (empty($guide->getLastName())) {
            throw new \InvalidArgumentException('Le nom du guide est obligatoire');
        }

        if (!filter_var($guide->getEmail(), FILTER_VALIDATE_EMAIL)) {
            throw new \InvalidArgumentException('Email du guide invalide');
        }

        return true;
    }
}