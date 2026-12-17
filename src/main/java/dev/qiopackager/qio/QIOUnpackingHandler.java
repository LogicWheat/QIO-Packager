package dev.qiopackager.qio;

import com.simibubi.create.api.packager.unpacking.UnpackingHandler;
import com.simibubi.create.content.logistics.stockTicker.PackageOrderWithCrafts;
import java.util.ArrayList;
import java.util.List;
import mekanism.api.Action;
import mekanism.api.inventory.qio.IQIOComponent;
import mekanism.common.content.qio.QIOFrequency;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;

/**
 * Unpacks a Create package straight into the QIO frequency selected on the
 * adjacent QIO Dashboard.
 *
 * <p>The insertion is validated with QIO's own simulation path first. If an
 * unexpected partial insert happens during execution, already inserted items
 * are extracted again so the packager can keep the package instead of voiding
 * its contents.</p>
 */
public enum QIOUnpackingHandler implements UnpackingHandler {
    INSTANCE;

    @Override
    public boolean unpack(Level level, BlockPos pos, BlockState state, Direction side, List<ItemStack> items,
                          @Nullable PackageOrderWithCrafts orderContext, boolean simulate) {
        if (!(level.getBlockEntity(pos) instanceof IQIOComponent component)) {
            return false;
        }
        QIOFrequency frequency = QIOAccess.getFrequency(component);
        if (frequency == null) {
            return false;
        }

        long totalToInsert = 0;
        List<ItemStack> newTypes = new ArrayList<>();
        for (ItemStack stack : items) {
            if (stack.isEmpty()) {
                continue;
            }
            totalToInsert += stack.getCount();
            if (frequency.getStored(stack) == 0 && !containsSameType(newTypes, stack)) {
                newTypes.add(stack.copyWithCount(1));
            }
        }
        if (totalToInsert == 0) {
            return true;
        }

        long remainingCount = frequency.getTotalItemCountCapacity() - frequency.getTotalItemCount();
        if (totalToInsert > remainingCount) {
            return false;
        }
        int remainingTypes = frequency.getTotalItemTypeCapacity() - frequency.getTotalItemTypes(false);
        if (newTypes.size() > remainingTypes) {
            return false;
        }

        // Per-stack simulation catches cases where the aggregate capacity looks
        // sufficient but no drive can actually accept this particular type.
        for (ItemStack stack : items) {
            if (stack.isEmpty()) {
                continue;
            }
            long simulated = frequency.massInsert(stack, stack.getCount(), Action.SIMULATE);
            if (simulated != stack.getCount()) {
                return false;
            }
        }
        if (simulate) {
            return true;
        }

        List<InsertedType> insertedTypes = new ArrayList<>(items.size());
        for (ItemStack stack : items) {
            if (stack.isEmpty()) {
                continue;
            }
            int count = stack.getCount();
            long inserted = frequency.massInsert(stack, count, Action.EXECUTE);
            insertedTypes.add(new InsertedType(stack.copyWithCount(1), inserted));
            if (inserted == count) {
                continue;
            }

            // Best-effort rollback: the packager only consumes the package when this
            // method returns true, so partial insertion must not be left behind.
            for (InsertedType previous : insertedTypes) {
                if (previous.amount > 0) {
                    frequency.massExtract(previous.type, previous.amount, Action.EXECUTE);
                }
            }
            return false;
        }
        return true;
    }

    private static boolean containsSameType(List<ItemStack> stacks, ItemStack stack) {
        for (ItemStack existing : stacks) {
            if (ItemStack.isSameItemSameComponents(existing, stack)) {
                return true;
            }
        }
        return false;
    }

    private record InsertedType(ItemStack type, long amount) {
    }
}