package dev.qiopackager.gametest;

import com.google.common.collect.Multimap;
import com.simibubi.create.AllBlocks;
import com.simibubi.create.content.logistics.BigItemStack;
import com.simibubi.create.content.logistics.box.PackageItem;
import com.simibubi.create.content.logistics.packager.InventorySummary;
import com.simibubi.create.content.logistics.packager.PackagerBlock;
import com.simibubi.create.content.logistics.packager.PackagerBlockEntity;
import com.simibubi.create.content.logistics.packager.PackagingRequest;
import com.simibubi.create.content.logistics.packagerLink.LogisticallyLinkedBehaviour;
import com.simibubi.create.content.logistics.packagerLink.LogisticsManager;
import com.simibubi.create.content.logistics.packagerLink.PackagerLinkBlock;
import com.simibubi.create.content.logistics.packagerLink.PackagerLinkBlockEntity;
import com.simibubi.create.content.logistics.stockTicker.PackageOrder;
import com.simibubi.create.content.logistics.stockTicker.PackageOrderWithCrafts;
import com.simibubi.create.content.logistics.stockTicker.StockTickerBlockEntity;
import dev.qiopackager.QIOPackager;
import java.util.List;
import java.util.UUID;
import mekanism.api.Action;
import mekanism.api.security.SecurityMode;
import mekanism.common.content.qio.QIOFrequency;
import mekanism.common.lib.frequency.Frequency.FrequencyIdentity;
import mekanism.common.lib.frequency.FrequencyType;
import mekanism.common.registries.MekanismBlocks;
import mekanism.common.registries.MekanismItems;
import mekanism.common.tile.qio.TileEntityQIODashboard;
import mekanism.common.tile.qio.TileEntityQIODriveArray;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.AttachFace;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import net.neoforged.neoforge.items.ItemStackHandler;

/**
 * End-to-end check against real Create 6.0.10 and Mekanism 10.7.19.85 block
 * entities. Run with {@code gradlew runGameTestServer}.
 */
@GameTestHolder(QIOPackager.MOD_ID)
@PrefixGameTestTemplate(false)
public final class QIOPackagerGameTests {
    private static final UUID TEST_PLAYER = UUID.fromString("00000000-0000-0000-0000-000000000001");
    private static final UUID TEST_NETWORK = UUID.fromString("00000000-0000-0000-0000-000000000002");
    private static final String TEST_FREQUENCY = "qio_packager_test";
    private static final String TEST_ADDRESS = "qio-packager-test";

    private static final BlockPos DRIVE_ARRAY_POS = new BlockPos(0, 1, 0);
    private static final BlockPos DASHBOARD_POS = new BlockPos(1, 1, 0);
    private static final BlockPos PACKAGER_POS = new BlockPos(2, 1, 0);
    private static final BlockPos STOCK_LINK_POS = new BlockPos(2, 2, 0);
    private static final BlockPos UNPACK_DASHBOARD_POS = new BlockPos(1, 1, 2);
    private static final BlockPos UNPACK_PACKAGER_POS = new BlockPos(2, 1, 2);
    private static final BlockPos SECOND_DASHBOARD_POS = new BlockPos(1, 1, 4);
    private static final BlockPos SECOND_PACKAGER_POS = new BlockPos(2, 1, 4);
    private static final BlockPos SECOND_STOCK_LINK_POS = new BlockPos(2, 2, 4);
    private static final BlockPos STOCK_TICKER_POS = new BlockPos(0, 1, 4);

    private QIOPackagerGameTests() {
    }

