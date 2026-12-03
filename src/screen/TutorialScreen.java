package screen;

import java.awt.event.KeyEvent;
import java.util.HashSet;
import java.util.Iterator;
import java.util.Set;

import engine.DrawManager.SpriteType;
import engine.KeyBindings;
import entity.Bullet;
import entity.BulletPool;
import entity.EnemyShip;
import entity.Entity;
import entity.Ship;

/** A safe practice wave before Stage 1. Practice does not affect game scores. */
public final class TutorialScreen extends Screen {
    private enum Step { MOVE, SHOOT, DEFEAT, COMPLETE }

    private Step step = Step.MOVE;
    private Ship ship;
    private EnemyShip enemy;
    private final Set<Bullet> bullets = new HashSet<Bullet>();
    /** Whether SPACE was down last frame, so only a fresh press starts Stage 1 (SCRUM-58). */
    private boolean startWasDown;
    private boolean skipWasDown;

    public TutorialScreen(final int width, final int height, final int fps) {
        super(width, height, fps);
    }

    @Override
    public void initialize() {
        ship = new Ship(width / 2 - 13, height - 65);
        step = Step.MOVE;
        enemy = null;
        returnCode = 1;
        startWasDown = inputManager.isKeyDown(KeyEvent.VK_SPACE);
        skipWasDown = inputManager.isKeyDown(KeyEvent.VK_S);
        inputDelay.reset();
    }

    @Override
    public int run() {
        try {
            super.run();
            return returnCode;
        } finally {
            BulletPool.recycle(bullets);
            bullets.clear();
        }
    }

    @Override
    protected void update() {
        boolean startDown = inputManager.isKeyDown(KeyEvent.VK_SPACE);
        boolean skipDown = inputManager.isKeyDown(KeyEvent.VK_S);
        if (inputManager.isKeyDown(KeyEvent.VK_ESCAPE)) {
            returnCode = 1;
            isRunning = false;
            return;
        }
        // A fresh press can skip any step, including the initial input delay.
        // Ignore S held over from menu navigation until released and pressed again.
        if (skipDown && !skipWasDown) {
            returnCode = 2;
            isRunning = false;
            return;
        }
        skipWasDown = skipDown;
        if (inputDelay.checkFinished()) {
            if (step == Step.COMPLETE) {
                // Require a fresh press: SPACE is also the fire key, so the shot that
                // finished the practice must be released before it can start Stage 1.
                if (startDown && !startWasDown) {
                    returnCode = 2;
                    isRunning = false;
                }
            } else {
                updatePractice();
            }
        }
        startWasDown = startDown;
        draw();
    }

    private void updatePractice() {
        int oldX = ship.getPositionX();
        KeyBindings keys = KeyBindings.getInstance();
        boolean left = inputManager.isKeyDown(
                keys.getKey(KeyBindings.Action.MOVE_LEFT));
        boolean right = inputManager.isKeyDown(
                keys.getKey(KeyBindings.Action.MOVE_RIGHT));
        if (left && !right && oldX - ship.getSpeed() >= 1) {
            ship.moveLeft();
        } else if (right && !left
                && oldX + ship.getWidth() + ship.getSpeed() < width) {
            ship.moveRight();
        }
        if (step == Step.MOVE && ship.getPositionX() != oldX) {
            step = Step.SHOOT;
            // One stationary, non-shooting enemy forms the practice wave.
            enemy = new EnemyShip(width / 2 - 12, height / 2,
                    SpriteType.EnemyShipA1);
        }
        if (step != Step.MOVE
                && inputManager.isKeyDown(keys.getKey(KeyBindings.Action.SHOOT))
                && ship.shoot(bullets)) {
            step = Step.DEFEAT;
        }
        ship.update();
        if (enemy != null) {
            enemy.update();
        }
        Set<Bullet> expired = new HashSet<Bullet>();
        Iterator<Bullet> iterator = bullets.iterator();
        while (iterator.hasNext()) {
            Bullet bullet = iterator.next();
            bullet.update();
            boolean hit = enemy != null && overlaps(bullet, enemy);
            if (hit) {
                enemy = null;
                step = Step.COMPLETE;
            }
            if (hit || bullet.getPositionY() + bullet.getHeight() < 0) {
                iterator.remove();
                expired.add(bullet);
            }
        }
        BulletPool.recycle(expired);
        if (step == Step.COMPLETE) {
            BulletPool.recycle(bullets);
            bullets.clear();
        }
    }

    private static boolean overlaps(final Entity first, final Entity second) {
        return first.getPositionX() < second.getPositionX() + second.getWidth()
                && first.getPositionX() + first.getWidth() > second.getPositionX()
                && first.getPositionY() < second.getPositionY() + second.getHeight()
                && first.getPositionY() + first.getHeight() > second.getPositionY();
    }

    private void draw() {
        drawManager.initDrawing(this);
        drawManager.drawScreenTitle(this, "TUTORIAL");
        String instruction;
        switch (step) {
        case MOVE:
            instruction = "1/3  Move: "
                    + KeyBindings.getInstance().keyName(KeyBindings.Action.MOVE_LEFT)
                    + "/"
                    + KeyBindings.getInstance().keyName(KeyBindings.Action.MOVE_RIGHT);
            break;
        case SHOOT:
            instruction = "2/3  Press "
                    + KeyBindings.getInstance().keyName(KeyBindings.Action.SHOOT)
                    + " to fire";
            break;
        case DEFEAT:
            instruction = "3/3  Defeat the practice enemy";
            break;
        default:
            instruction = "Tutorial complete!";
            break;
        }
        drawManager.drawCenteredRegularString(this, instruction, 160);
        if (step == Step.COMPLETE) {
            drawManager.drawCenteredRegularString(this,
                    "Stronger enemies and bosses", 230);
            drawManager.drawCenteredRegularString(this,
                    "await in later stages.", 265);
            drawManager.drawCenteredRegularString(this,
                    "Press SPACE to start Stage 1", 330);
        } else {
            drawManager.drawCenteredRegularString(this,
                    "Clear the wave to finish.", 230);
            drawManager.drawCenteredRegularString(this,
                    "Practice enemy will not attack.", 265);
        }
        drawManager.drawEntity(ship, ship.getPositionX(), ship.getPositionY());
        if (enemy != null) {
            drawManager.drawEntity(enemy, enemy.getPositionX(), enemy.getPositionY());
        }
        for (Bullet bullet : bullets) {
            drawManager.drawEntity(bullet, bullet.getPositionX(), bullet.getPositionY());
        }
        drawManager.drawKeyHints(this, "S: skip to Stage 1 | ESC: menu");
        drawManager.completeDrawing(this);
    }
}
