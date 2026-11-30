package cardsystem;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.net.URISyntaxException;
import java.net.URL;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Properties;
import javax.imageio.ImageIO;

/**
 * Lightweight pixel-style renderer for reward cards, collection cards and
 * tooltips. Artwork is loaded through assets/card-art.properties and cached;
 * replacing an icon does not require changing Java code.
 */
public final class CardUI {
    private static final Color BACKGROUND = new Color(11, 15, 29);
    private static final Color PANEL = new Color(28, 34, 48);
    private static final Color TEXT = new Color(226, 232, 240);
    private static final Color MUTED = new Color(164, 174, 190);
    private final Map<String, BufferedImage> iconCache = new HashMap<String, BufferedImage>();
    private final Map<String, String> iconPaths = new HashMap<String, String>();
    private File assetDirectory;
    private String classpathAssetPrefix;

    public CardUI() { }

    /** Loads card artwork packaged under res/cardsystem/assets on the classpath. */
    public void loadAssets() {
        loadAssets(null);
    }

    /** Loads icon mappings and images once. Missing files fall back to generated icons. */
    public void loadAssets(File cardsystemDirectory) {
        iconCache.clear();
        iconPaths.clear();
        assetDirectory = resolveAssetDirectory(cardsystemDirectory);
        classpathAssetPrefix = resolveClasspathAssetPrefix();

        Properties properties = new Properties();
        if (assetDirectory != null) {
            File mapping = new File(assetDirectory, "card-art.properties");
            try (FileInputStream input = new FileInputStream(mapping)) {
                properties.load(input);
            } catch (IOException ignored) {
                assetDirectory = null;
            }
        }

        if (assetDirectory == null) {
            if (classpathAssetPrefix != null) {
                String resource = classpathAssetPrefix + "card-art.properties";
                try (java.io.InputStream input = CardUI.class.getClassLoader()
                        .getResourceAsStream(resource)) {
                    if (input != null) properties.load(input);
                } catch (IOException ignored) {
                    classpathAssetPrefix = null;
                }
            }
        }

        for (String key : properties.stringPropertyNames()) {
            iconPaths.put(key.trim(), properties.getProperty(key).trim());
        }

        if (iconPaths.isEmpty()) {
            System.err.println("[CardUI] Card artwork mapping was not found. "
                    + "Using fallback icons. Working directory: "
                    + System.getProperty("user.dir", "."));
        }
    }

    /**
     * Finds the assets folder from the supplied path, the working directory,
     * or the compiled class location. This also works when IntelliJ's working
     * directory is outside the project folder.
     */
    private static File resolveAssetDirectory(File requestedDirectory) {
        List<File> candidates = new ArrayList<File>();
        if (requestedDirectory != null) {
            candidates.add(requestedDirectory);
            File parent = requestedDirectory.getParentFile();
            if ("assets".equals(requestedDirectory.getName()) && parent != null)
                candidates.add(parent);
        }

        addProjectCandidates(candidates,
                new File(System.getProperty("user.dir", ".")).getAbsoluteFile());

        try {
            URL location = CardUI.class.getProtectionDomain().getCodeSource().getLocation();
            if (location != null && "file".equalsIgnoreCase(location.getProtocol())) {
                File compiledLocation = new File(location.toURI()).getAbsoluteFile();
                if (compiledLocation.isFile()) compiledLocation = compiledLocation.getParentFile();
                addProjectCandidates(candidates, compiledLocation);
            }
        } catch (URISyntaxException | SecurityException ignored) {
            // Classpath resources are checked separately below.
        }

        for (File candidate : candidates) {
            if (candidate == null) continue;
            File assets = "assets".equals(candidate.getName())
                    ? candidate : new File(candidate, "assets");
            if (new File(assets, "card-art.properties").isFile()) {
                try { return assets.getCanonicalFile(); }
                catch (IOException ignored) { return assets.getAbsoluteFile(); }
            }
        }
        return null;
    }

    private static void addProjectCandidates(List<File> candidates, File start) {
        File current = start;
        while (current != null) {
            candidates.add(current);
            // Prefer packaged resources; do not depend on src/ paths at runtime.
            candidates.add(new File(current, "res/cardsystem"));
            candidates.add(new File(current, "cardsystem"));
            candidates.add(new File(current, "src/main/resources/cardsystem"));
            candidates.add(new File(current, "src/main/resources"));
            current = current.getParentFile();
        }
    }

