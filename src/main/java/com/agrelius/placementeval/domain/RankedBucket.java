package com.agrelius.placementeval.domain;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

/**
 * Bounded generic container maintaining comparable items in deterministic ranked order.
 */
public final class RankedBucket<T extends Comparable<T>> {

    private final List<T> items = new ArrayList<>();
    private final Comparator<T> comparator;

    private RankedBucket(Comparator<T> comparator) {
        this.comparator = Objects.requireNonNull(comparator, "comparator must not be null");
    }

    public static <T extends Comparable<T>> RankedBucket<T> natural() {
        return new RankedBucket<>(new Comparator<T>() {
            @Override
            public int compare(T left, T right) {
                return left.compareTo(right);
            }
        });
    }

    public static <T extends Comparable<T>> RankedBucket<T> descending() {
        return new RankedBucket<>(new Comparator<T>() {
            @Override
            public int compare(T left, T right) {
                return right.compareTo(left);
            }
        });
    }

    public void add(T item) {
        items.add(Objects.requireNonNull(item, "RankedBucket item must not be null"));
    }

    public void addAll(Collection<T> additions) {
        Objects.requireNonNull(additions, "additions must not be null");
        for (T item : additions) {
            add(item);
        }
    }

    public int size() {
        return items.size();
    }

    public boolean isEmpty() {
        return items.isEmpty();
    }

    public List<T> sortedItems() {
        List<T> copy = new ArrayList<>(items);
        Collections.sort(copy, comparator);
        return Collections.unmodifiableList(copy);
    }

    public Optional<T> top() {
        if (items.isEmpty()) {
            return Optional.empty();
        }
        return Optional.of(sortedItems().get(0));
    }

    public List<T> topN(int limit) {
        if (limit < 0) {
            throw new IllegalArgumentException("limit must be non-negative");
        }
        List<T> sorted = sortedItems();
        int count = Math.min(limit, sorted.size());
        return Collections.unmodifiableList(new ArrayList<>(sorted.subList(0, count)));
    }
}
