package com.kaftan.game;

/** Xisaabinta dhibcaha (Java). */
public final class ScoreCalculator {
    public static final int BASE_POINTS = 10;
    public static final int MAX_BONUS = 5;
    public static final int QUESTIONS_PER_ROUND = 10;
    public static final int QUESTION_SECONDS = 15;

    private ScoreCalculator() {}

    /** Jawaab sax ah = 10 + bonus xawaare (ugu badnaan 5). */
    public static int pointsFor(boolean correct, int secondsLeft) {
        if (!correct) return 0;
        int s = Math.max(0, Math.min(QUESTION_SECONDS, secondsLeft));
        int bonus = Math.min(MAX_BONUS, s / 3);
        return BASE_POINTS + bonus;
    }

    public static int maxRoundScore() {
        return QUESTIONS_PER_ROUND * (BASE_POINTS + MAX_BONUS);
    }
}
