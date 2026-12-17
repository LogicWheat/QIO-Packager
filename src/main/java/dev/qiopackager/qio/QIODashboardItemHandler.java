package dev.qiopackager.qio;

import java.util.ArrayList;
import java.util.List;
import mekanism.api.Action;
import mekanism.api.inventory.qio.IQIOComponent;
import mekanism.common.content.qio.QIOFrequency;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.items.IItemHandler;
import org.jetbrains.annotations.NotNull;

/**
 * A slot view over a Mekanism QIO frequency, attached to a QIO Dashboard.
 *
 * <p>Each stored item type is presented as one slot whose count is the full
 * amount in QIO storage. An extra trailing slot allows generic item handlers to
 * insert a type that is not stored yet (an empty QIO network has no type slots
 * of its own).</p>
 *
 * <p>The slot snapshot is refreshed whenever {@link #getSlots()} is called and
 * lazily refreshed for slot reads after a mutation. Extraction and insertion
 * intentionally stay on the current snapshot so one Packager scan does not have
 * its slot indices shifted when an extracted type runs out.</p>
 */
public final class QIODashboardItemHandler implements IItemHandler {
    private final IQIOComponent dashboard;

    private List<ItemStack> slotCache = List.of();
    private boolean initialized;
    private boolean cacheValid;

    public QIODashboardItemHandler(IQIOComponent dashboard) {
        this.dashboard = dashboard;
    }

    @Override
    public int getSlots() {
        return refresh() ? slotCache.size() + 1 : 0;
    }

    @Override
    public @NotNull ItemStack getStackInSlot(int slot) {
        if (!initialized || !cacheValid) {
            refresh();
        }
        if (slot < 0 || slot >= slotCache.size()) {
            return ItemStack.EMPTY;
        }
        return slotCache.get(slot);
    }

    @Override
    public @NotNull ItemStack insertItem(int slot, @NotNull ItemStack stack, boolean simulate) {
        if (stack.isEmpty()) {
            return ItemStack.EMPTY;
        }
        List<ItemStack> view = currentView();
        if (slot < 0 || slot > view.size()) {
            return stack;
        }
        // Existing type slots only accept their own item type. The trailing slot is
        // the insertion slot for a new type.
        if (slot < view.size() && !ItemStack.isSameItemSameComponents(view.get(slot), stack)) {
            return stack;
        }
        QIOFrequency frequency = QIOAccess.getFrequency(dashboard);
        if (frequency == null) {
            return stack;
        }
        int toInsert = Math.min(stack.getCount(), getSlotLimit(slot));
        if (toInsert <= 0) {
            return stack;
        }
        long inserted = frequency.massInsert(stack, toInsert, simulate ? Action.SIMULATE : Action.EXECUTE);
        if (inserted <= 0) {
            return stack;
        }
        if (!simulate) {
            cacheValid = false;
        }
        return stack.copyWithCount(stack.getCount() - (int) inserted);
    }

    @Override
    public @NotNull ItemStack extractItem(int slot, int amount, boolean simulate) {
        if (amount <= 0) {
            return ItemStack.EMPTY;
        }
        List<ItemStack> view = currentView();
        if (slot < 0 || slot >= view.size()) {
            return ItemStack.EMPTY;
        }
        QIOFrequency frequency = QIOAccess.getFrequency(dashboard);
        if (frequency == null) {
            return ItemStack.EMPTY;
        }
        ItemStack stored = view.get(slot);
        long extracted = frequency.massExtract(stored, amount, simulate ? Action.SIMULATE : Action.EXECUTE);
        if (extracted <= 0) {
            return ItemStack.EMPTY;
        }
        if (!simulate) {
            cacheValid = false;
        }
        return stored.copyWithCount((int) Math.min(extracted, Integer.MAX_VALUE));
    }

    @Override
    public int getSlotLimit(int slot) {
        return 64;
    }

    @Override
    public boolean isItemValid(int slot, @NotNull ItemStack stack) {
        if (stack.isEmpty() || QIOAccess.getFrequency(dashboard) == null) {
            return false;
        }
        List<ItemStack> view = currentView();
        if (slot < 0 || slot > view.size()) {
            return false;
        }
        return slot == view.size() || ItemStack.isSameItemSameComponents(view.get(slot), stack);
    }

    /**
     * Builds a fresh, deterministic snapshot of the current QIO contents.
     *
     * @return true if the dashboard currently has a usable QIO frequency.
     */
    private boolean refresh() {
        QIOFrequency frequency = QIOAccess.getFrequency(dashboard);
        if (frequency == null) {
            slotCache = List.of();
        } else {
            List<ItemStack> contents = new ArrayList<>(Math.max(0, frequency.getTotalItemTypes(false)));
            frequency.forAllStored((stack, count) -> {
                if (!stack.isEmpty() && count > 0) {
                    // Create's stock summary uses int counts. Clamp rather than wrap;
                    // InventorySummary itself caps enormous totals at INF.
                    int displayCount = (int) Math.min(count, Integer.MAX_VALUE);
                    contents.add(stack.copyWithCount(displayCount));
                }
            });
            slotCache = contents;
        }
        initialized = true;
        cacheValid = true;
        return frequency != null;
    }

    /**
     * Used by mutation methods. Builds a snapshot only if this handler has never
     * been queried; otherwise keeps the current view so indices stay stable.
     */
    private List<ItemStack> currentView() {
        if (!initialized) {
            refresh();
        }
        return slotCache;
    }
}