package com.agrelius.placementeval.interfaces;

import com.agrelius.placementeval.domain.AttemptResponse;
import com.agrelius.placementeval.domain.DifficultyTier;
import com.agrelius.placementeval.exceptions.InvalidRubricWeightException;

/**
 * Contract for difficulty-weighted gradable assessment items.
 * Demonstrates Java default, static, and private interface methods.
 */
public interface WeightedGradable {

    double baseWeight();

    DifficultyTier difficultyTier();

    double negativePenalty();

    double evaluate(AttemptResponse response);

    /**
     * Validates that base weight is strictly positive and negative penalty is non-negative.
     */
    static void validateWeights(double baseWeight, double negativePenalty) throws InvalidRubricWeightException {
        if (!Double.isFinite(baseWeight) || baseWeight <= 0.0) {
            throw new InvalidRubricWeightException("baseWeight must be finite and greater than zero: " + baseWeight);
        }
        if (!Double.isFinite(negativePenalty) || negativePenalty < 0.0) {
            throw new InvalidRubricWeightException("negativePenalty must be finite and non-negative: " + negativePenalty);
        }
    }

    /**
     * Rounds a raw weighted score to three decimal places for deterministic persistence.
     */
    static double roundScore(double rawScore) {
        return Math.round(rawScore * 1000.0) / 1000.0;
    }

    default double maxWeightedScore() {
        return roundScore(scaleByDifficulty(baseWeight()));
    }

    default double weightedPenalty() {
        return roundScore(scaleByDifficulty(negativePenalty()));
    }

    default double clampWeightedScore(double rawScore) {
        return clamp(rawScore, -weightedPenalty(), maxWeightedScore());
    }

    private double scaleByDifficulty(double rawWeight) {
        return rawWeight * difficultyTier().multiplier();
    }

    private static double clamp(double value, double min, double max) {
        return Math.max(min, Math.min(max, value));
    }
}
