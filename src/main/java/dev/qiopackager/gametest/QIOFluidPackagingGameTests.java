package dev.qiopackager.gametest;

import com.simibubi.create.content.logistics.packager.InventorySummary;
import com.simibubi.create.content.logistics.packagerLink.LogisticallyLinkedBehaviour;
import com.simibubi.create.content.logistics.packagerLink.LogisticsManager;
import com.simibubi.create.content.logistics.packagerLink.PackagerLinkBlock;
import com.simibubi.create.content.logistics.packagerLink.PackagerLinkBlockEntity;
import com.simibubi.create.content.logistics.stockTicker.StockTickerBlockEntity;
import com.yision.fluidlogistics.api.packager.PackageResourceTypes;
import com.yision.fluidlogistics.api.packager.ResourcePackagers;
import com.yision.fluidlogistics.content.logistics.fluidPackage.FluidPackageContentHelper;
import com.yision.fluidlogistics.content.logistics.fluidPackager.FluidPackagerBlock;
import com.yision.fluidlogistics.content.logistics.fluidPackager.FluidPackagerBlockEntity;
import com.yision.fluidlogistics.registry.AllBlocks;
import dev.qiofluiddrive.qio.FluidFrequencyStorage;
import dev.qiofluiddrive.qio.FluidQIO;
import dev.qiofluiddrive.registry.ModItems;
import dev.qiopackager.QIOPackager;
import java.util.UUID;
import mekanism.api.Action;
import mekanism.api.security.SecurityMode;
import mekanism.api.fluid.IMekanismFluidHandler;
import mekanism.common.content.qio.QIOFrequency;
import mekanism.common.lib.frequency.Frequency.FrequencyIdentity;
import mekanism.common.lib.frequency.FrequencyType;
import mekanism.common.registries.MekanismBlocks;
import mekanism.common.tile.qio.TileEntityQIODashboard;
import mekanism.common.tile.qio.TileEntityQIODriveArray;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.properties.AttachFace;
import net.minecraft.world.level.material.Fluids;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/**
 * Optional fluid integration check against real Create 6.0.10, Mekanism
 * 10.7.19.85, QIO Drives 1.0.0, and Create: Fluid Logistic 1.3.3 block
 * entities. Run with {@code gradlew runGameTestServer}.
 */
@GameTestHolder(QIOPackager.MOD_ID)
@PrefixGameTestTemplate(false)
public final class QIOFluidPackagingGameTests {
    private static final UUID TEST_PLAYER = UUID.fromString("00000000-0000-0000-0000-000000000041");
    private static final UUID TEST_NETWORK = UUID.fromString("00000000-0000-0000-0000-000000000042");
    private static final String TEST_FREQUENCY = "qio_fluid_packaging_test";

    private static final BlockPos DRIVE_ARRAY_POS = new BlockPos(0, 1, 0);
    private static final BlockPos DASHBOARD_POS = new BlockPos(1, 1, 0);
    private static final BlockPos PACKAGER_POS = new BlockPos(2, 1, 0);
    private static final BlockPos STOCK_LINK_POS = new BlockPos(2, 2, 0);
    private static final BlockPos STOCK_TICKER_POS = new BlockPos(0, 1, 4);
    private static final BlockPos REDSTONE_PACKAGER_POS = new BlockPos(1, 1, 1);
    private static final BlockPos REDSTONE_POS = new BlockPos(2, 1, 1);

    private QIOFluidPackagingGameTests() {
    }

