package dev.qiopackager;

import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.ModList;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.event.lifecycle.FMLCommonSetupEvent;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;

/**
 * QIO-Packager: bridges Create's Packager and Mekanism's QIO storage network.
 */
@Mod(QIOPackager.MOD_ID)
public final class QIOPackager {
    public static final String MOD_ID = "qio_packager";

    public QIOPackager(IEventBus modEventBus, ModContainer modContainer) {
        modEventBus.addListener(QIOPackager::registerCapabilities);
        modEventBus.addListener(QIOPackager::commonSetup);
        // QIO Fluid Drive and Create: Fluid Logistic are optional integrations.
        // Only touch the fluid bridge class when both are installed so the mod
        // still loads with just Create + Mekanism.
        if (ModList.get().isLoaded("qio_fluid_drive") && ModList.get().isLoaded("fluidlogistics")) {
            QIOFluidIntegration.register(modEventBus);
        }
    }

    private static void registerCapabilities(RegisterCapabilitiesEvent event) {
        QIOPackagerIntegration.registerCapabilities(event);
    }

    private static void commonSetup(FMLCommonSetupEvent event) {
        event.enqueueWork(QIOPackagerIntegration::registerCreateHooks);
    }
}
