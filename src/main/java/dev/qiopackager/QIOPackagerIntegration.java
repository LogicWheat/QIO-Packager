package dev.qiopackager;

import com.simibubi.create.api.packager.InventoryIdentifier;
import com.simibubi.create.api.packager.unpacking.UnpackingHandler;
import dev.qiopackager.qio.QIODashboardItemHandler;
import dev.qiopackager.qio.QIOInventoryIdentifier;
import dev.qiopackager.qio.QIOUnpackingHandler;
import mekanism.common.registries.MekanismBlocks;
import mekanism.common.registries.MekanismTileEntityTypes;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;

/**
 * Registers all hooks. Kept separate from the mod entry point so the integration
 * code is easy to follow and the mod class stays free of Create/Mekanism imports
 * until the registry events are fired.
 */
public final class QIOPackagerIntegration {
    private QIOPackagerIntegration() {
    }

    /**
     * Exposes the QIO frequency contents of a QIO Dashboard as an item handler on
     * every side. Create's Packager targets the block opposite its facing and
     * queries this capability to build stock summaries and extract requested
     * items.
     */
    public static void registerCapabilities(RegisterCapabilitiesEvent event) {
        event.registerBlockEntity(
                Capabilities.ItemHandler.BLOCK,
                MekanismTileEntityTypes.QIO_DASHBOARD.get(),
                (dashboard, side) -> new QIODashboardItemHandler(dashboard)
        );
    }

    /**
     * Registers Create's packager extension points once all blocks are available.
     * <ul>
     *     <li>{@link InventoryIdentifier}: all QIO Dashboards sharing a frequency
     *     represent one inventory, so Create does not count the same QIO storage
     *     twice when several packagers point at it.</li>
     *     <li>{@link UnpackingHandler}: lets a Packager unpack a package directly
     *     into the adjacent QIO Dashboard's frequency.</li>
     * </ul>
     */
    public static void registerCreateHooks() {
        InventoryIdentifier.REGISTRY.register(
                MekanismBlocks.QIO_DASHBOARD.get(),
                QIOInventoryIdentifier::find
        );
        UnpackingHandler.REGISTRY.register(
                MekanismBlocks.QIO_DASHBOARD.get(),
                QIOUnpackingHandler.INSTANCE
        );
    }
}