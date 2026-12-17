package dev.qiopackager.qio;

import com.simibubi.create.api.packager.InventoryIdentifier;
import mekanism.api.inventory.qio.IQIOComponent;
import mekanism.common.content.qio.QIOFrequency;
import mekanism.common.lib.frequency.Frequency.FrequencyIdentity;
import net.createmod.catnip.math.BlockFace;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;

/**
 * Identifies a multi-block QIO storage network by its frequency identity.
 *
 * <p>Create uses this to group linked packagers that point at the same
 * inventory: two packagers facing different QIO Dashboards on the same frequency
 * must only contribute the network's stock once and must not package items out
 * of each other's restocking network.</p>
 */
public final class QIOInventoryIdentifier implements InventoryIdentifier {
    private final FrequencyIdentity frequencyIdentity;
    private final Level level;

    public QIOInventoryIdentifier(FrequencyIdentity frequencyIdentity, Level level) {
        this.frequencyIdentity = frequencyIdentity;
        this.level = level;
    }

    @Nullable
    public static InventoryIdentifier find(Level level, BlockState state, BlockFace face) {
        BlockEntity blockEntity = level.getBlockEntity(face.getPos());
        if (!(blockEntity instanceof IQIOComponent component)) {
            return null;
        }
        QIOFrequency frequency = QIOAccess.getFrequency(component);
        if (frequency == null) {
            return null;
        }
        return new QIOInventoryIdentifier(frequency.getIdentity(), level);
    }

    @Override
    public boolean contains(BlockFace face) {
        BlockEntity blockEntity = level.getBlockEntity(face.getPos());
        if (!(blockEntity instanceof IQIOComponent component)) {
            return false;
        }
        QIOFrequency frequency = QIOAccess.getFrequency(component);
        return frequency != null && frequencyIdentity.equals(frequency.getIdentity());
    }

    @Override
    public boolean equals(Object other) {
        return this == other
                || other instanceof QIOInventoryIdentifier that
                && frequencyIdentity.equals(that.frequencyIdentity);
    }

    @Override
    public int hashCode() {
        return frequencyIdentity.hashCode();
    }

    @Override
    public String toString() {
        return "QIO(" + frequencyIdentity + ")";
    }
}