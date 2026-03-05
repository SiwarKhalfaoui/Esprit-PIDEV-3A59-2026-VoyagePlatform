<?php

namespace App\Tests\Service;

use PHPUnit\Framework\TestCase;
use App\Entity\Destination;
use App\Service\DestinationValidator;
use InvalidArgumentException;

class DestTest extends TestCase
{
    private DestinationValidator $validator;

    protected function setUp(): void
    {
        $this->validator = new DestinationValidator();
    }

    //Valid destination 
    public function testValidDestination(): void
    {
        $destination = new Destination();
        $destination->setName("Paris");
        $destination->setCountry("France");
        $destination->setDescription("This is a beautiful destination with many attractions.");

        $this->validator->validate($destination);

        $this->assertTrue(true);
    }

    public function testEmptyNameThrowsException(): void
    {
        $destination = new Destination();
        $destination->setName("");
        $destination->setCountry("France");
        $destination->setDescription("This description is long enough to pass validation.");

        $this->expectException(InvalidArgumentException::class);

        $this->validator->validate($destination);
    }

    //Description too short 
    public function testDescriptionTooShort(): void
    {
        $destination = new Destination();
        $destination->setName("Rome");
        $destination->setCountry("Italy");
        $destination->setDescription("Too short");

        $this->expectException(InvalidArgumentException::class);

        $this->validator->validate($destination);
    }
}