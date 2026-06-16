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

        // ✅ Fixed: was 0-5, all forms use 0-100
        if ($recommendation->getScore() < 0 || $recommendation->getScore() > 100) {
            throw new \InvalidArgumentException('Score must be between 0 and 100');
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

        // ✅ Fixed: comment is now nullable, so only validate if provided
        if ($feedback->getComment() !== null && strlen($feedback->getComment()) > 255) {
            throw new \InvalidArgumentException('Comment cannot exceed 255 characters');
        }

        return true;
    }
}