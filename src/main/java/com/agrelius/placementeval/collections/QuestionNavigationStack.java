package com.agrelius.placementeval.collections;

import java.util.Arrays;

/**
 * Explicit 1D array-backed LIFO stack tracking assessment question navigation history
 * with safe underflow handling.
 */
public final class QuestionNavigationStack {

    private static final int DEFAULT_CAPACITY = 16;

    private int[] indices;
    private int top;

    public QuestionNavigationStack() {
        this(DEFAULT_CAPACITY);
    }

    public QuestionNavigationStack(int initialCapacity) {
        if (initialCapacity < 1) {
            throw new IllegalArgumentException("initialCapacity must be at least 1");
        }
        this.indices = new int[initialCapacity];
        this.top = 0;
    }

    public void push(int questionIndex) {
        if (questionIndex < 0) {
            throw new IllegalArgumentException("questionIndex must be non-negative: " + questionIndex);
        }
        if (top == indices.length) {
            indices = Arrays.copyOf(indices, indices.length * 2);
        }
        indices[top++] = questionIndex;
    }

    /**
     * Pushes a question index only if it differs from the current top entry.
     */
    public void pushIfDistinct(int questionIndex) {
        if (top > 0 && indices[top - 1] == questionIndex) {
            return;
        }
        push(questionIndex);
    }

    public int pop() {
        if (isEmpty()) {
            return -1;
        }
        return indices[--top];
    }

    public int popOrDefault(int fallback) {
        return isEmpty() ? fallback : indices[--top];
    }

    public int peek() {
        if (isEmpty()) {
            return -1;
        }
        return indices[top - 1];
    }

    public boolean isEmpty() {
        return top == 0;
    }

    public int size() {
        return top;
    }

    public void clear() {
        top = 0;
    }
}
