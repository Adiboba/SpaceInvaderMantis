import java.awt.event.KeyEvent;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.Arrays;

import engine.Core;
import engine.GameSettings;
import engine.GameState;
import engine.InputManager;
import engine.soundEngine.SoundManager;
import screen.GameScreen;

/**
 * Auto-pause when the game window loses focus (SCRUM-57). Drives a real GameScreen without a window,
 * like PauseShootingTest, and doesn't write any save file.
 */
public final class AutoPauseTest {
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

    private static boolean paused(GameScreen screen) throws Exception {
        return (Boolean) field(GameScreen.class, "paused").get(screen);
    }

    private static GameScreen newLevel() throws Exception {
        GameScreen screen = new GameScreen(new GameState(1, 0, 3, 0, 0, 0),
                new GameSettings(5, 2, 60, 2000), false, 448, 520, 60);
        screen.initialize();
        return screen;
    }

    public static void main(String[] args) throws Exception {
        Core.getLogger().setUseParentHandlers(false);
        SoundManager.getInstance().setMuted(true);
        InputManager input = Core.getInputManager();
        boolean[] keys = (boolean[]) field(InputManager.class, "keys").get(null);
        Method handlePause = GameScreen.class.getDeclaredMethod("handlePauseInput");
        handlePause.setAccessible(true);
        Arrays.fill(keys, false);
        input.consumeFocusLost();

        // Focus lost during a level opens the pause menu.
        GameScreen screen = newLevel();
        check(!(Boolean) handlePause.invoke(screen) && !paused(screen), "a level starts unpaused");
        input.windowFocusLost();
        check((Boolean) handlePause.invoke(screen) && paused(screen), "losing focus opens the pause menu");
        check(field(GameScreen.class, "pauseSelection").get(screen).toString().equals("RESUME"),
                "the cursor starts on Resume");

        // Coming back doesn't resume by itself.
        for (int i = 0; i < 5; i++) handlePause.invoke(screen);
        check(paused(screen), "the game stays paused when focus comes back");

        // Losing focus again while already paused keeps it paused (it never toggles back).
        input.windowFocusLost();
        handlePause.invoke(screen);
        check(paused(screen), "losing focus while paused doesn't resume the game");

        // Keys held when focus was lost are let go, so the ship doesn't keep moving or shooting.
        keys[KeyEvent.VK_RIGHT] = true;
        keys[KeyEvent.VK_SPACE] = true;
        input.windowFocusLost();
        check(!input.isKeyDown(KeyEvent.VK_RIGHT) && !input.isKeyDown(KeyEvent.VK_SPACE),
                "keys held when focus is lost are released");
        check(input.consumeFocusLost() && !input.consumeFocusLost(), "a focus loss is reported once");

        // A focus loss in a menu, before the level starts, doesn't pause the new level.
        input.windowFocusLost();
        GameScreen next = newLevel();
        handlePause.invoke(next);
        check(!paused(next), "a click outside while in a menu doesn't pause the next level");

        // Nothing happens once the level is over (level-clear or game-over animation).
        GameScreen finished = newLevel();
        field(GameScreen.class, "levelFinished").setBoolean(finished, true);
        input.windowFocusLost();
        handlePause.invoke(finished);
        check(!paused(finished), "a finished level isn't paused");

        Arrays.fill(keys, false);
        System.out.println("AutoPauseTest: " + checks + " checks passed");
        System.exit(0);
    }
}