    @GameTest(template = "empty", templateNamespace = QIOPackager.MOD_ID, timeoutTicks = 200)
    public static void fluidPackagerPackagesFromQio(GameTestHelper helper) {
        helper.setBlock(DRIVE_ARRAY_POS, MekanismBlocks.QIO_DRIVE_ARRAY.get().defaultBlockState());
        helper.setBlock(DASHBOARD_POS, MekanismBlocks.QIO_DASHBOARD.get().defaultBlockState());

        // Create's Packager targets the block opposite its facing. Facing EAST makes
        // the Fluid Packager read the QIO Dashboard to its west.
        BlockState packagerState = AllBlocks.FLUID_PACKAGER.getDefaultState()
                .setValue(FluidPackagerBlock.FACING, Direction.EAST)
                .setValue(FluidPackagerBlock.LINKED, true);
        helper.setBlock(PACKAGER_POS, packagerState);

        // A second Fluid Packager is deliberately left unlinked: in Create,
        // redstone activation only applies to unlinked packagers (redstone mode).
        // It also targets the QIO Dashboard, which is directly north of it.
        BlockState redstonePackagerState = AllBlocks.FLUID_PACKAGER.getDefaultState()
                .setValue(FluidPackagerBlock.FACING, Direction.SOUTH)
                .setValue(FluidPackagerBlock.LINKED, false);
        helper.setBlock(REDSTONE_PACKAGER_POS, redstonePackagerState);

        BlockState stockLinkState = com.simibubi.create.AllBlocks.STOCK_LINK.getDefaultState()
                .setValue(PackagerLinkBlock.FACE, AttachFace.FLOOR)
                .setValue(PackagerLinkBlock.FACING, Direction.NORTH);
        helper.setBlock(STOCK_LINK_POS, stockLinkState);
        helper.setBlock(STOCK_TICKER_POS, com.simibubi.create.AllBlocks.STOCK_TICKER.getDefaultState());

        // Let the block entities and their behaviours initialize first.
        helper.runAfterDelay(3, () -> testPackaging(helper));
    }

