package com.womenshield.app.utils;

import java.util.ArrayDeque;
import java.util.Deque;

public class VolumePatternDetector {
    public interface OnPatternMatched {
        void onMatched();
    }

    private final int requiredPresses = 3;
    private final long windowMs = 1500L;
    private final Deque<Long> timestamps = new ArrayDeque<>();
    private final OnPatternMatched listener;

    public VolumePatternDetector(OnPatternMatched listener) {
        this.listener = listener;
    }

    public void onVolumeKeyPressed() {
        long now = System.currentTimeMillis();
        while (!timestamps.isEmpty() && now - timestamps.peekFirst() > windowMs) {
            timestamps.pollFirst();
        }
        timestamps.addLast(now);
        if (timestamps.size() >= requiredPresses) {
            timestamps.clear();
            listener.onMatched();
        }
    }
}
