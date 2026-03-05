<?php

namespace App\Service;

use App\Entity\Recommendation;
use App\Entity\RecommendationFeedback;

class RecommendationManager
{
    public function validateRecommendation(Recommendation $recommendation): bool
    {
        if (!$recommendation->getUser()) {
            throw new \InvalidArgumentException('User is required');
        }

        if (!$recommendation->getDestination()) {
            throw new \InvalidArgumentException('Destination is required');
        }

        if ($recommendation->getScore() < 0 || $recommendation->getScore() > 5) {
            throw new \InvalidArgumentException('Score must be between 0 and 5');
        }

        if (empty($recommendation->getReason())) {
            throw new \InvalidArgumentException('Reason is required');
        }

        return true;
    }

    public function validateFeedback(RecommendationFeedback $feedback): bool
    {
        if (!$feedback->getRecommendation()) {
            throw new \InvalidArgumentException('Recommendation is required');
        }

        if (!$feedback->getUser()) {
            throw new \InvalidArgumentException('User is required');
        }

        if (empty($feedback->getComment())) {
            throw new \InvalidArgumentException('Comment is required');
        }

        return true;
    }
}