    /** Finds artwork packaged as a classpath resource, if the build copies it. */
    private static String resolveClasspathAssetPrefix() {
        String[] prefixes = { "cardsystem/assets/", "assets/" };
        ClassLoader loader = CardUI.class.getClassLoader();
        for (String prefix : prefixes) {
            URL resource = loader.getResource(prefix + "card-art.properties");
            if (resource != null) return prefix;
        }
        return null;
    }

    /** Draws the two-choice reward screen in the compact pixel-art style. */
    public List<Rectangle> drawRewardScreen(Graphics2D graphics, CardAPI.RewardOffer offer,
            int x, int y, int width, int height, int hoveredChoice) {
        if (graphics == null || offer == null) return Collections.emptyList();
        Graphics2D g = (Graphics2D) graphics.create();
        try {
            configure(g);
            g.setColor(BACKGROUND);
            g.fillRect(x, y, width, height);
            g.setColor(TEXT);
            g.setFont(new Font(Font.MONOSPACED, Font.BOLD, Math.max(15, width / 30)));
            centerText(g, "SELECT A CARD!", x + width / 2, y + Math.max(30, height / 13));
            // The subtitle was difficult to read at the native game resolution.
            // Give it a clear step up without competing with the main title.
            g.setFont(new Font(Font.MONOSPACED, Font.BOLD, Math.max(14, width / 40)));
            centerText(g, "LEVEL " + offer.getCompletedLevel() + " CLEARED - CHOOSE ONE", x + width / 2,
                    y + Math.max(54, height / 8));

            List<Rectangle> bounds = getRewardCardBounds(offer.size(), x, y, width, height);
            for (int i = 0; i < offer.getChoices().size() && i < bounds.size(); i++) {
                drawCard(g, offer.getChoices().get(i), bounds.get(i), i == hoveredChoice, true);
            }
            g.setFont(new Font(Font.MONOSPACED, Font.PLAIN, Math.max(10, width / 48)));
            g.setColor(MUTED);
            centerText(g, "CLICK A CARD TO SELECT", x + width / 2, y + height - Math.max(18, height / 24));
            return Collections.unmodifiableList(bounds);
        } finally {
            g.dispose();
        }
    }

    /** Draws a card collection grid. The host owns paging and click handling. */

    /** Draws a card collection grid. The host owns paging and click handling. */
    public List<Rectangle> drawCollection(Graphics2D graphics, List<CardAPI.CardInfo> cards,
                                          int x, int y, int width, int height, int columns, int hoveredIndex) {
        if (graphics == null || cards == null || columns < 1)
            return Collections.emptyList();

        Graphics2D g = (Graphics2D) graphics.create();
        try {
            configure(g);
            g.setColor(BACKGROUND);
            g.fillRect(x, y, width, height);

            int rows = Math.max(1, (cards.size() + columns - 1) / columns);
            int gap = 10;

            int cardWidth = Math.max(72,
                    (width - gap * (columns + 1)) / columns);

            // Keep collection cards compact instead of stretching them
            // to fill the entire available vertical space.
            int availableHeight = (height - gap * (rows + 1)) / rows;
            int cardHeight = Math.min(220, availableHeight);
            cardHeight = Math.max(105, cardHeight);

            List<Rectangle> bounds = new ArrayList<Rectangle>();

            for (int i = 0; i < cards.size(); i++) {
                int col = i % columns;
                int row = i / columns;

                Rectangle rect = new Rectangle(
                        x + gap + col * (cardWidth + gap),
                        y + gap + row * (cardHeight + gap),
                        cardWidth,
                        cardHeight);

                bounds.add(rect);
                drawCard(g, cards.get(i), rect, i == hoveredIndex, false);
            }

            return Collections.unmodifiableList(bounds);
        } finally {
            g.dispose();
        }
    }


