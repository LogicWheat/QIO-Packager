package dev.qiopackager;

import dev.qiofluiddrive.qio.FluidFrequencyStorage;
import dev.qiofluiddrive.qio.FluidQIO;
import dev.qiopackager.qio.QIOFluidDashboardHandler;
import mekanism.api.inventory.qio.IQIOComponent;
import mekanism.api.inventory.qio.IQIOFrequency;
import mekanism.common.content.qio.QIOFrequency;
import mekanism.common.registries.MekanismTileEntityTypes;
import net.minecraft.core.Direction;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import org.jetbrains.annotations.Nullable;

/**
 * Optional bridge for QIO Drives and Create: Fluid Logistic.
 *
 * <p>Exposes a QIO frequency's fluid storage as a standard NeoForge fluid
 * handler on Mekanism's QIO Dashboard. Create: Fluid Logistic's Fluid Packager
 * targets the block opposite its facing and reads it through
 * {@code Capabilities.FluidHandler.BLOCK}. With this provider, pointing a Fluid
 * Packager at a QIO Dashboard lets its normal scan/extract/insert path read,
 * package out of, and unpack back into the QIO network.</p>
 *
 * <p>This class is only loaded when both optional mods are present (see
 * {@link QIOPackager}); QIO-Packager itself remains usable without them.</p>
 */
public final class QIOFluidIntegration {
    private QIOFluidIntegration() {
    }

    static void register(IEventBus modEventBus) {
        modEventBus.addListener(QIOFluidIntegration::registerCapabilities);
    }

    private static void registerCapabilities(RegisterCapabilitiesEvent event) {
        event.registerBlockEntity(
                Capabilities.FluidHandler.BLOCK,
                MekanismTileEntityTypes.QIO_DASHBOARD.get(),
                (dashboard, context) -> getFluidHandler(dashboard, context)
        );
    }

    /**
     * @return a live view of the dashboard's QIO fluids, or {@code null} when
     * the query is unsided (looking-at integrations such as Jade, The One Probe
     * and WTHIT), the dashboard has no active frequency, or QIO Drives has no
     * fluid storage for it.
     *
     * <p>NeoForge capability queries pass the requested side/context as
     * {@code context}: Create's {@code TankManipulationBehaviour} asks with the
     * target face direction, while Jade, TOP and WTHIT ask without a side
     * ({@code null}). Exposing the QIO storage only to sided queries keeps the
     * Fluid Packager working without any looking-at mod trying to render every
     * stored QIO fluid as a device tank.</p>
     */
    @Nullable
    public static IFluidHandler getFluidHandler(@Nullable IQIOComponent dashboard, @Nullable Direction context) {
        if (dashboard == null || context == null) {
            return null;
        }
        IQIOFrequency frequency = dashboard.getQIOFrequency();
        if (!(frequency instanceof QIOFrequency qio) || !qio.isValid() || qio.isRemoved()) {
            return null;
        }
        FluidFrequencyStorage storage = FluidQIO.getStorage(qio);
        return storage == null ? null : new QIOFluidDashboardHandler(storage);
    }
}
