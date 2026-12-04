package engine.soundEngine;

/**
 * Logical sound identifiers mapped to their audio files.
 *
 * <p>Call sites reference these constants only, never file names. That keeps
 * the engine branch independent from the branches that add the actual audio
 * files: as long as a constant and its file name match, both teams can work
 * in parallel without touching each other's lines.</p>
 *
 * <p>Files are resolved from the classpath, so they live in
 * {@code res/sounds/} next to the existing {@code res/graphics} resources.
 * All files must be uncompressed {@code .wav} (PCM), because the Java Sound
 * API cannot play {@code .mp3} or {@code .ogg} out of the box.</p>
 *
 * @author Invaders Sound Team
 */
public enum Sound {

	/** Player bullet fired. */
	SHOOT("sounds/shoot.wav", Category.SFX),
	/** Enemy ship destroyed. */
	ENEMY_EXPLOSION("sounds/enemy_explosion.wav", Category.SFX),
	/** Enemy ship hit (has HP > 1). */
	ENEMY_HIT("sounds/enemy_hit.wav", Category.SFX),
	/** Player ship damaged. */
	PLAYER_DAMAGE("sounds/player_damage.wav", Category.SFX),
	/** Player ship destroyed (game over). */
	PLAYER_EXPLOSION("sounds/player_death.wav", Category.SFX),
	/** Coin collected. */
	COIN_PICKUP("sounds/coin2.wav", Category.SFX),
	/** Diamond picked up. */
	DIAMOND_PICKUP("sounds/diamond_pickup.wav", Category.SFX),
	/** Level 5 boss hit. */
	BOSS_LEVEL5_HIT("sounds/boss_level5_hit.wav", Category.SFX),
	/** Level 5 boss defeated. */
	BOSS_LEVEL5_DEATH("sounds/boss_level5_death.wav", Category.SFX),
	/** Level 10 boss hit. */
	BOSS_LEVEL10_HIT("sounds/boss_level10_hit.wav", Category.SFX),
	/** Level 10 boss defeated. */
	BOSS_LEVEL10_DEATH("sounds/boss_level10_death.wav", Category.SFX),
	/** Level 15 boss (Hive Warden) hit. */
	BOSS_LEVEL15_HIT("sounds/boss_level15_hit.wav", Category.SFX),
	/** Level 15 boss (Hive Warden) defeated: the last hit that empties its HP. */
	BOSS_LEVEL15_DEATH("sounds/boss_level15_death.wav", Category.SFX),
	/** Level 20 boss hit. */
	BOSS_LEVEL20_HIT("sounds/boss_level20_hit.wav", Category.SFX),
	/** Level 20 boss defeated: the last hit after its revive. */
	BOSS_LEVEL20_DEATH("sounds/boss_level20_death.wav", Category.SFX),
	/** Special item: shield collected or activated. */
	ITEM_SHIELD("sounds/item_shield.wav", Category.SFX),
	/** Special item: freeze collected or activated. */
	ITEM_FREEZE("sounds/item_freeze.wav", Category.SFX),
	/** Special item: boost collected or activated. */
	ITEM_BOOST("sounds/item_boost.wav", Category.SFX),
	/** Special item: score boost collected or activated. */
	ITEM_SCORE_BOOST("sounds/item_score_boost.wav", Category.SFX),
	/** Special item: extra life collected. */
	ITEM_LIFE("sounds/item_life.wav", Category.SFX),
	/** Special item: rapid fire collected. */
	ITEM_RAPID_FIRE("sounds/item_rapid_fire.wav", Category.SFX),
	/** Special item: bullet speed collected. */
	ITEM_BULLET_SPEED("sounds/item_bullet_speed.wav", Category.SFX),
	/** Item bought in the shop. */
	PURCHASE("sounds/shop_buy.wav", Category.SFX),
	/** Cursor moved to another menu entry. */
	MENU_MOVE("sounds/menu_move.wav", Category.SFX),
	/** Menu entry confirmed. */
	MENU_SELECT("sounds/menu_select.wav", Category.SFX),
	/** Menu entry cancelled or denied. */
	MENU_CANCEL("sounds/menu_cancel.wav", Category.SFX),
	/** New level started. */
	LEVEL_UP("sounds/level_up.wav", Category.SFX),
	/** Achievement unlocked. */
	ACHIEVEMENT("sounds/achievement.wav", Category.SFX),
	/** Run ended without lives left. */
	GAME_OVER("sounds/game_over.wav", Category.SFX),
	/** Level cleared with lives left. */
	VICTORY("sounds/victory.wav", Category.SFX),
	/** Gacha pull: rising charge while the meteor falls. */
	GACHA_PULL("sounds/gacha_pull.wav", Category.SFX),
	/** Gacha reveal for a Common or Rare best result. */
	GACHA_REVEAL("sounds/gacha_reveal.wav", Category.SFX),
	/** Gacha reveal for an Epic best result. */
	GACHA_REVEAL_EPIC("sounds/gacha_reveal_epic.wav", Category.SFX),
	/** Gacha reveal for a Legendary best result. */
	GACHA_REVEAL_LEGENDARY("sounds/gacha_reveal_legendary.wav", Category.SFX),

	/** Background music of the title screen. */
	BGM_TITLE("sounds/bgm_title.wav", Category.BGM),
	/** Background music played during a run. */
	BGM_GAME("sounds/bgm_game.wav", Category.BGM),
	/** Background music for the level 5 boss. */
	BGM_BOSS_LEVEL5("sounds/boss_placeholder.wav", Category.BGM),
	/** Background music for the level 10 boss. */
	BGM_BOSS_LEVEL10("sounds/boss_placeholder.wav", Category.BGM),
	/** Background music for the level 15 boss. */
	BGM_BOSS_LEVEL15("sounds/bgm_boss_level15.wav", Category.BGM),
	/** Background music for the level 20 boss. */
	BGM_BOSS_LEVEL20("sounds/bgm_boss_level20.wav", Category.BGM),
	/** Background music of the shop and other menus. */
	BGM_MENU("sounds/bgm_menu.wav", Category.BGM);

	/**
	 * Sound categories, used to apply separate volumes.
	 */
	public enum Category {
		/** Short, fire and forget effect. */
		SFX,
		/** Long, looping background music. */
		BGM
	}

	/** Classpath path of the audio file. */
	private final String path;
	/** Category the sound belongs to. */
	private final Category category;

	/**
	 * Constructor.
	 *
	 * @param path
	 *            Classpath path of the audio file.
	 * @param category
	 *            Category the sound belongs to.
	 */
	Sound(final String path, final Category category) {
		this.path = path;
		this.category = category;
	}

	/**
	 * Returns the classpath path of the audio file.
	 *
	 * @return Classpath path, relative to the resource root.
	 */
	public String getPath() {
		return path;
	}

	/**
	 * Returns the category the sound belongs to.
	 *
	 * @return Sound category.
	 */
	public Category getCategory() {
		return category;
	}
}
