package cardsystem;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Central, data-driven definition of every card currently in the standalone
 * Card System. Adding a card normally means adding one definition here; its
 * icon is mapped separately in assets/card-art.properties.
 */
public final class CardCatalog {
    public enum Rarity { COMMON, RARE, EPIC, LEGENDARY, SECRET }

    public enum EffectType {
        FIRE_RATE, PROJECTILE_SIZE, PROJECTILE_SPEED, SHIELD_DURATION,
        FREEZE_DURATION, SCORE, LUCK, RICOCHET, LASER_CONVERSION,
        LIFESTEAL, TRIPLE_SPACE_SHOT, NECROMANCY, GRIFFIN_BLESSING, DOOM
    }

    public static final String RAPID_FIRE_CIRCUIT = "rapid_fire_circuit";
    public static final String HEAVY_ROUNDS = "heavy_rounds";
    public static final String VELOCITY_ROUNDS = "velocity_rounds";
    public static final String SHIELD_CAPACITOR = "shield_capacitor";
    public static final String CRYO_AMPLIFIER = "cryo_amplifier";
    public static final String SCORE_MATRIX = "score_matrix";
    public static final String LUCK_BLESSINGS = "luck_blessings";
    public static final String RICOCHET_ROUNDS = "ricochet_rounds";
    public static final String LASER_CONVERSION = "laser_conversion";
    public static final String LIFESTEAL = "lifesteal";
    public static final String TRIPLE_SPACE_SHOT = "triple_space_shot";
    public static final String NECROMANCY = "necromancy";
    public static final String GRIFFIN_BLESSING = "griffin_blessing";
    public static final String DOOM = "doom";

    private final Map<String, CardDefinition> definitions;

    public CardCatalog() {
        Map<String, CardDefinition> cards = new LinkedHashMap<String, CardDefinition>();
        add(cards, card(RAPID_FIRE_CIRCUIT, "Rapid Fire Circuit",
                "Increases the ship's firing rate.", "+12% firing rate per stack",
                Rarity.COMMON, EffectType.FIRE_RATE, 0.12, 5, true, 0));
        add(cards, card(HEAVY_ROUNDS, "Heavy Rounds",
                "Makes the ship's projectiles larger.", "+30% projectile size per stack",
                Rarity.COMMON, EffectType.PROJECTILE_SIZE, 0.30, 5, true, 0));

        add(cards, card(VELOCITY_ROUNDS, "Velocity Rounds",
                "Increases the travel speed of the ship's projectiles.",
                "+7% projectile speed per stack", Rarity.RARE,
                EffectType.PROJECTILE_SPEED, 0.07, 5, true, 0));
        add(cards, card(SHIELD_CAPACITOR, "Shield Capacitor",
                "Extends the active duration of the Shield item.",
                "+10% Shield duration per stack", Rarity.RARE,
                EffectType.SHIELD_DURATION, 0.10, 5, true, 0));
        add(cards, card(CRYO_AMPLIFIER, "Cryo Amplifier",
                "Extends the active duration of the Freeze effect.",
                "+10% Freeze duration per stack", Rarity.RARE,
                EffectType.FREEZE_DURATION, 0.10, 5, true, 0));
        add(cards, card(SCORE_MATRIX, "Score Matrix",
                "Increases points awarded for defeating enemies.",
                "+5% score per stack", Rarity.RARE,
                EffectType.SCORE, 0.05, 5, true, 0));
        add(cards, card(LUCK_BLESSINGS, "Luck Blessings",
                "Equipped stacks increase the chance of discovering Secret Cards.",
                "+1 Luck per equipped stack", Rarity.RARE,
                EffectType.LUCK, 1.0, 5, true, 0));

        add(cards, card(RICOCHET_ROUNDS, "Ricochet Rounds",
                "Projectiles always bounce toward a nearby enemy after the first hit.",
                "Guaranteed first bounce; +1 bounce per equipped copy (max 4)", Rarity.EPIC,
                EffectType.RICOCHET, 1.0, 5, true, 0));
        add(cards, card(LASER_CONVERSION, "Laser Conversion",
                "Hold the fire control to charge and release a piercing laser beam.",
                "3-second charge; extra stacks shorten charge time", Rarity.EPIC,
                EffectType.LASER_CONVERSION, 250.0, 5, true, 0));
        add(cards, card(LIFESTEAL, "Lifesteal",
                "Defeating an enemy can restore one unit of player health.",
                "+5% activation chance per stack", Rarity.EPIC,
                EffectType.LIFESTEAL, 0.05, 5, true, 0));

        add(cards, card(TRIPLE_SPACE_SHOT, "Triple Space Shot",
                "Fires a spread of projectiles across multiple directions.",
                "3 projectiles initially; extra stacks widen the spread", Rarity.LEGENDARY,
                EffectType.TRIPLE_SPACE_SHOT, 1.0, 3, true, 0));
        add(cards, card(NECROMANCY, "Necromancy",
                "Defeated enemies can return briefly as allies.",
                "+3% ally-summon chance per stack", Rarity.LEGENDARY,
                EffectType.NECROMANCY, 0.03, 5, true, 0));

        add(cards, card(GRIFFIN_BLESSING, "Griffin Blessing",
                "Adds +2 to every base stat of the currently selected ship.",
                "+2 to every ship base stat; non-stackable", Rarity.SECRET,
                EffectType.GRIFFIN_BLESSING, 2.0, 1, false, 2));
        add(cards, card(DOOM, "Doom",
                "When activated, jumps to the nearest upcoming boss level.",
                "Single-use; requires 4 equipped Luck", Rarity.SECRET,
                EffectType.DOOM, 1.0, 1, false, 4));
        definitions = Collections.unmodifiableMap(cards);
    }

