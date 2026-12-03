import java.awt.event.KeyEvent;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.Arrays;

import engine.Cooldown;
import engine.Core;
import engine.InputManager;
import screen.Screen;
import screen.TutorialScreen;

/**
 * Press SPACE to start Stage 1 after the tutorial (SCRUM-58). Opens the game window for a moment,
 * because the tutorial draws every frame; it doesn't write any save file.
 */
public final class TutorialStartTest {
    private static int checks;

    private static void check(boolean condition, String message) {
        checks++;
        if (!condition) throw new AssertionError(message);
    }

    private static Field field(Class<?> type, String name) throws Exception {
        Field field = type.getDeclaredField(name);
        field.setAccessible(true);
        return field;
    }

    private static boolean running(TutorialScreen screen) throws Exception {
        return field(Screen.class, "isRunning").getBoolean(screen);
    }

    private static int returnCode(TutorialScreen screen) throws Exception {
        return field(Screen.class, "returnCode").getInt(screen);
    }

    /** A tutorial on its "complete" message, with the start delay over. */
    private static TutorialScreen completed(boolean[] keys) throws Exception {
        TutorialScreen screen = new TutorialScreen(540, 720, 60);
        screen.initialize();
        field(Screen.class, "isRunning").setBoolean(screen, true);
        Cooldown delay = (Cooldown) field(Screen.class, "inputDelay").get(screen);
        field(Cooldown.class, "time").setLong(delay, 0);
        Class<?> stepType = Class.forName("screen.TutorialScreen$Step");
        Object complete = null;
        for (Object step : stepType.getEnumConstants())
            if (step.toString().equals("COMPLETE")) complete = step;
        field(TutorialScreen.class, "step").set(screen, complete);
        return screen;
    }

    public static void main(String[] args) throws Exception {
        Core.getLogger().setUseParentHandlers(false);
        engine.Frame frame = new engine.Frame(540, 720);
        Core.getDrawManager().setFrame(frame);
        boolean[] keys = (boolean[]) field(InputManager.class, "keys").get(null);
        Method update = TutorialScreen.class.getDeclaredMethod("update");
        update.setAccessible(true);
        try {
            Arrays.fill(keys, false);
            TutorialScreen screen = completed(keys);
            update.invoke(screen);
            check(running(screen), "the complete message waits for the player");
            keys[KeyEvent.VK_SPACE] = true;
            update.invoke(screen);
            check(!running(screen) && returnCode(screen) == 2, "a fresh SPACE press starts Stage 1");

            // SPACE is also the fire key: the shot that finished the practice is still held.
            Arrays.fill(keys, false);
            screen = completed(keys);
            field(TutorialScreen.class, "startWasDown").setBoolean(screen, true);
            keys[KeyEvent.VK_SPACE] = true;
            for (int i = 0; i < 5; i++) update.invoke(screen);
            check(running(screen), "SPACE held from the last shot doesn't start Stage 1");
            keys[KeyEvent.VK_SPACE] = false;
            update.invoke(screen);
            keys[KeyEvent.VK_SPACE] = true;
            update.invoke(screen);
            check(!running(screen) && returnCode(screen) == 2, "releasing and pressing SPACE again starts it");

            // SPACE held when the tutorial opens (from the menu) doesn't count either.
            Arrays.fill(keys, false);
            keys[KeyEvent.VK_SPACE] = true;
            screen = completed(keys);
            update.invoke(screen);
            check(running(screen), "SPACE held from the menu doesn't start Stage 1");

            // ENTER no longer starts it; ESC still goes back to the menu.
            Arrays.fill(keys, false);
            screen = completed(keys);
            keys[KeyEvent.VK_ENTER] = true;
            update.invoke(screen);
            check(running(screen), "ENTER doesn't start Stage 1 any more");
            keys[KeyEvent.VK_ENTER] = false;
            keys[KeyEvent.VK_ESCAPE] = true;
            update.invoke(screen);
            check(!running(screen) && returnCode(screen) == 1, "ESC still goes back to the menu");
        } finally {
            Arrays.fill(keys, false);
            frame.dispose();
        }
        System.out.println("TutorialStartTest: " + checks + " checks passed");
        System.exit(0);
    }
}