    private static void testPackaging(GameTestHelper helper) {
        TileEntityQIODriveArray driveArray = helper.getBlockEntity(DRIVE_ARRAY_POS);
        TileEntityQIODashboard dashboard = helper.getBlockEntity(DASHBOARD_POS);
        FluidPackagerBlockEntity packager = helper.getBlockEntity(PACKAGER_POS);

        driveArray.getDriveSlots().get(0).setStack(new ItemStack(ModItems.QIO_FLUID_DRIVE.get()));

        FrequencyIdentity identity = new FrequencyIdentity(TEST_FREQUENCY, SecurityMode.PUBLIC, null);
        // Pre-create the public frequency without an owner: the headless GameTest
        // server has no player profile cache.
        FrequencyType.QIO.getManager(null, SecurityMode.PUBLIC).getOrCreateFrequency(identity, null);
        driveArray.getFrequencyComponent().setFrequencyFromData(FrequencyType.QIO, identity, TEST_PLAYER);
        dashboard.getFrequencyComponent().setFrequencyFromData(FrequencyType.QIO, identity, TEST_PLAYER);

        QIOFrequency frequency = dashboard.getQIOFrequency();
        if (frequency == null) {
            helper.fail("QIO Dashboard has no frequency after setup");
            return;
        }
        FluidFrequencyStorage storage = FluidQIO.getStorage(frequency);
        if (storage == null || !storage.hasDrives()) {
            helper.fail("QIO Drives did not contribute fluid storage to the frequency");
            return;
        }

        FluidStack water = new FluidStack(Fluids.WATER, 1);
        FluidStack lava = new FluidStack(Fluids.LAVA, 1);
        if (storage.insert(water, 12_000, Action.EXECUTE) != 12_000
                || storage.insert(lava, 2_500, Action.EXECUTE) != 2_500) {
            helper.fail("Could not seed QIO fluid storage");
            return;
        }

        // Jade/TOP/WTHIT and Mekanism's looking-at integrations query the capability
        // without a side (context == null). QIO-Packager must not expose QIO fluid
        // storage to those queries, otherwise Jade lists every stored QIO fluid as a
        // device tank and the tooltip overflows the screen.
        IFluidHandler unsidedHandler = helper.getLevel().getCapability(
                Capabilities.FluidHandler.BLOCK, helper.absolutePos(DASHBOARD_POS), null);
        if (unsidedHandler != null) {
            helper.fail("QIO Dashboard exposes its fluid capability to unsided Jade/TOP/WTHIT looking-at queries");
            return;
        }

        // Create's TankManipulationBehaviour queries with the target face direction;
        // QIO-Packager must expose the QIO fluid storage to that sided query.
        IFluidHandler handler = helper.getLevel().getCapability(
                Capabilities.FluidHandler.BLOCK, helper.absolutePos(DASHBOARD_POS), Direction.EAST);
        if (handler == null) {
            helper.fail("QIO Dashboard did not expose a sided fluid handler capability for Create");
            return;
        }
        // Defence in depth: if any Mekanism looking-at path still reaches the
        // handler, its Mekanism tank view must remain empty.
        if (!(handler instanceof IMekanismFluidHandler mekanismHandler)
                || !mekanismHandler.getFluidTanks(null).isEmpty()) {
            helper.fail("QIO Dashboard fluid handler would expose QIO fluids to Mekanism/Jade looking-at tooltips");
            return;
        }
        if (!hasTank(handler, water, 12_000) || !hasTank(handler, lava, 2_500)) {
            helper.fail("QIO Dashboard fluid handler does not expose the stored QIO fluids");
            return;
        }

        // Fluid Packager must discover the capability through its normal tank target.
        packager.fluidTarget.findNewCapability();
        if (packager.fluidTarget.getInventory() == null) {
            helper.fail("Fluid Packager did not see a fluid handler on the adjacent QIO Dashboard");
            return;
        }

        // Requirement 1: the Fluid Packager reads the fluids stored in the QIO network.
        InventorySummary available = ResourcePackagers.getAvailableResources(packager);
        if (countFluid(available, water) != 12_000 || countFluid(available, lava) != 2_500) {
            helper.fail("Fluid Packager stock summary does not match QIO fluids: water="
                    + countFluid(available, water) + ", lava=" + countFluid(available, lava));
            return;
        }
        InventorySummary logisticSummary = packager.getAvailableItems();
        if (countFluid(logisticSummary, water) != 12_000 || countFluid(logisticSummary, lava) != 2_500) {
            helper.fail("Fluid Packager getAvailableItems() does not expose the QIO fluids to the logistics network");
            return;
        }

        // Requirement 2: the logistics network and a real Stock Ticker block entity
        // must see the QIO fluids as available stock.
        PackagerLinkBlockEntity stockLink = helper.getBlockEntity(STOCK_LINK_POS);
        stockLink.behaviour.freqId = TEST_NETWORK;
        LogisticallyLinkedBehaviour.keepAlive(stockLink.behaviour);
        StockTickerBlockEntity stockTicker = helper.getBlockEntity(STOCK_TICKER_POS);
        stockTicker.behaviour.freqId = TEST_NETWORK;
        LogisticsManager.ACCURATE_SUMMARIES.invalidate(TEST_NETWORK);
        InventorySummary network = LogisticsManager.getSummaryOfNetwork(TEST_NETWORK, true);
        if (countFluid(network, water) != 12_000 || countFluid(network, lava) != 2_500) {
            helper.fail("Logistics network summary does not expose QIO fluids: water="
                    + countFluid(network, water) + ", lava=" + countFluid(network, lava));
            return;
        }
        InventorySummary tickerSummary = stockTicker.getAccurateSummary();
        if (countFluid(tickerSummary, water) != 12_000 || countFluid(tickerSummary, lava) != 2_500) {
            helper.fail("Stock Ticker does not see QIO fluids: water="
                    + countFluid(tickerSummary, water) + ", lava=" + countFluid(tickerSummary, lava));
            return;
        }

        // Requirement 3: a real redstone signal to an unlinked Fluid Packager must
        // make it package fluid out of QIO. Place a redstone block next to the
        // unlinked packager and check a few ticks later.
        FluidPackagerBlockEntity redstonePackager = helper.getBlockEntity(REDSTONE_PACKAGER_POS);
        redstonePackager.fluidTarget.findNewCapability();
        if (redstonePackager.fluidTarget.getInventory() == null) {
            helper.fail("Redstone-mode Fluid Packager did not see the QIO Dashboard fluid handler");
            return;
        }
        helper.setBlock(REDSTONE_POS, Blocks.REDSTONE_BLOCK.defaultBlockState());
        helper.runAfterDelay(5, () -> assertRedstonePackaged(helper, storage, water, lava));
    }

