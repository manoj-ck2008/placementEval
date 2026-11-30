package com.agrelius.placementeval.domain;

/**
 * Generic immutable key-value pair utility.
 */
public record Pair<K, V>(K key, V value) {

    public static <K, V> Pair<K, V> of(K key, V value) {
        return new Pair<>(key, value);
    }
}
