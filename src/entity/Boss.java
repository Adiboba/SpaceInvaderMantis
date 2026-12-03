package entity;

import java.util.Set;
import engine.DrawManager;
import engine.GameSettings;

/** Behavior shared by the Stage 5 and Stage 10 encounters. */
public interface Boss {
    int getPositionX();
    int getPositionY();
    /** Current remaining health points. */
    int getHp();
    /** Health points this boss starts an encounter with. */
    int getMaxHp();
    boolean isDestroyed();
    void destroy();
    void update();
    void moveBoss(int screenWidth, int screenHeight, GameSettings settings);
    boolean shoot(Set<Bullet> bullets, GameSettings settings);
    int manageCollisionsBoss(Bullet bullet);

    /** Tells the boss where the player is, for aimed attacks. */
    default void setTarget(final int x, final int y) { }

    /** False while the boss should not be drawn (e.g. flickering). */
    default boolean isVisible() { return true; }

    /** True while the boss is down but coming back, and cannot be hit. */
    default boolean isReviving() { return false; }

    /** True when the freeze item cannot slow this boss (SCRUM-93). */
    default boolean isFreezeImmune() { return false; }

    /** Draws attack and movement warnings, such as incoming bullet rain. */
    default void drawWarnings(final DrawManager drawManager) { }

    /**
     * Draws the boss itself, for bosses with colour art instead of a
     * one-colour sprite.
     *
     * @return False to let the screen draw the boss's sprite as usual.
     */
    default boolean drawSelf(final DrawManager drawManager) { return false; }

    /**
     * Checks attacks that are not bullets, such as lasers and missiles the
     * boss moves itself. A missile that hits is used up.
     *
     * @param ship The player's ship.
     * @return True if one of them hits the ship this frame.
     */
    default boolean hitsPlayer(final Entity ship) { return false; }

    /**
     * Lets a player bullet hit a part of the boss other than its body,
     * such as a shield drone (SCRUM-122). The screen asks this first.
     *
     * @param bullet A player bullet.
     * @return Points scored, or -1 if the bullet hit no part.
     */
    default int hitPart(final Bullet bullet) { return -1; }

    /** Keeps the boss's timers still while the game is paused. */
    default void resumeAfterPause(final long pausedMilliseconds) { }
}
