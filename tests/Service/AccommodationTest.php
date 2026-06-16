<?php

namespace App\Tests\Service;

use PHPUnit\Framework\TestCase;
use App\Entity\Accommodation;
use App\Entity\Destination;
use App\Service\AccommodationValidator;
use InvalidArgumentException;

class AccommodationTest extends TestCase
{
    private AccommodationValidator $validator;

    protected function setUp(): void
    {
        $this->validator = new AccommodationValidator();
    }

    // ✅ Valid accommodation
    public function testValidAccommodation(): void
    {
        $destination = new Destination();
        $destination->setName("Paris");
        $destination->setCountry("France");

        $accommodation = new Accommodation();
        $accommodation->setName("Luxury Hotel");
        $accommodation->setDestination($destination);

        $this->validator->validate($accommodation);

        $this->assertTrue(true);
    }

    // ✅ Name empty => exception
    public function testEmptyNameThrowsException(): void
    {
        $destination = new Destination();
        $destination->setName("Rome");
        $destination->setCountry("Italy");

        $accommodation = new Accommodation();
        $accommodation->setName("");
        $accommodation->setDestination($destination);

        $this->expectException(InvalidArgumentException::class);

        $this->validator->validate($accommodation);
    }

    // ✅ Destination null => exception
    public function testDestinationNullThrowsException(): void
    {
        $accommodation = new Accommodation();
        $accommodation->setName("Hotel Test");

        $this->expectException(InvalidArgumentException::class);

        $this->validator->validate($accommodation);
    }
}