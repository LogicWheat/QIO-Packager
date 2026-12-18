package dev.qiopackager.gametest;

import com.simibubi.create.content.logistics.packager.InventorySummary;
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
import net.minecraft.world.level.material.Fluids;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/**
 * Optional fluid integration check against real Create 6.0.10, Mekanism
 * 10.7.19.85, QIO Fluid Drive 1.0.0, and Create: Fluid Logistic 1.3.3 block
 * entities. Run with {@code gradlew runGameTestServer}.
 */
@GameTestHolder(QIOPackager.MOD_ID)
@PrefixGameTestTemplate(false)
public final class QIOFluidPackagingGameTests {
    private static final UUID TEST_PLAYER = UUID.fromString("00000000-0000-0000-0000-000000000041");
    private static final String TEST_FREQUENCY = "qio_fluid_packaging_test";

    private static final BlockPos DRIVE_ARRAY_POS = new BlockPos(0, 1, 0);
    private static final BlockPos DASHBOARD_POS = new BlockPos(1, 1, 0);
    private static final BlockPos PACKAGER_POS = new BlockPos(2, 1, 0);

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
            helper.fail("QIO Fluid Drive did not contribute fluid storage to the frequency");
            return;
        }

        FluidStack water = new FluidStack(Fluids.WATER, 1);
        FluidStack lava = new FluidStack(Fluids.LAVA, 1);
        if (storage.insert(water, 12_000, Action.EXECUTE) != 12_000
                || storage.insert(lava, 2_500, Action.EXECUTE) != 2_500) {
            helper.fail("Could not seed QIO fluid storage");
            return;
        }

        // QIO-Packager must expose the QIO fluid storage as a normal NeoForge fluid
        // handler on the dashboard so Create's TankManipulationBehaviour can find it.
        IFluidHandler handler = helper.getLevel().getCapability(
                Capabilities.FluidHandler.BLOCK, helper.absolutePos(DASHBOARD_POS), null);
        if (handler == null) {
            helper.fail("QIO Dashboard did not expose a fluid handler capability");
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

        // Requirement 2: packaging out takes the fluid from QIO and produces a real
        // Create: Fluid Logistic fluid package.
        ResourcePackagers.attemptToSend(packager, null);
        ItemStack producedBox = packager.heldBox;
        if (producedBox.isEmpty()) {
            helper.fail("Fluid Packager did not produce a package from the QIO network");
            return;
        }
        int perPackage = PackageResourceTypes.getFluidPerPackage();
        int expectedAmount = Math.min(perPackage, 12_000);
        FluidStack producedFluid = FluidPackageContentHelper.getSingleContainedFluid(producedBox);
        if (!FluidStack.isSameFluidSameComponents(water, producedFluid) || producedFluid.getAmount() != expectedAmount) {
            helper.fail("Produced fluid package does not contain the expected water: "
                    + producedFluid.getAmount() + " mB of " + producedFluid.getFluid());
            return;
        }
        if (storage.getStored(water) != 12_000 - expectedAmount || storage.getStored(lava) != 2_500) {
            helper.fail("Packaging did not deduct exactly the packaged water from QIO storage: water="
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
        if (storage.getStored(water) != 12_000) {
            helper.fail("Unpacking did not restore the water to QIO storage: water="
                    + storage.getStored(water));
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
