<?php

namespace App\Service;

use App\Entity\User;

/**
 * Service métier : validation des règles applicatives sur l'entité User.
 * Règles métier :
 * 1. Le nom de l'utilisateur est obligatoire
 * 2. L'email doit être valide
 * 3. Le mot de passe doit contenir au moins 6 caractères (si renseigné)
 */
class UserValidator
{
    public function validate(User $user): bool
    {
        if (empty(trim((string) $user->getLastName()))) {
            throw new \InvalidArgumentException('Le nom est obligatoire');
        }

        $email = $user->getEmail();
        if ($email === null || $email === '' || !filter_var($email, FILTER_VALIDATE_EMAIL)) {
            throw new \InvalidArgumentException('L\'email est invalide');
        }

        $password = $user->getPassword();
        if ($password !== null && $password !== '' && strlen($password) < 6) {
            throw new \InvalidArgumentException('Le mot de passe doit contenir au moins 6 caractères');
        }

        return true;
    }
}