    @GameTest(template = "empty", templateNamespace = QIOPackager.MOD_ID, timeoutTicks = 200)
    public static void packagesFromQioAndUnpacksBackIntoQio(GameTestHelper helper) {
        helper.setBlock(DRIVE_ARRAY_POS, MekanismBlocks.QIO_DRIVE_ARRAY.get().defaultBlockState());
        helper.setBlock(DASHBOARD_POS, MekanismBlocks.QIO_DASHBOARD.get().defaultBlockState());
        helper.setBlock(UNPACK_DASHBOARD_POS, MekanismBlocks.QIO_DASHBOARD.get().defaultBlockState());
        helper.setBlock(SECOND_DASHBOARD_POS, MekanismBlocks.QIO_DASHBOARD.get().defaultBlockState());

        // Create's Packager targets the block opposite its facing (the tray points
        // away from the inventory). Facing EAST makes it read the dashboard to
        // its west.
        BlockState packagerState = AllBlocks.PACKAGER.getDefaultState()
                .setValue(PackagerBlock.FACING, Direction.EAST)
                .setValue(PackagerBlock.LINKED, true);
        helper.setBlock(PACKAGER_POS, packagerState);
        helper.setBlock(UNPACK_PACKAGER_POS, packagerState);
        helper.setBlock(SECOND_PACKAGER_POS, packagerState);

        BlockState stockLinkState = AllBlocks.STOCK_LINK.getDefaultState()
                .setValue(PackagerLinkBlock.FACE, AttachFace.FLOOR)
                .setValue(PackagerLinkBlock.FACING, Direction.NORTH);
        helper.setBlock(STOCK_LINK_POS, stockLinkState);
        helper.setBlock(SECOND_STOCK_LINK_POS, stockLinkState);
        helper.setBlock(STOCK_TICKER_POS, AllBlocks.STOCK_TICKER.getDefaultState());

        // Let all block entities tick and initialize their behaviours first.
        helper.runAfterDelay(3, () -> configureQio(helper));

        helper.runAfterDelay(15, () -> {
            TileEntityQIODashboard dashboard = helper.getBlockEntity(DASHBOARD_POS);
            QIOFrequency frequency = dashboard.getQIOFrequency();
            if (frequency == null) {
                helper.fail("QIO Dashboard has no frequency after setup");
                return;
            }

            PackagerLinkBlockEntity stockLink = helper.getBlockEntity(STOCK_LINK_POS);
            stockLink.behaviour.freqId = TEST_NETWORK;
            LogisticallyLinkedBehaviour.keepAlive(stockLink.behaviour);

            PackagerLinkBlockEntity secondStockLink = helper.getBlockEntity(SECOND_STOCK_LINK_POS);
            secondStockLink.behaviour.freqId = TEST_NETWORK;
            LogisticallyLinkedBehaviour.keepAlive(secondStockLink.behaviour);

            PackagerBlockEntity packager = helper.getBlockEntity(PACKAGER_POS);
            packager.targetInventory.findNewCapability();
            if (!packager.targetInventory.hasInventory()) {
                helper.fail("Packager did not see an item handler on the adjacent QIO Dashboard");
                return;
            }

            PackagerBlockEntity secondPackager = helper.getBlockEntity(SECOND_PACKAGER_POS);
            secondPackager.targetInventory.findNewCapability();
            if (!secondPackager.targetInventory.hasInventory()) {
                helper.fail("Second Packager did not see an item handler on its QIO Dashboard");
                return;
            }

            // Requirement 1: Packager reads the QIO Dashboard's contents.
            InventorySummary available = packager.getAvailableItems();
            assertCount(helper, available, Items.IRON_INGOT, 100, "packager available inventory");
            assertCount(helper, available, Items.GOLD_INGOT, 40, "packager available inventory");

            // Stock Ticker and Factory Gauge both build their order availability
            // from the logistics network summary of linked packagers. Both
            // Packagers face QIO Dashboards on the same frequency, so the QIO
            // storage must only be counted once.
            LogisticsManager.ACCURATE_SUMMARIES.invalidate(TEST_NETWORK);
            InventorySummary network = LogisticsManager.getSummaryOfNetwork(TEST_NETWORK, true);
            assertCount(helper, network, Items.IRON_INGOT, 100, "logistics network summary");
            assertCount(helper, network, Items.GOLD_INGOT, 40, "logistics network summary");

            // The real Stock Ticker block entity reads this same network summary.
            StockTickerBlockEntity stockTicker = helper.getBlockEntity(STOCK_TICKER_POS);
            stockTicker.behaviour.freqId = TEST_NETWORK;
            LogisticsManager.ACCURATE_SUMMARIES.invalidate(TEST_NETWORK);
            InventorySummary tickerSummary = stockTicker.getAccurateSummary();
            assertCount(helper, tickerSummary, Items.IRON_INGOT, 100, "Stock Ticker stock summary");
            assertCount(helper, tickerSummary, Items.GOLD_INGOT, 40, "Stock Ticker stock summary");

            // Requirement 2 (Stock Ticker): the real Stock Ticker block entity
            // broadcasts the order, which is packaged out of the QIO Dashboard.
            PackageOrderWithCrafts order = PackageOrderWithCrafts.simple(List.of(
                    new BigItemStack(new ItemStack(Items.IRON_INGOT), 100),
                    new BigItemStack(new ItemStack(Items.GOLD_INGOT), 40)
            ));
            if (!stockTicker.broadcastPackageRequest(LogisticallyLinkedBehaviour.RequestType.PLAYER, order, null,
                    TEST_ADDRESS)) {
                helper.fail("Stock Ticker refused the package request");
                return;
            }

            ItemStack producedBox = !packager.heldBox.isEmpty() ? packager.heldBox : secondPackager.heldBox;
            if (producedBox.isEmpty() || !PackageItem.isPackage(producedBox)) {
                helper.fail("Packager did not produce a package from the QIO order");
                return;
            }
            if (!packager.heldBox.isEmpty() && !secondPackager.heldBox.isEmpty()) {
                helper.fail("Both Packagers produced a package for the same deduplicated QIO inventory");
                return;
            }
            if (!TEST_ADDRESS.equals(PackageItem.getAddress(producedBox))) {
                helper.fail("Package has the wrong address: " + PackageItem.getAddress(producedBox));
                return;
            }
            ItemStackHandler boxContents = PackageItem.getContents(producedBox);
            if (count(boxContents, Items.IRON_INGOT) != 100 || count(boxContents, Items.GOLD_INGOT) != 40) {
                helper.fail("Package contents do not match the order: iron=" + count(boxContents, Items.IRON_INGOT)
                        + ", gold=" + count(boxContents, Items.GOLD_INGOT));
                return;
            }
            if (frequency.getStored(new ItemStack(Items.IRON_INGOT)) != 0
                    || frequency.getStored(new ItemStack(Items.GOLD_INGOT)) != 0) {
                helper.fail("Packaged items were not removed from QIO storage");
                return;
            }

            // Requirement 3: unpacking a package into a QIO Dashboard inserts the
            // contents into the QIO frequency.
            ItemStackHandler parcelContents = new ItemStackHandler(PackageItem.SLOTS);
            parcelContents.setStackInSlot(0, new ItemStack(Items.DIAMOND, 32));
            parcelContents.setStackInSlot(1, new ItemStack(Items.EMERALD, 16));
            ItemStack parcel = PackageItem.containing(parcelContents);

            PackagerBlockEntity unpacker = helper.getBlockEntity(UNPACK_PACKAGER_POS);
            if (!unpacker.unwrapBox(parcel, true)) {
                helper.fail("Simulated unpacking into the QIO Dashboard failed");
                return;
            }
            if (frequency.getStored(new ItemStack(Items.DIAMOND)) != 0
                    || frequency.getStored(new ItemStack(Items.EMERALD)) != 0) {
                helper.fail("Simulated unpacking modified QIO storage");
                return;
            }
            if (!unpacker.unwrapBox(parcel, false)) {
                helper.fail("Unpacking into the QIO Dashboard failed");
                return;
            }
            if (frequency.getStored(new ItemStack(Items.DIAMOND)) != 32
                    || frequency.getStored(new ItemStack(Items.EMERALD)) != 16) {
                helper.fail("Unpacked items did not arrive in QIO storage: diamond="
                        + frequency.getStored(new ItemStack(Items.DIAMOND)) + ", emerald="
                        + frequency.getStored(new ItemStack(Items.EMERALD)));
                return;
            }

            // Capacity guard: leave only two item slots free and attempt to unpack
            // 64 items. The package must be rejected without changing QIO storage.
            unpacker.animationTicks = 0;
            long freeSpace = frequency.getTotalItemCountCapacity() - frequency.getTotalItemCount();
            long filler = Math.max(0, freeSpace - 2);
            if (filler <= 0) {
                helper.fail("QIO storage did not have enough free space for the overflow test");
                return;
            }
            if (frequency.massInsert(new ItemStack(Items.STONE), filler, Action.EXECUTE) != filler) {
                helper.fail("Could not fill QIO storage for the overflow test");
                return;
            }
            ItemStackHandler overflowContents = new ItemStackHandler(PackageItem.SLOTS);
            overflowContents.setStackInSlot(0, new ItemStack(Items.IRON_INGOT, 64));
            ItemStack overflowParcel = PackageItem.containing(overflowContents);
            long stoneBefore = frequency.getStored(new ItemStack(Items.STONE));
            if (unpacker.unwrapBox(overflowParcel, true)) {
                helper.fail("Simulated unpacking should have failed when QIO storage is almost full");
                return;
            }
            if (unpacker.unwrapBox(overflowParcel, false)) {
                helper.fail("Unpacking should have failed when QIO storage is almost full");
                return;
            }
            if (frequency.getStored(new ItemStack(Items.STONE)) != stoneBefore
                    || frequency.getStored(new ItemStack(Items.IRON_INGOT)) != 0) {
                helper.fail("Failed unpacking changed QIO storage");
                return;
            }

            // Requirement 2 (Factory Gauge recipe order path): Factory Gauge resolves
            // packagers with findPackagersForRequest and runs performPackageRequests.
            if (frequency.massExtract(new ItemStack(Items.STONE), filler, Action.EXECUTE) != filler) {
                helper.fail("Could not clear filler items after the overflow test");
                return;
            }
            packager.heldBox = ItemStack.EMPTY;
            packager.animationTicks = 0;
            packager.queuedExitingPackages.clear();
            secondPackager.heldBox = ItemStack.EMPTY;
            secondPackager.animationTicks = 0;
            secondPackager.queuedExitingPackages.clear();
            frequency.massInsert(new ItemStack(Items.COPPER_INGOT), 10, Action.EXECUTE);

            PackageOrderWithCrafts gaugeOrder = new PackageOrderWithCrafts(
                    new PackageOrder(List.of(new BigItemStack(new ItemStack(Items.COPPER_INGOT), 10))), List.of());
            Multimap<PackagerBlockEntity, PackagingRequest> gaugeRequests =
                    LogisticsManager.findPackagersForRequest(TEST_NETWORK, gaugeOrder, null, TEST_ADDRESS);
            if (gaugeRequests.isEmpty()) {
                helper.fail("Factory Gauge style request did not resolve a QIO Packager");
                return;
            }
            LogisticsManager.performPackageRequests(gaugeRequests);
            ItemStack gaugeBox = !packager.heldBox.isEmpty() ? packager.heldBox : secondPackager.heldBox;
            if (gaugeBox.isEmpty() || !PackageItem.isPackage(gaugeBox)) {
                helper.fail("Factory Gauge style order did not produce a package");
                return;
            }
            if (count(PackageItem.getContents(gaugeBox), Items.COPPER_INGOT) != 10) {
                helper.fail("Factory Gauge style package does not contain the ordered copper");
                return;
            }
            if (frequency.getStored(new ItemStack(Items.COPPER_INGOT)) != 0) {
                helper.fail("Factory Gauge style order did not deduct copper from QIO storage");
                return;
            }

            helper.succeed();
        });
    }

