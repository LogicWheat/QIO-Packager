package dev.qiopackager.qio;

import dev.qiofluiddrive.qio.FluidFrequencyStorage;
import dev.qiofluiddrive.qio.FluidNetworkHandler;
import java.util.List;
import mekanism.api.Action;
import mekanism.api.fluid.IExtendedFluidTank;
import mekanism.api.fluid.IMekanismFluidHandler;
import net.minecraft.core.Direction;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import org.jetbrains.annotations.Nullable;

/**
 * NeoForge fluid handler view of a QIO Dashboard's fluid storage.
 *
 * <p>Create: Fluid Logistic's Fluid Packager uses the generic NeoForge
 * {@link IFluidHandler} methods ({@code getTanks}, {@code getFluidInTank},
 * {@code drain}, {@code fill}) and sees every stored QIO fluid through the
 * delegated {@link FluidNetworkHandler}.</p>
 *
 * <p>Mekanism's looking-at integrations (Jade, The One Probe, WTHIT) treat any
 * QIO Dashboard fluid capability as a block tank and render every non-empty tank
 * in the tooltip. Since a QIO network can hold dozens or hundreds of different
 * fluids, that list would overflow the screen. This class also implements
 * {@link IMekanismFluidHandler} but reports an empty Mekanism tank list, so
 * Jade and friends add no fluid lines for the dashboard, while generic
 * {@link IFluidHandler} consumers such as the Fluid Packager still see all
 * fluids.</p>
 */
public final class QIOFluidDashboardHandler implements IFluidHandler, IMekanismFluidHandler {
    private final FluidNetworkHandler generic;

    public QIOFluidDashboardHandler(FluidFrequencyStorage storage) {
        this.generic = new FluidNetworkHandler(storage);
    }

    // ------------------------------------------------------------------
    // Generic NeoForge IFluidHandler view (used by Create's Fluid Packager)
    // ------------------------------------------------------------------

    @Override
    public int getTanks() {
        return generic.getTanks();
    }

    @Override
    public FluidStack getFluidInTank(int tank) {
        return generic.getFluidInTank(tank);
    }

    @Override
    public int getTankCapacity(int tank) {
        return generic.getTankCapacity(tank);
    }

    @Override
    public boolean isFluidValid(int tank, FluidStack stack) {
        return generic.isFluidValid(tank, stack);
    }

    @Override
    public int fill(FluidStack resource, FluidAction action) {
        return generic.fill(resource, action);
    }

    @Override
    public FluidStack drain(FluidStack resource, FluidAction action) {
        return generic.drain(resource, action);
    }

    @Override
    public FluidStack drain(int maxDrain, FluidAction action) {
        return generic.drain(maxDrain, action);
    }

    // ------------------------------------------------------------------
    // Mekanism looking-at view: deliberately report no displayable tanks,
    // so Mekanism's Jade/TOP/WTHIT integration does not list QIO fluids.
    // ------------------------------------------------------------------

    @Override
    public List<IExtendedFluidTank> getFluidTanks(@Nullable Direction side) {
        return List.of();
    }

    @Override
    public int getTanks(@Nullable Direction side) {
        return 0;
    }

    @Override
    public FluidStack getFluidInTank(int tank, @Nullable Direction side) {
        return FluidStack.EMPTY;
    }

    @Override
    public void setFluidInTank(int tank, FluidStack stack, @Nullable Direction side) {
    }

    @Override
    public int getTankCapacity(int tank, @Nullable Direction side) {
        return 0;
    }

    @Override
    public boolean isFluidValid(int tank, FluidStack stack, @Nullable Direction side) {
        return false;
    }

    @Override
    public FluidStack insertFluid(int tank, FluidStack stack, @Nullable Direction side, Action action) {
        return stack;
    }

    @Override
    public FluidStack extractFluid(int tank, int amount, @Nullable Direction side, Action action) {
        return FluidStack.EMPTY;
    }

    @Override
    public void onContentsChanged() {
    }
}