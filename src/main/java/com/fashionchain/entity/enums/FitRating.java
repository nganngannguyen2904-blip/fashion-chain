package com.fashionchain.entity.enums;

public enum FitRating {
    RUNS_SMALL("Hơi nhỏ"),
    TRUE_TO_SIZE("Đúng size"),
    RUNS_LARGE("Hơi rộng");

    private final String label;

    FitRating(String label) { this.label = label; }

    public String getLabel() { return label; }
}
