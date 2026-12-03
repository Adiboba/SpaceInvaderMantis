package cardsystem.tests;

final class CardTestSupport {
    private static int checks;
    private CardTestSupport() { }

    static void check(boolean condition, String message) {
        checks++;
        if (!condition) throw new AssertionError(message);
    }

    static void close(double actual, double expected, String message) {
        check(Math.abs(actual - expected) < 0.000001,
                message + " (expected " + expected + ", got " + actual + ")");
    }

    static int checks() { return checks; }
    static void print(String suite) { System.out.println(suite + ": " + checks + " checks passed."); }
}