    private static void configureQio(GameTestHelper helper) {
        TileEntityQIODriveArray driveArray = helper.getBlockEntity(DRIVE_ARRAY_POS);
        TileEntityQIODashboard dashboard = helper.getBlockEntity(DASHBOARD_POS);
        TileEntityQIODashboard unpackDashboard = helper.getBlockEntity(UNPACK_DASHBOARD_POS);
        TileEntityQIODashboard secondDashboard = helper.getBlockEntity(SECOND_DASHBOARD_POS);

        driveArray.getDriveSlots().get(0).setStack(new ItemStack(MekanismItems.BASE_QIO_DRIVE.get()));

        FrequencyIdentity identity = new FrequencyIdentity(TEST_FREQUENCY, SecurityMode.PUBLIC, null);
        // Pre-create the public frequency without an owner. GameTest's headless
        // server has no player profile cache, which Mekanism only touches when it
        // has to look up an owner username.
        FrequencyType.QIO.getManager(null, SecurityMode.PUBLIC).getOrCreateFrequency(identity, null);
        driveArray.getFrequencyComponent().setFrequencyFromData(FrequencyType.QIO, identity, TEST_PLAYER);
        dashboard.getFrequencyComponent().setFrequencyFromData(FrequencyType.QIO, identity, TEST_PLAYER);
        unpackDashboard.getFrequencyComponent().setFrequencyFromData(FrequencyType.QIO, identity, TEST_PLAYER);
        secondDashboard.getFrequencyComponent().setFrequencyFromData(FrequencyType.QIO, identity, TEST_PLAYER);

        QIOFrequency frequency = dashboard.getQIOFrequency();
        if (frequency == null) {
            helper.fail("Could not create a QIO frequency for the test");
            return;
        }
        if (frequency.getTotalItemCountCapacity() <= 0) {
            helper.fail("QIO drive array did not contribute capacity to the frequency");
            return;
        }
        long iron = frequency.massInsert(new ItemStack(Items.IRON_INGOT), 100, Action.EXECUTE);
        long gold = frequency.massInsert(new ItemStack(Items.GOLD_INGOT), 40, Action.EXECUTE);
        if (iron != 100 || gold != 40) {
            helper.fail("Could not seed QIO storage: iron=" + iron + ", gold=" + gold);
        }
    }

    private static int count(ItemStackHandler handler, Item item) {
        int total = 0;
        for (int slot = 0; slot < handler.getSlots(); slot++) {
            ItemStack stack = handler.getStackInSlot(slot);
            if (stack.is(item)) {
                total += stack.getCount();
            }
        }
        return total;
    }

    private static void assertCount(GameTestHelper helper, InventorySummary summary, Item item, int expected, String source) {
        int actual = summary.getCountOf(new ItemStack(item));
        if (actual != expected) {
            helper.fail("Expected " + expected + " " + item.getDescription().getString() + " in " + source
                    + ", found " + actual);
        }
    }
}
