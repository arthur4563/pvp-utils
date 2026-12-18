package dev.pvputils.lock;

import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.item.ItemStack;
import net.minecraft.screen.AbstractCraftingScreenHandler;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.screen.ScreenHandler;
import net.minecraft.screen.slot.Slot;
import net.minecraft.screen.slot.SlotActionType;

public final class LockChecks {
    private LockChecks() {}

    public static boolean shouldBlock(ScreenHandler handler, Slot slot, int slotId, SlotActionType type) {
        // Q / Strg+Q über einem Slot
        if (type == SlotActionType.THROW && slot != null && ItemLock.isLocked(slot.getStack())) {
            ItemLock.blocked(slot.getStack());
            return true;
        }
        // Item am Mauszeiger außerhalb vom Fenster ablegen (= droppen)
        if (slotId == -999 && (type == SlotActionType.PICKUP || type == SlotActionType.THROW)) {
            ItemStack cursor = handler.getCursorStack();
            if (ItemLock.isLocked(cursor)) {
                ItemLock.blocked(cursor);
                return true;
            }
        }
        return false;
    }

    /**
     * Beim Schließen gibt der Server das Item am Mauszeiger und Items aus dem Crafting-Feld
     * ins Inventar zurück. Ist das Inventar voll, würden sie droppen. Dann wird nicht geschlossen.
     */
    public static boolean blockClose(ScreenHandler handler, PlayerInventory inv) {
        List<ItemStack> back = new ArrayList<>();
        if (ItemLock.isLocked(handler.getCursorStack())) back.add(handler.getCursorStack());
        if (handler instanceof AbstractCraftingScreenHandler craft) {
            for (Slot s : craft.getInputSlots()) {
                if (!(s.inventory instanceof PlayerInventory) && ItemLock.isLocked(s.getStack())) back.add(s.getStack());
            }
        }
        if (back.isEmpty()) return false;
        int empty = 0;
        for (int i = 0; i < 36; i++) if (inv.getStack(i).isEmpty()) empty++;
        for (ItemStack st : back) {
            int room = inv.getOccupiedSlotWithRoomForStack(st);
            if (room >= 0 && inv.getStack(room).getCount() + st.getCount() <= inv.getStack(room).getMaxCount()) continue;
            if (empty-- <= 0) {
                ItemLock.blocked(st);
                return true;
            }
        }
        return false;
    }
}
