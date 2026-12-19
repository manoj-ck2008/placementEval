package com.agrelius.placementeval.collections;

import com.agrelius.placementeval.domain.MasteryStatus;
import com.agrelius.placementeval.domain.TopicDomain;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Iterator;
import java.util.LinkedList;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import com.agrelius.placementeval.scoring.ReviewEntry;
import com.agrelius.placementeval.scoring.ReviewFilterMode;

/**
 * Filters Solution Review entries using an explicit Iterator over a LinkedList buffer.
 */
public final class SolutionReviewFilter {

    /**
     * Filters entries by the active ReviewFilterMode using an explicit Iterator.
     */
    public List<ReviewEntry> filter(
            List<ReviewEntry> entries,
            ReviewFilterMode mode,
            Set<TopicDomain> weakTopics
    ) {
        Objects.requireNonNull(entries, "entries must not be null");
        ReviewFilterMode effectiveMode = mode != null ? mode : ReviewFilterMode.ALL;
        Set<TopicDomain> effectiveWeakTopics = weakTopics != null ? weakTopics : Collections.emptySet();

        LinkedList<ReviewEntry> buffer = new LinkedList<>(entries);
        Iterator<ReviewEntry> iterator = buffer.iterator();
        while (iterator.hasNext()) {
            ReviewEntry entry = iterator.next();
            if (!matches(entry, effectiveMode, effectiveWeakTopics)) {
                iterator.remove();
            }
        }
        return Collections.unmodifiableList(new ArrayList<>(buffer));
    }

    /**
     * Overloaded convenience method inferring weak topics from each entry's resolved MasteryStatus.
     */
    public List<ReviewEntry> filter(List<ReviewEntry> entries, ReviewFilterMode mode) {
        return filter(entries, mode, Collections.emptySet());
    }

    private static boolean matches(ReviewEntry entry, ReviewFilterMode mode, Set<TopicDomain> weakTopics) {
        switch (mode) {
            case ALL:
                return true;
            case INCORRECT:
                return !entry.correct();
            case FLAGGED:
                return entry.flagged();
            case WEAK_TOPICS:
                return weakTopics.contains(entry.topicDomain())
                        || entry.topicMasteryStatus() == MasteryStatus.WEAKNESS;
            default:
                return false;
        }
    }
}
