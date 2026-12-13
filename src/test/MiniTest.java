package sudoku.test;

public final class MiniTest {

    public static final String PART = "P5";

    private static int passed = 0;
    private static int failed = 0;
    private static int suitePassed = 0;
    private static int suiteFailed = 0;
    private static String suiteName = "(no suite)";

    private MiniTest() {
        // helper class, not instantiated
    }

    public static void suite(String name) {
        suiteName = name;
        suitePassed = 0;
        suiteFailed = 0;
        System.out.println();
        System.out.println("== " + name);
    }

    public static boolean check(String name, boolean ok) {
        return report(name, ok, "");
    }

    public static boolean check(String name, boolean ok, String detail) {
        return report(name, ok, detail);
    }

    public static boolean checkEquals(String name, Object expected, Object actual) {
        boolean ok = (expected == null) ? (actual == null) : expected.equals(actual);
        return report(name, ok, ok ? "" : "expected <" + expected + "> but was <" + actual + ">");
    }

    public static boolean checkThrows(String name, Class<? extends Throwable> expected, Runnable body) {
        try {
            body.run();
        } catch (Throwable t) {
            if (expected.isInstance(t)) {
                return report(name, true, "");
            }
            return report(name, false,
                    "threw " + t.getClass().getName() + " instead of " + expected.getSimpleName());
        }
        return report(name, false, "nothing was thrown, expected " + expected.getSimpleName());
    }


    public static boolean checkThrowsAny(String name, Runnable body) {
        try {
            body.run();
        } catch (Throwable t) {
            return report(name, true, "");
        }
        return report(name, false, "nothing was thrown, expected an exception");
    }

    public static boolean checkNoThrow(String name, Runnable body) {
        try {
            body.run();
            return report(name, true, "");
        } catch (Throwable t) {
            return report(name, false, "threw " + t);
        }
    }


    public static boolean summary() {
        System.out.println("-- " + suiteName + ": " + suitePassed + " passed, " + suiteFailed + " failed");
        return suiteFailed == 0;
    }


    public static int passedCount() {
        return passed;
    }


    public static int failedCount() {
        return failed;
    }

    public static boolean allPassed() {
        return failed == 0;
    }

    private static boolean report(String name, boolean ok, String detail) {
        if (ok) {
            passed++;
            suitePassed++;
            System.out.println("PASS [" + PART + "] " + name);
        } else {
            failed++;
            suiteFailed++;
            System.out.println("FAIL [" + PART + "] " + name + (detail.isEmpty() ? "" : "  -> " + detail));
        }
        return ok;
    }
}