    /** Draws a loadout strip; eight slots are shown even when empty. */
    public List<Rectangle> drawLoadout(Graphics2D graphics, List<String> slotIds,
            CardAPI api, int x, int y, int width, int height) {
        if (graphics == null || api == null) return Collections.emptyList();
        Graphics2D g = (Graphics2D) graphics.create();
        try {
            configure(g);
            int count = CardLoadout.CAPACITY;
            int gap = 5;
            int slotWidth = Math.max(30, (width - gap * (count - 1)) / count);
            List<Rectangle> bounds = new ArrayList<Rectangle>();
            for (int i = 0; i < count; i++) {
                Rectangle rect = new Rectangle(x + i * (slotWidth + gap), y, slotWidth, height);
                bounds.add(rect);
                String id = slotIds != null && i < slotIds.size() ? slotIds.get(i) : null;
                g.setColor(id == null ? PANEL.darker() : new Color(35, 44, 62));
                g.fillRect(rect.x, rect.y, rect.width, rect.height);
                g.setColor(id == null ? new Color(65, 75, 92) : rarityColor(api.getCard(id) == null
                        ? CardCatalog.Rarity.COMMON : api.getCard(id).getRarity()));
                g.setStroke(new BasicStroke(2f));
                g.drawRect(rect.x, rect.y, rect.width, rect.height);
                if (id == null) {
                    g.setColor(MUTED);
                    centerText(g, "-", rect.x + rect.width / 2, rect.y + rect.height / 2 + 4);
                } else {
                    CardAPI.CardInfo info = api.getCard(id);
                    if (info != null) {
                        int iconSize = Math.max(12, Math.min(rect.width - 6, rect.height - 14));
                        drawIcon(g, info.getId(), rect.x + (rect.width - iconSize) / 2,
                                rect.y + 2, iconSize, iconSize, info.getRarity());
                        g.setColor(TEXT);
                        g.setFont(new Font(Font.MONOSPACED, Font.BOLD, 8));
                        centerText(g, "x1", rect.x + rect.width / 2,
                                rect.y + rect.height - 2);
                    }
                }
            }
            return Collections.unmodifiableList(bounds);
        } finally {
            g.dispose();
        }
    }

    /** Detailed hover tooltip for a card. */
    public void drawTooltip(Graphics2D graphics, CardAPI.CardInfo info,
            int x, int y, int width, int height) {
        if (graphics == null || info == null) return;
        Graphics2D g = (Graphics2D) graphics.create();
        try {
            configure(g);
            g.setColor(new Color(8, 11, 22, 245));
            g.fillRect(x, y, width, height);
            g.setStroke(new BasicStroke(2f));
            g.setColor(rarityColor(info.getRarity()));
            g.drawRect(x, y, width, height);
            int pad = 10;
            g.setFont(new Font(Font.MONOSPACED, Font.BOLD, 13));
            g.setColor(TEXT);
            g.drawString(info.getName(), x + pad, y + 20);
            g.setFont(new Font(Font.MONOSPACED, Font.PLAIN, 10));
            g.setColor(rarityColor(info.getRarity()));
            g.drawString(info.getRarity().name(), x + pad, y + 36);
            g.setColor(TEXT);
            g.setFont(new Font(Font.MONOSPACED, Font.PLAIN, 12));
            drawWrapped(g, info.getDescription(), x + pad, y + 56, width - pad * 2, 15, 4);
            g.setColor(new Color(130, 220, 160));
            String stackText = info.getStacks() + "/" + info.getMaxStacks() + " STACKS";
            if (!info.isStackable()) stackText = info.getStacks() + "/1 - NON-STACKABLE";
            g.drawString(stackText, x + pad, y + height - 26);
            g.setColor(MUTED);
            g.drawString("EQUIPPED " + info.getEquippedStacks() + "/" + info.getStacks()
                    + " COPIES - " + (info.isEquipped() ? "ACTIVE" : "INACTIVE"),
                    x + pad, y + height - 11);
            g.setColor(TEXT);
            g.setFont(new Font(Font.MONOSPACED, Font.PLAIN, 14));
            drawWrapped(g, info.getEffectText(), x + pad, y + height - 56, width - pad * 2, 16, 2);
        } finally {
            g.dispose();
        }
    }

