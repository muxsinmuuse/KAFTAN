package com.kaftan.game;

/** Xisaabinta dhibcaha (Java). Jawaab sax ah = 10 dhibcood, ma jiro bonus xawaare. */
public final class ScoreCalculator {
    public static final int POINTS_PER_CORRECT = 10;
    public static final int QUESTIONS_PER_ROUND = 10;
    public static final int EXTRA_QUESTIONS = 3;
    public static final int OFFLINE_SECONDS = 10;
    public static final int QUESTION_SECONDS = 15;

    private ScoreCalculator() {}

    public static int pointsFor(boolean correct) {
        return correct ? POINTS_PER_CORRECT : 0;
    }

    public static int maxRoundScore() {
        return QUESTIONS_PER_ROUND * POINTS_PER_CORRECT;
    }
}
