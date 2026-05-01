<?php

namespace App\Tests\Service;

use App\Entity\User;
use App\Service\UserValidator;
use PHPUnit\Framework\TestCase;

class UserValidatorTest extends TestCase
{
    private UserValidator $validator;

    protected function setUp(): void
    {
        $this->validator = new UserValidator();
    }

    /** Règle métier : un utilisateur avec nom, email valide et mot de passe OK doit être accepté. */
    public function testValidUser(): void
    {
        $user = new User();
        $user->setLastName('Dupont');
        $user->setFirstName('Jean');
        $user->setEmail('jean.dupont@gmail.com');
        $user->setPassword('MotDePasse123');

        $this->assertTrue($this->validator->validate($user));
    }

    /** Règle métier : le nom est obligatoire. */
    public function testUserWithoutName(): void
    {
        $this->expectException(\InvalidArgumentException::class);
        $this->expectExceptionMessage('Le nom est obligatoire');

        $user = new User();
        $user->setLastName('');
        $user->setFirstName('Jean');
        $user->setEmail('test@gmail.com');
        $user->setPassword('MotDePasse123');

        $this->validator->validate($user);
    }

    /** Règle métier : l'email doit être valide. */
    public function testUserWithInvalidEmail(): void
    {
        $this->expectException(\InvalidArgumentException::class);
        $this->expectExceptionMessage('L\'email est invalide');

        $user = new User();
        $user->setLastName('Test');
        $user->setFirstName('User');
        $user->setEmail('email_invalide');
        $user->setPassword('MotDePasse123');

        $this->validator->validate($user);
    }

    /** Règle métier : le mot de passe doit faire au moins 6 caractères. */
    public function testUserWithShortPassword(): void
    {
        $this->expectException(\InvalidArgumentException::class);
        $this->expectExceptionMessage('Le mot de passe doit contenir au moins 6 caractères');

        $user = new User();
        $user->setLastName('Test');
        $user->setFirstName('User');
        $user->setEmail('test@gmail.com');
        $user->setPassword('12345');

        $this->validator->validate($user);
    }
}
