import java.awt.event.KeyEvent;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.Arrays;

import engine.Cooldown;
import engine.Core;
import engine.GameSettings;
import engine.GameState;
import engine.InputManager;
import engine.WarpIn;
import engine.soundEngine.SoundManager;
import entity.Ship;
import screen.GameScreen;
import screen.Screen;

/**
 * Skip the level countdown with SPACE (SCRUM-59). Opens the game window for a moment,
 * because the level draws every frame; run with an isolated classes/save directory.
 */
public final class CountdownSkipTest {
    private static final GameSettings SETTINGS = new GameSettings(5, 2, 60, 2000);
    private static int checks;
    private static boolean[] keys;
    private static Method update;

    private static void check(boolean condition, String message) {
        checks++;
        if (!condition) throw new AssertionError(message);
    }

    private static Field field(Class<?> type, String name) throws Exception {
        Field field = type.getDeclaredField(name);
        field.setAccessible(true);
        return field;
    }

    private static Object get(Object target, String name) throws Exception {
        return field(target.getClass(), name).get(target);
    }

    private static Cooldown countdown(GameScreen screen) throws Exception {
        return (Cooldown) field(Screen.class, "inputDelay").get(screen);
    }

    /** Level 1 on its countdown, with the level-start warp planned. */
    private static GameScreen level() throws Exception {
        GameScreen screen = new GameScreen(new GameState(1, 0, 3, 0, 0, 0),
                SETTINGS, false, 448, 520, 60);
        screen.initialize();
        WarpIn warp = new WarpIn();
        warp.startLevel(6000);
        field(GameScreen.class, "warpIn").set(screen, warp);
        return screen;
    }

    private static void frames(GameScreen screen, int count) throws Exception {
        for (int i = 0; i < count; i++) update.invoke(screen);
    }

    public static void main(String[] args) throws Exception {
        Core.getLogger().setUseParentHandlers(false);
        SoundManager.getInstance().setMuted(true);
        engine.Frame frame = new engine.Frame(448, 520);
        Core.getDrawManager().setFrame(frame);
        // Shooting goes through the Card System, so start a run as Core does.
        Core.getCardSystem().initialize();
        Core.getCardSystem().startRun(cardsystem.CardAPI.ShipProfile.empty("standard", "Standard"));
        keys = (boolean[]) field(InputManager.class, "keys").get(null);
        update = GameScreen.class.getDeclaredMethod("update");
        update.setAccessible(true);
        try {
            // A fresh press during the countdown starts the level at once.
            Arrays.fill(keys, false);
            GameScreen screen = level();
            frames(screen, 3);
            check(!countdown(screen).checkFinished(), "the countdown runs without input");
            keys[KeyEvent.VK_SPACE] = true;
            frames(screen, 1);
            check(countdown(screen).checkFinished(), "a fresh SPACE press skips the countdown");
            Ship ship = (Ship) get(screen, "ship");
            check(!((WarpIn) get(screen, "warpIn")).update(ship, true),
                    "the ship is visible once the countdown is skipped");
            check(screen.getGameState().getScore() == 0, "skipping doesn't change the score");
            // A tap lasts a few frames: the press that skipped must not shoot on any of them.
            frames(screen, 5);
            check(get(screen, "bulletsShot").equals(0),
                    "holding the skipping press doesn't fire a shot");
            keys[KeyEvent.VK_SPACE] = false;
            frames(screen, 1);
            keys[KeyEvent.VK_SPACE] = true;
            frames(screen, 1);
            check((Integer) get(screen, "bulletsShot") > 0,
                    "after release, a new SPACE press fires as normal");

            // SPACE held from the previous screen (the last shot, or a menu) doesn't skip it.
            Arrays.fill(keys, false);
            keys[KeyEvent.VK_SPACE] = true;
            screen = level();
            frames(screen, 10);
            check(!countdown(screen).checkFinished(), "SPACE held from the previous screen doesn't skip");
            keys[KeyEvent.VK_SPACE] = false;
            frames(screen, 1);
            keys[KeyEvent.VK_SPACE] = true;
            frames(screen, 1);
            check(countdown(screen).checkFinished(), "releasing and pressing SPACE again skips it");

            // The SPACE press that picks Resume in the pause menu doesn't skip it too (SCRUM-23).
            Arrays.fill(keys, false);
            screen = level();
            keys[KeyEvent.VK_P] = true;
            keys[KeyEvent.VK_SPACE] = true;
            frames(screen, 1);
            check((Boolean) get(screen, "paused"), "P pauses during the countdown");
            frames(screen, 3);
            check((Boolean) get(screen, "paused"), "held SPACE doesn't resume the countdown");
            Arrays.fill(keys, false);
            frames(screen, 1);
            keys[KeyEvent.VK_SPACE] = true;
            frames(screen, 1);
            check(!(Boolean) get(screen, "paused"), "SPACE on Resume closes the pause menu");
            frames(screen, 5);
            check(!countdown(screen).checkFinished(), "the Resume press doesn't skip the countdown");
            keys[KeyEvent.VK_SPACE] = false;
            frames(screen, 1);
            keys[KeyEvent.VK_SPACE] = true;
            frames(screen, 1);
            check(countdown(screen).checkFinished(), "a new press after Resume skips it");

            // Once the level is running, SPACE is only the fire key.
            Method skip = GameScreen.class.getDeclaredMethod("skipCountdown");
            skip.setAccessible(true);
            check(!(Boolean) skip.invoke(screen), "there is nothing to skip after the countdown");

            // Restart from the pause menu brings the countdown back; SPACE held through it doesn't skip.
            Arrays.fill(keys, false);
            screen = level();
            field(Cooldown.class, "time").setLong(countdown(screen), 0); // level running
            Method restart = GameScreen.class.getDeclaredMethod("restartLevel");
            restart.setAccessible(true);
            keys[KeyEvent.VK_SPACE] = true;
            restart.invoke(screen);
            frames(screen, 5);
            check(!countdown(screen).checkFinished(), "Restart runs the countdown again");
        } finally {
            Arrays.fill(keys, false);
            frame.dispose();
        }
        System.out.println("CountdownSkipTest: " + checks + " checks passed");
        System.exit(0);
    }
}
