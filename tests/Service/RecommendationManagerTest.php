<?php

namespace App\Tests\Service;

use App\Entity\Recommendation;
use App\Entity\RecommendationFeedback;
use App\Entity\User;
use App\Entity\Destination;
use App\Service\RecommendationManager;
use PHPUnit\Framework\TestCase;

class RecommendationManagerTest extends TestCase
{
    public function testValidRecommendation()
    {
        $user = new User();
        $destination = new Destination();

        $recommendation = new Recommendation();
        $recommendation->setUser($user);
        $recommendation->setDestination($destination);
        $recommendation->setScore(4.5);
        $recommendation->setReason('Excellent place');
        $recommendation->setCreatedAt(new \DateTimeImmutable());

        $manager = new RecommendationManager();

        $this->assertTrue($manager->validateRecommendation($recommendation));
    }

    public function testRecommendationWithInvalidScore()
    {
        $this->expectException(\InvalidArgumentException::class);

        $user = new User();
        $destination = new Destination();

        $recommendation = new Recommendation();
        $recommendation->setUser($user);
        $recommendation->setDestination($destination);
        $recommendation->setScore(10);
        $recommendation->setReason('Bad score');
        $recommendation->setCreatedAt(new \DateTimeImmutable());

        $manager = new RecommendationManager();
        $manager->validateRecommendation($recommendation);
    }

    public function testRecommendationWithoutReason()
    {
        $this->expectException(\InvalidArgumentException::class);

        $user = new User();
        $destination = new Destination();

        $recommendation = new Recommendation();
        $recommendation->setUser($user);
        $recommendation->setDestination($destination);
        $recommendation->setScore(3);
        $recommendation->setCreatedAt(new \DateTimeImmutable());

        $manager = new RecommendationManager();
        $manager->validateRecommendation($recommendation);
    }

    public function testValidFeedback()
    {
        $user = new User();
        $destination = new Destination();

        $recommendation = new Recommendation();
        $recommendation->setUser($user);
        $recommendation->setDestination($destination);
        $recommendation->setScore(4);
        $recommendation->setReason('Nice');
        $recommendation->setCreatedAt(new \DateTimeImmutable());

        $feedback = new RecommendationFeedback();
        $feedback->setRecommendation($recommendation);
        $feedback->setUser($user);
        $feedback->setComment('I agree');
        $feedback->setLiked(true);
        $feedback->setCreatedAt(new \DateTimeImmutable());

        $manager = new RecommendationManager();

        $this->assertTrue($manager->validateFeedback($feedback));
    }

    public function testFeedbackWithoutComment()
    {
        $this->expectException(\InvalidArgumentException::class);

        $user = new User();
        $destination = new Destination();

        $recommendation = new Recommendation();
        $recommendation->setUser($user);
        $recommendation->setDestination($destination);
        $recommendation->setScore(4);
        $recommendation->setReason('Nice');
        $recommendation->setCreatedAt(new \DateTimeImmutable());

        $feedback = new RecommendationFeedback();
        $feedback->setRecommendation($recommendation);
        $feedback->setUser($user);
        $feedback->setLiked(true);
        $feedback->setCreatedAt(new \DateTimeImmutable());

        $manager = new RecommendationManager();
        $manager->validateFeedback($feedback);
    }
}