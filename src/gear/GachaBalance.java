package gear;

import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.util.EnumMap;
import java.util.Map;
import java.util.Properties;
import java.util.logging.Logger;
import gear.GearAPI.Rarity;

/**
 * Gacha numbers (SCRUM-85). Read from res/gacha-balance.properties so they can be tuned without recompiling.
 * File lookup order: -Dinvaders.gachaBalance=path, then res/gacha-balance.properties,
 * then gacha-balance.properties on the classpath. A missing file or a bad value falls back to
 * the defaults below and logs a warning, so the game always starts.
 */
final class GachaBalance {
    static final String FILE_NAME = "gacha-balance.properties";
    private static final Logger LOGGER = Logger.getLogger(GachaBalance.class.getName());

    private final int singleCost;
    private final int tenCost;
    private final int pityLimit;
    private final Map<Rarity, Double> rates = new EnumMap<>(Rarity.class);
    private final double featuredEpicShare;
    private final Map<Rarity, Integer> sellPrices = new EnumMap<>(Rarity.class);

    private GachaBalance(Properties p) {
        this.singleCost = positive(p, "cost.single", 50);
        this.tenCost = positive(p, "cost.ten", 500);
        this.pityLimit = positive(p, "pity.limit", 50);
        this.featuredEpicShare = percent(p, "epic.featuredShare", 50) / 100.0;

        Map<Rarity, Double> read = new EnumMap<>(Rarity.class);
        double sum = 0;
        for (Rarity r : Rarity.values()) {
            double value = percent(p, "rate." + r.name().toLowerCase(), defaultRate(r));
            read.put(r, value);
            sum += value;
        }
        if (Math.abs(sum - 100) > 0.001) {
            LOGGER.warning("Gacha rates add up to " + sum + "%, not 100%. Using the default rates.");
            for (Rarity r : Rarity.values()) read.put(r, defaultRate(r));
        }
        for (Rarity r : Rarity.values()) rates.put(r, read.get(r) / 100.0);
        for (Rarity r : Rarity.values())
            sellPrices.put(r, positive(p, "sell." + r.name().toLowerCase(), defaultSellPrice(r)));
    }

    /** The defaults, without reading any file. */
    static GachaBalance defaults() { return new GachaBalance(new Properties()); }

    /** Built from the given values; anything missing or invalid falls back to its default. */
    static GachaBalance from(Properties values) { return new GachaBalance(values); }

    /** Reads the balance file, following the lookup order above. */
    static GachaBalance load() {
        Properties settings = new Properties();
        String override = System.getProperty("invaders.gachaBalance");
        File file = override != null ? new File(override) : new File("res", FILE_NAME);
        try {
            if (file.isFile()) {
                try (Reader reader = new InputStreamReader(new FileInputStream(file), StandardCharsets.UTF_8)) {
                    settings.load(reader);
                }
            } else {
                try (InputStream in = GachaBalance.class.getResourceAsStream("/" + FILE_NAME)) {
                    if (in == null) {
                        LOGGER.warning(FILE_NAME + " not found. Using the default gacha numbers.");
                        return defaults();
                    }
                    settings.load(new InputStreamReader(in, StandardCharsets.UTF_8));
                }
            }
        } catch (IOException e) {
            LOGGER.warning("Couldn't read " + FILE_NAME + ": " + e.getMessage() + ". Using the default gacha numbers.");
            return defaults();
        }
        return new GachaBalance(settings);
    }

    /** Diamonds a pull of count costs, or -1 when count is not 1 or 10. */
    int cost(int count) {
        if (count == 1) return singleCost;
        if (count == 10) return tenCost;
        return -1;
    }

    /** The pull number by which a Legendary is guaranteed on each banner. */
    int pityLimit() { return pityLimit; }

    /** Chance from 0 to 1 that one pull gives this rarity, before pity. */
    double rate(Rarity rarity) { return rates.get(rarity); }

    /** Share from 0 to 1 of Epic pulls that are the banner's own set pieces. */
    double featuredEpicShare() { return featuredEpicShare; }

    /** Diamonds paid for selling one copy of this rarity (SCRUM-87). */
    int sellPrice(Rarity rarity) { return sellPrices.get(rarity); }

    private static int defaultSellPrice(Rarity r) {
        switch (r) {
            case LEGENDARY: return 10;
            case EPIC: return 7;
            case RARE: return 5;
            default: return 3;
        }
    }

    private static double defaultRate(Rarity r) {
        switch (r) {
            case LEGENDARY: return 2;
            case EPIC: return 13;
            case RARE: return 35;
            default: return 50;
        }
    }

    private static int positive(Properties p, String key, int fallback) {
        String raw = p.getProperty(key);
        if (raw == null) return fallback;
        try {
            int value = Integer.parseInt(raw.trim());
            if (value > 0) return value;
        } catch (NumberFormatException e) {
            // Falls through to the warning below.
        }
        LOGGER.warning(key + " must be a whole number above 0, got '" + raw + "'. Using " + fallback + ".");
        return fallback;
    }

    private static double percent(Properties p, String key, double fallback) {
        String raw = p.getProperty(key);
        if (raw == null) return fallback;
        try {
            double value = Double.parseDouble(raw.trim());
            if (value >= 0 && value <= 100) return value;
        } catch (NumberFormatException e) {
            // Falls through to the warning below.
        }
        LOGGER.warning(key + " must be a percent from 0 to 100, got '" + raw + "'. Using " + fallback + ".");
        return fallback;
    }
}