    private static void assertRedstonePackaged(
            GameTestHelper helper, FluidFrequencyStorage storage, FluidStack water, FluidStack lava) {
        FluidPackagerBlockEntity packager = helper.getBlockEntity(REDSTONE_PACKAGER_POS);
        if (!packager.redstonePowered) {
            helper.fail("Fluid Packager did not receive redstone power");
            return;
        }
        ItemStack producedBox = packager.heldBox;
        if (producedBox.isEmpty()) {
            helper.fail("Redstone-powered Fluid Packager did not produce a package from the QIO network");
            return;
        }
        FluidStack producedFluid = FluidPackageContentHelper.getSingleContainedFluid(producedBox);
        int perPackage = PackageResourceTypes.getFluidPerPackage();
        FluidStack packagedFluid;
        int initialAmount;
        if (FluidStack.isSameFluidSameComponents(water, producedFluid)) {
            packagedFluid = water;
            initialAmount = 12_000;
        } else if (FluidStack.isSameFluidSameComponents(lava, producedFluid)) {
            packagedFluid = lava;
            initialAmount = 2_500;
        } else {
            helper.fail("Redstone-powered Fluid Packager produced an unexpected fluid: " + producedFluid);
            return;
        }
        int expectedAmount = Math.min(perPackage, initialAmount);
        if (producedFluid.getAmount() != expectedAmount) {
            helper.fail("Produced fluid package has the wrong amount: "
                    + producedFluid.getAmount() + " mB of " + producedFluid.getFluid());
            return;
        }
        long expectedWater = water.equals(packagedFluid) ? 12_000 - expectedAmount : 12_000;
        long expectedLava = lava.equals(packagedFluid) ? 2_500 - expectedAmount : 2_500;
        if (storage.getStored(water) != expectedWater || storage.getStored(lava) != expectedLava) {
            helper.fail("Packaging did not deduct exactly the packaged fluid from QIO storage: water="
                    + storage.getStored(water) + ", lava=" + storage.getStored(lava));
            return;
        }

        // Bonus integration check: because the dashboard's fluid handler also
        // accepts fluid, unpacking the same fluid package back into QIO works too.
        packager.heldBox = ItemStack.EMPTY;
        packager.animationTicks = 0;
        packager.queuedExitingPackages.clear();
        if (!ResourcePackagers.unpack(packager, producedBox, false)) {
            helper.fail("Fluid Packager refused to unpack the fluid package into the QIO Dashboard");
            return;
        }
        if (storage.getStored(water) != 12_000 || storage.getStored(lava) != 2_500) {
            helper.fail("Unpacking did not restore the fluid to QIO storage: water="
                    + storage.getStored(water) + ", lava=" + storage.getStored(lava));
            return;
        }

        helper.succeed();
    }

    private static boolean hasTank(IFluidHandler handler, FluidStack fluid, long expected) {
        for (int tank = 0; tank < handler.getTanks(); tank++) {
            FluidStack contained = handler.getFluidInTank(tank);
            if (FluidStack.isSameFluidSameComponents(fluid, contained) && contained.getAmount() == expected) {
                return true;
            }
        }
        return false;
    }

    private static int countFluid(InventorySummary summary, FluidStack fluid) {
        for (var entry : summary.getStacks()) {
            FluidStack key = PackageResourceTypes.getFluid(entry.stack);
            if (FluidStack.isSameFluidSameComponents(fluid, key)) {
                return entry.count;
            }
        }
        return 0;
    }
}
