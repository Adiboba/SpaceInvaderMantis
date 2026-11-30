package cardsystem;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/** Eight-slot loadout. Every equipped card copy occupies its own slot.
 * Duplicate IDs are intentional: each occurrence represents one owned copy.
 */
public final class CardLoadout {
    public static final int CAPACITY = 8;
    private final String[] slots = new String[CAPACITY];

    public boolean autoEquip(String cardId) {
        if (cardId == null) return false;
        // Do not de-duplicate card IDs here. A second owned copy must occupy
        // a second slot so equippedStacks() can count active copies correctly.
        int empty = firstEmptySlot();
        if (empty < 0) return false;
        slots[empty] = cardId;
        return true;
    }

    public boolean equip(String cardId, int slotIndex) {
        if (cardId == null || slotIndex < 0 || slotIndex >= CAPACITY) return false;
        if (cardId.equals(slots[slotIndex])) return true;
        if (slots[slotIndex] != null) return false;
        // CardManager verifies that an unequipped owned copy is available.
        // CardLoadout deliberately permits the same ID in multiple slots.
        slots[slotIndex] = cardId;
        return true;
    }

    public boolean move(String cardId, int slotIndex) {
        if (cardId == null || slotIndex < 0 || slotIndex >= CAPACITY) return false;
        int existing = indexOf(cardId);
        if (existing < 0) return false;
        if (existing == slotIndex) return true;
        String displaced = slots[slotIndex];
        slots[slotIndex] = cardId;
        slots[existing] = displaced;
        return true;
    }

    public boolean unequip(int slotIndex) {
        if (slotIndex < 0 || slotIndex >= CAPACITY || slots[slotIndex] == null) return false;
        slots[slotIndex] = null;
        return true;
    }

    public boolean remove(String cardId) {
        int index = indexOf(cardId);
        if (index < 0) return false;
        slots[index] = null;
        return true;
    }

    public boolean contains(String cardId) { return indexOf(cardId) >= 0; }

    public int count(String cardId) {
        if (cardId == null) return 0;
        int count = 0;
        for (String slot : slots) if (cardId.equals(slot)) count++;
        return count;
    }

    public int indexOf(String cardId) {
        if (cardId == null) return -1;
        for (int i = 0; i < slots.length; i++) {
            if (cardId.equals(slots[i])) return i;
        }
        return -1;
    }

    public String get(int slotIndex) {
        return slotIndex < 0 || slotIndex >= CAPACITY ? null : slots[slotIndex];
    }

    public int size() {
        int count = 0;
        for (String slot : slots) if (slot != null) count++;
        return count;
    }

    public int remainingSlots() { return CAPACITY - size(); }
    public int firstEmptySlot() {
        for (int i = 0; i < slots.length; i++) if (slots[i] == null) return i;
        return -1;
    }

    public List<String> snapshot() {
        List<String> result = new ArrayList<String>(CAPACITY);
        Collections.addAll(result, slots);
        return Collections.unmodifiableList(result);
    }

    public void clear() {
        for (int i = 0; i < slots.length; i++) slots[i] = null;
    }
}