    private static CardDefinition card(String id, String name, String description,
            String effectText, Rarity rarity, EffectType effect, double value,
            int maxStacks, boolean stackable, int requiredLuck) {
        return new CardDefinition(id, name, description, effectText, rarity,
                effect, value, maxStacks, stackable, requiredLuck);
    }

    private static void add(Map<String, CardDefinition> target, CardDefinition definition) {
        if (target.put(definition.getId(), definition) != null) {
            throw new IllegalStateException("Duplicate card id: " + definition.getId());
        }
    }

    public CardDefinition get(String id) { return definitions.get(id); }

    public List<CardDefinition> getAll() {
        return Collections.unmodifiableList(new ArrayList<CardDefinition>(definitions.values()));
    }

    public List<CardDefinition> getByRarity(Rarity rarity) {
        List<CardDefinition> result = new ArrayList<CardDefinition>();
        for (CardDefinition definition : definitions.values()) {
            if (definition.getRarity() == rarity) result.add(definition);
        }
        return Collections.unmodifiableList(result);
    }

    public int size() { return definitions.size(); }

    /** Immutable card data; artwork is intentionally not stored here. */
    public static final class CardDefinition {
        private final String id;
        private final String name;
        private final String description;
        private final String effectText;
        private final Rarity rarity;
        private final EffectType effectType;
        private final double valuePerStack;
        private final int maxStacks;
        private final boolean stackable;
        private final int requiredLuck;

        private CardDefinition(String id, String name, String description, String effectText,
                Rarity rarity, EffectType effectType, double valuePerStack,
                int maxStacks, boolean stackable, int requiredLuck) {
            if (id == null || id.trim().isEmpty() || name == null || name.trim().isEmpty()) {
                throw new IllegalArgumentException("Card id and name are required");
            }
            if (description == null || rarity == null || effectType == null) {
                throw new IllegalArgumentException("Card description, rarity and effect are required");
            }
            if (maxStacks < 1 || (!stackable && maxStacks != 1) || requiredLuck < 0) {
                throw new IllegalArgumentException("Invalid stack or Luck configuration for " + id);
            }
            this.id = id;
            this.name = name;
            this.description = description;
            this.effectText = effectText == null ? "" : effectText;
            this.rarity = rarity;
            this.effectType = effectType;
            this.valuePerStack = valuePerStack;
            this.maxStacks = maxStacks;
            this.stackable = stackable;
            this.requiredLuck = requiredLuck;
        }

        public String getId() { return id; }
        public String getName() { return name; }
        public String getDescription() { return description; }
        public String getEffectText() { return effectText; }
        public Rarity getRarity() { return rarity; }
        public EffectType getEffectType() { return effectType; }
        public double getValuePerStack() { return valuePerStack; }
        public int getMaxStacks() { return maxStacks; }
        public boolean isStackable() { return stackable; }
        public int getRequiredLuck() { return requiredLuck; }
        public boolean isSecret() { return rarity == Rarity.SECRET; }
    }
}