    public List<Rectangle> getRewardCardBounds(int choiceCount, int x, int y, int width, int height) {
        List<Rectangle> result = new ArrayList<Rectangle>();
        if (choiceCount <= 0) return result;
        int gap = Math.max(12, width / 28);
        int cardWidth = Math.min(230, (width - gap * (choiceCount + 1)) / choiceCount);
        int cardHeight = Math.min(370, Math.max(230, height - Math.max(115, height / 4)));
        int totalWidth = choiceCount * cardWidth + (choiceCount - 1) * gap;
        int startX = x + (width - totalWidth) / 2;
        int startY = y + Math.max(70, (height - cardHeight) / 2 - 3);
        for (int i = 0; i < choiceCount; i++) {
            result.add(new Rectangle(startX + i * (cardWidth + gap), startY, cardWidth, cardHeight));
        }
        return result;
    }

    public int findHoveredChoice(int mouseX, int mouseY, int choiceCount,
            int x, int y, int width, int height) {
        List<Rectangle> bounds = getRewardCardBounds(choiceCount, x, y, width, height);
        for (int i = 0; i < bounds.size(); i++) if (bounds.get(i).contains(mouseX, mouseY)) return i;
        return -1;
    }

    private void drawCard(Graphics2D g, CardAPI.CardInfo info, Rectangle rect,
            boolean hovered, boolean showDescription) {
        Color rarity = rarityColor(info.getRarity());
        g.setColor(hovered ? new Color(40, 48, 66) : PANEL);
        g.fillRect(rect.x, rect.y, rect.width, rect.height);
        g.setStroke(new BasicStroke(hovered ? 4f : 2f));
        g.setColor(rarity);
        g.drawRect(rect.x, rect.y, rect.width, rect.height);
        g.setColor(new Color(65, 76, 96));
        g.drawRect(rect.x + 4, rect.y + 4, rect.width - 8, rect.height - 8);

        int pad = Math.max(7, rect.width / 18);
        g.setFont(new Font(Font.MONOSPACED, Font.BOLD, Math.max(9, rect.width / 16)));
        g.setColor(TEXT);
        drawCenteredWrapped(g, info.getName().toUpperCase(), rect.x + rect.width / 2,
                rect.y + Math.max(22, rect.height / 12), rect.width - pad * 2, Math.max(11, rect.width / 14), 2);

        int artSize = Math.max(48, Math.min(rect.width - pad * 2, (int) (rect.height * 0.48)));
        int artX = rect.x + (rect.width - artSize) / 2;
        int artY = rect.y + Math.max(44, rect.height / 6);
        g.setColor(Color.BLACK);
        g.fillRect(artX, artY, artSize, artSize);
        drawIcon(g, info.getId(), artX + 2, artY + 2, artSize - 4, artSize - 4, info.getRarity());

        g.setFont(new Font(Font.MONOSPACED, Font.BOLD, Math.max(8, rect.width / 20)));
        g.setColor(rarity);
        centerText(g, info.getRarity().name(), rect.x + rect.width / 2, artY + artSize + 17);
        if (showDescription) {
            // Reward descriptions need to remain readable at the game window's native size.
            // The previous +2 was still too small, so increase it by two more points.
            g.setFont(new Font(Font.MONOSPACED, Font.PLAIN,
                    Math.max(8, rect.width / 23) + 4));
            g.setColor(TEXT);
            drawCenteredWrapped(g, info.getDescription(), rect.x + rect.width / 2,
                    artY + artSize + 34, rect.width - pad * 2, Math.max(12, rect.width / 16), 4);
        } else {
            g.setFont(new Font(Font.MONOSPACED, Font.PLAIN, Math.max(8, rect.width / 22)));
            g.setColor(MUTED);
            centerText(g, "OWNED " + info.getStacks() + "  |  EQUIPPED "
                    + info.getEquippedStacks(),
                    rect.x + rect.width / 2, rect.y + rect.height - 13);
        }
        if (hovered) {
            g.setColor(new Color(255, 255, 255, 45));
            g.fillRect(rect.x + 2, rect.y + 2, rect.width - 4, rect.height - 4);
            g.setStroke(new BasicStroke(2f));
            g.setColor(Color.WHITE);
            g.drawRect(rect.x + 1, rect.y + 1, rect.width - 2, rect.height - 2);
        }
    }

