package cardsystem;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Owns run-only card collection and the active eight-slot loadout. */
final class CardManager {
    enum AddResult {
        NEW_EQUIPPED, NEW_STORED, STACKED_EQUIPPED, STACKED_STORED,
        NON_STACKABLE_DUPLICATE, STACK_LIMIT_REACHED, UNKNOWN_CARD
    }

    private final CardCatalog catalog;
    private final Map<String, Integer> collection = new LinkedHashMap<String, Integer>();
    private final CardLoadout loadout = new CardLoadout();
    private CardAPI.ShipProfile shipProfile;

    CardManager(CardCatalog catalog) { this.catalog = catalog; }

    void startRun(CardAPI.ShipProfile profile) {
        collection.clear();
        loadout.clear();
        shipProfile = profile == null ? CardAPI.ShipProfile.empty("unknown", "Unknown Ship") : profile;
    }

    void endRun() {
        collection.clear();
        loadout.clear();
        shipProfile = null;
    }

    AddResult addCard(String cardId) {
        CardCatalog.CardDefinition definition = catalog.get(cardId);
        if (definition == null) return AddResult.UNKNOWN_CARD;
        Integer current = collection.get(cardId);
        if (current != null) {
            if (!definition.isStackable()) return AddResult.NON_STACKABLE_DUPLICATE;
            if (current.intValue() >= definition.getMaxStacks()) return AddResult.STACK_LIMIT_REACHED;
            collection.put(cardId, current.intValue() + 1);
            if (loadout.contains(cardId)) return AddResult.STACKED_EQUIPPED;
            if (loadout.autoEquip(cardId)) return AddResult.STACKED_EQUIPPED;
            return AddResult.STACKED_STORED;
        }
        collection.put(cardId, Integer.valueOf(1));
        return loadout.autoEquip(cardId) ? AddResult.NEW_EQUIPPED : AddResult.NEW_STORED;
    }

    boolean equip(String cardId, int slot) {
        return collection.containsKey(cardId) && loadout.equip(cardId, slot);
    }

    boolean move(String cardId, int slot) {
        return collection.containsKey(cardId) && loadout.move(cardId, slot);
    }

    boolean unequip(int slot) { return loadout.unequip(slot); }

    boolean owns(String cardId) { return collection.containsKey(cardId); }
    int count(String cardId) {
        Integer count = collection.get(cardId);
        return count == null ? 0 : count.intValue();
    }
    int equippedStacks(String cardId) { return loadout.contains(cardId) ? count(cardId) : 0; }
    int luckLevel() { return equippedStacks(CardCatalog.LUCK_BLESSINGS); }
    int equippedCount() { return loadout.size(); }
    int collectionCount() { return collection.size(); }
    int totalCardCopies() {
        int total = 0;
        for (Integer count : collection.values()) total += count.intValue();
        return total;
    }
    CardLoadout getLoadout() { return loadout; }
    List<CardCatalog.CardDefinition> getDefinitions() { return catalog.getAll(); }
    CardAPI.ShipProfile getShipProfile() { return shipProfile; }

    Map<String, Integer> getCollectionSnapshot() {
        return Collections.unmodifiableMap(new LinkedHashMap<String, Integer>(collection));
    }

    Map<String, Double> getEffectiveBaseStats() {
        if (shipProfile == null) return Collections.emptyMap();
        Map<String, Double> result = new LinkedHashMap<String, Double>(shipProfile.getBaseStats());
        if (loadout.contains(CardCatalog.GRIFFIN_BLESSING) && collection.containsKey(CardCatalog.GRIFFIN_BLESSING)) {
            for (Map.Entry<String, Double> entry : result.entrySet()) {
                result.put(entry.getKey(), Double.valueOf(entry.getValue().doubleValue() + 2.0));
            }
        }
        return Collections.unmodifiableMap(result);
    }

    CardManager.AddResult consumeEquippedCard(String cardId) {
        if (!loadout.contains(cardId) || !collection.containsKey(cardId)) return AddResult.UNKNOWN_CARD;
        loadout.remove(cardId);
        collection.remove(cardId);
        return AddResult.NEW_STORED;
    }

    boolean isAtStackLimit(String cardId) {
        CardCatalog.CardDefinition definition = catalog.get(cardId);
        return definition != null && count(cardId) >= definition.getMaxStacks();
    }

    List<String> availableRewardCardIds() {
        List<String> result = new ArrayList<String>();
        for (CardCatalog.CardDefinition definition : catalog.getAll()) {
            if (definition.isSecret() && count(definition.getId()) > 0) continue;
            if (count(definition.getId()) >= definition.getMaxStacks()) continue;
            result.add(definition.getId());
        }
        return result;
    }

    void setShipProfile(CardAPI.ShipProfile profile) {
        if (profile != null) shipProfile = profile;
    }
}
