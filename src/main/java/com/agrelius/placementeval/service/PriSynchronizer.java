package com.agrelius.placementeval.service;

import com.agrelius.placementeval.domain.AssessmentBlueprint;
import com.agrelius.placementeval.domain.Attempt;
import com.agrelius.placementeval.domain.PortfolioArtifact;
import com.agrelius.placementeval.domain.PortfolioValidationException;
import com.agrelius.placementeval.domain.ReadinessBand;
import com.agrelius.placementeval.persistence.PlacementRepository;
import com.agrelius.placementeval.scoring.PortfolioEvaluationSummary;
import com.agrelius.placementeval.scoring.PortfolioEvaluator;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * Package-private helper keeping a candidate's latest Attempt PRI synchronized with portfolio updates.
 */
final class PriSynchronizer {

    private PriSynchronizer() {
    }

    static double clampPercentage(double rawPct) {
        double clamped = Math.max(0.0, Math.min(100.0, rawPct));
        return Math.round(clamped * 100.0) / 100.0;
    }

    static Optional<Attempt> recalculateLatestAttemptPri(
            PlacementRepository repository,
            PortfolioEvaluator portfolioEvaluator,
            UUID userId
    ) throws PortfolioValidationException {
        Optional<Attempt> latestOpt = repository.findLatestAttemptByUser(userId);
        if (latestOpt.isEmpty()) {
            return Optional.empty();
        }
        Attempt latest = latestOpt.get();
        Optional<AssessmentBlueprint> blueprintOpt = repository.findBlueprintById(latest.blueprintId());
        if (blueprintOpt.isEmpty()) {
            return Optional.of(latest);
        }
        AssessmentBlueprint blueprint = blueprintOpt.get();
        List<PortfolioArtifact> artifacts = repository.findPortfolioProjectsByUser(userId);
        PortfolioEvaluationSummary summary = portfolioEvaluator.evaluate(artifacts);
        double portfolioPct = summary.portfolioScorePct();
        double rawPri = (latest.testScorePct() * blueprint.testWeightPct() / 100.0)
                + (portfolioPct * blueprint.portfolioWeightPct() / 100.0);
        double compositePri = clampPercentage(rawPri);
        ReadinessBand band = ReadinessBand.fromPri(compositePri);

        repository.updateAttemptPortfolioAndPri(latest.id(), portfolioPct, compositePri, band);
        return repository.findAttemptById(latest.id());
    }
}
