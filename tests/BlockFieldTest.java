import java.util.HashSet;
import java.util.Set;
import engine.BlockArt;
import engine.BlockField;
import engine.DrawManager.SpriteType;
import entity.Block;
import entity.Bullet;
import entity.EnemyShip;

/** Standalone checks for SCRUM-91: the Debris Field blocks. */
public final class BlockFieldTest {
	private static final int WIDTH = 540;
	private static final int HEIGHT = 720;
	private static int checks;

	private static void check(boolean condition, String message) {
		checks++;
		if (!condition) throw new AssertionError(message);
	}

	/** First block of a type in a level, or null. */
	private static Block find(BlockField field, Block.Type type) {
		for (Block block : field.getBlocks())
			if (block.getType() == type)
				return block;
		return null;
	}

	/** A bullet sitting on the centre of a block. */
	private static Bullet bulletOn(Block block, int speed) {
		return new Bullet(block.getPositionX() + Block.WIDTH / 2 - 3,
				block.getPositionY() + Block.HEIGHT / 2 - 5, speed);
	}

	@org.junit.jupiter.api.Test
	void runExistingChecks() {
		// 1. Layouts: none early or on boss levels, never over the cap.
		check(new BlockField(1, WIDTH, HEIGHT).getBlocks().isEmpty(), "level 1 has no blocks");
		check(new BlockField(5, WIDTH, HEIGHT).getBlocks().isEmpty(), "boss level 5 has no blocks");
		check(new BlockField(4, WIDTH, HEIGHT).getBlocks().size() == 2, "level 4 has 2 rocks");
		for (int level = 1; level <= 10; level++)
			check(new BlockField(level, WIDTH, HEIGHT).getBlocks().size() <= BlockField.MAX_BLOCKS,
					"level " + level + " is over the block cap");

		// 2. A rock takes 3 hits, from player or enemy bullets, then breaks.
		BlockField field = new BlockField(4, WIDTH, HEIGHT);
		Block rock = find(field, Block.Type.ROCK);
		check(field.absorb(bulletOn(rock, -6)), "rock must stop a player bullet");
		check(rock.getHitsLeft() == 2, "rock cracks after one hit");
		check(field.absorb(bulletOn(rock, 4)), "rock must stop an enemy bullet");
		check(field.absorb(bulletOn(rock, -6)), "third hit still stops the bullet");
		check(rock.isDestroyed() && field.getBlocks().size() == 1, "rock breaks after 3 hits");

		// 3. A mirror never breaks and bounces a bullet sideways once.
		field = new BlockField(8, WIDTH, HEIGHT);
		Block mirror = find(field, Block.Type.MIRROR);
		Bullet bounced = bulletOn(mirror, -6);
		check(!field.absorb(bounced), "mirror lets the bullet keep flying");
		check(bounced.getSpeedX() != 0, "mirror sends the bullet sideways");
		int side = bounced.getSpeedX();
		field.absorb(bounced);
		check(bounced.getSpeedX() == side, "mirror bounces a bullet only once");
		check(!mirror.isDestroyed(), "mirror never breaks");

		// 4. A volatile block breaks in one hit and throws 4 shrapnel up.
		Block volatileBlock = find(field, Block.Type.VOLATILE);
		int before = field.getBlocks().size();
		check(field.absorb(bulletOn(volatileBlock, 4)), "volatile block stops the bullet");
		check(field.getBlocks().size() == before - 1, "volatile block breaks in one hit");
		Set<Bullet> bullets = new HashSet<Bullet>();
		field.releaseShrapnel(bullets);
		check(bullets.size() == 4, "explosion throws 4 shrapnel pieces");
		boolean allUp = true;
		for (Bullet piece : bullets)
			allUp &= piece.getSpeed() < 0;
		check(allUp, "shrapnel flies up, so it can hit enemies");
		bullets.clear();
		field.releaseShrapnel(bullets);
		check(bullets.isEmpty(), "shrapnel is released only once");

		// 5. A bullet that misses every block is left alone.
		Bullet miss = new Bullet(0, 0, -6);
		check(!field.absorb(miss) && miss.getSpeedX() == 0, "a missing bullet is untouched");

		// 6. Enemies that reach a block crush it.
		field = new BlockField(4, WIDTH, HEIGHT);
		rock = find(field, Block.Type.ROCK);
		Set<EnemyShip> enemies = new HashSet<EnemyShip>();
		enemies.add(new EnemyShip(rock.getPositionX(), rock.getPositionY(), SpriteType.EnemyShipA1));
		field.crush(enemies);
		check(field.getBlocks().size() == 1, "an enemy on a block crushes it");

		// 7. Plate art (SCRUM-118): plate sized, one look per rock damage stage.
		Block plate = new Block(0, 0, Block.Type.ROCK);
		java.awt.image.BufferedImage whole = BlockArt.image(plate);
		check(whole.getWidth() == Block.WIDTH && whole.getHeight() == Block.HEIGHT, "art is plate sized");
		check(Block.WIDTH > Block.HEIGHT, "blocks are plates, not squares");
		plate.hit();
		java.awt.image.BufferedImage cracked = BlockArt.image(plate);
		plate.hit();
		java.awt.image.BufferedImage broken = BlockArt.image(plate);
		check(whole != cracked && cracked != broken && whole != broken, "each rock stage has its own art");
		check(BlockArt.image(new Block(0, 0, Block.Type.MIRROR)) != BlockArt.image(new Block(0, 0, Block.Type.VOLATILE)),
				"mirror and volatile look different");
		
		System.out.println("BlockFieldTest: " + checks + " checks passed");
	}
}