    private void drawIcon(Graphics2D g, String cardId, int x, int y, int width, int height,
            CardCatalog.Rarity rarity) {
        BufferedImage icon = loadIcon(cardId);
        if (icon != null) {
            g.drawImage(icon, x, y, width, height, null);
            return;
        }
        Color color = rarityColor(rarity);
        int unit = Math.max(3, Math.min(width, height) / 8);
        g.setColor(color.darker());
        g.fillRect(x + unit, y + unit, width - unit * 2, height - unit * 2);
        g.setColor(color);
        int cx = x + width / 2;
        int cy = y + height / 2;
        g.fillRect(cx - unit, y + unit * 2, unit * 2, height - unit * 4);
        g.fillRect(x + unit * 2, cy - unit, width - unit * 4, unit * 2);
        g.setColor(Color.WHITE);
        g.fillRect(cx - unit / 2, cy - unit / 2, Math.max(2, unit), Math.max(2, unit));
    }

    /** Returns whether the mapped icon exists and can be decoded. */
    public boolean hasArtwork(String cardId) {
        return cardId != null && loadIcon(cardId) != null;
    }

    /** Number of card icons currently cached, including missing-icon fallbacks. */
    public int getCachedArtworkCount() { return iconCache.size(); }

    private BufferedImage loadIcon(String cardId) {
        if (iconCache.containsKey(cardId)) return iconCache.get(cardId);
        BufferedImage image = null;
        String relative = iconPaths.get(cardId);
        if (relative != null && assetDirectory != null) {
            File file = new File(assetDirectory, relative);
            try { if (file.isFile()) image = ImageIO.read(file); }
            catch (IOException ignored) { image = null; }
        }
        if (image == null && relative != null && classpathAssetPrefix != null) {
            String resource = classpathAssetPrefix + relative.replace('\\', '/');
            try (java.io.InputStream input = CardUI.class.getClassLoader()
                    .getResourceAsStream(resource)) {
                if (input != null) image = ImageIO.read(input);
            } catch (IOException ignored) { image = null; }
        }
        iconCache.put(cardId, image);
        return image;
    }

    private static void configure(Graphics2D g) {
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_OFF);
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_OFF);
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_NEAREST_NEIGHBOR);
    }

    private static Color rarityColor(CardCatalog.Rarity rarity) {
        if (rarity == null) return new Color(145, 153, 166);
        switch (rarity) {
            case RARE: return new Color(70, 160, 245);
            case EPIC: return new Color(177, 120, 230);
            case LEGENDARY: return new Color(230, 190, 75);
            case SECRET: return new Color(255, 95, 110);
            default: return new Color(145, 153, 166);
        }
    }

    private static void centerText(Graphics2D g, String text, int centerX, int baselineY) {
        FontMetrics metrics = g.getFontMetrics();
        g.drawString(text, centerX - metrics.stringWidth(text) / 2, baselineY);
    }

    private static void drawCenteredWrapped(Graphics2D g, String text, int centerX,
            int firstBaseline, int maxWidth, int lineHeight, int maxLines) {
        List<String> lines = wrap(text, g.getFontMetrics(), maxWidth, maxLines);
        for (int i = 0; i < lines.size(); i++) centerText(g, lines.get(i), centerX, firstBaseline + i * lineHeight);
    }

    private static void drawWrapped(Graphics2D g, String text, int x, int firstBaseline,
            int maxWidth, int lineHeight, int maxLines) {
        List<String> lines = wrap(text, g.getFontMetrics(), maxWidth, maxLines);
        for (int i = 0; i < lines.size(); i++) g.drawString(lines.get(i), x, firstBaseline + i * lineHeight);
    }

    private static List<String> wrap(String text, FontMetrics metrics, int maxWidth, int maxLines) {
        List<String> lines = new ArrayList<String>();
        if (text == null || text.isEmpty()) return lines;
        StringBuilder line = new StringBuilder();
        for (String word : text.split("\\s+")) {
            String candidate = line.length() == 0 ? word : line + " " + word;
            if (line.length() > 0 && metrics.stringWidth(candidate) > maxWidth) {
                lines.add(line.toString());
                line.setLength(0);
                line.append(word);
                if (lines.size() >= maxLines) break;
            } else {
                if (line.length() > 0) line.append(' ');
                line.append(word);
            }
        }
        if (lines.size() < maxLines && line.length() > 0) lines.add(line.toString());
        if (lines.size() == maxLines && !lines.isEmpty()) {
            String last = lines.get(lines.size() - 1);
            if (metrics.stringWidth(last) > maxWidth) lines.set(lines.size() - 1, "...");
        }
        return lines;
    }
}
