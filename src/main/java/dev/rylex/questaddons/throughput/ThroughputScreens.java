package dev.rylex.questaddons.throughput;

import dev.ftb.mods.ftbquests.block.entity.TaskScreenAuxBlockEntity;
import dev.ftb.mods.ftbquests.block.entity.TaskScreenBlockEntity;
import dev.ftb.mods.ftbquests.quest.TeamData;
import dev.ftb.mods.ftbquests.registry.ModBlockEntityTypes;
import dev.rylex.questaddons.QuestAddons;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;
import net.neoforged.neoforge.energy.IEnergyStorage;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import net.neoforged.neoforge.items.IItemHandler;

@EventBusSubscriber(modid = QuestAddons.MOD_ID)
public final class ThroughputScreens {
    private ThroughputScreens() {}

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void registerCapabilities(RegisterCapabilitiesEvent event) {
        var core = ModBlockEntityTypes.CORE_TASK_SCREEN.get();
        var aux = ModBlockEntityTypes.AUX_TASK_SCREEN.get();
        event.registerBlockEntity(Capabilities.ItemHandler.BLOCK, core, (be, side) -> items(be));
        event.registerBlockEntity(Capabilities.ItemHandler.BLOCK, aux, (be, side) -> items(be));
        event.registerBlockEntity(Capabilities.FluidHandler.BLOCK, core, (be, side) -> fluids(be));
        event.registerBlockEntity(Capabilities.FluidHandler.BLOCK, aux, (be, side) -> fluids(be));
        event.registerBlockEntity(Capabilities.EnergyStorage.BLOCK, core, (be, side) -> energy(be));
        event.registerBlockEntity(Capabilities.EnergyStorage.BLOCK, aux, (be, side) -> energy(be));
    }

    private static TaskScreenBlockEntity core(BlockEntity be) {
        if (be instanceof TaskScreenBlockEntity screen) {
            return screen;
        }
        if (be instanceof TaskScreenAuxBlockEntity auxScreen) {
            return auxScreen.getCoreScreen().orElse(null);
        }
        return null;
    }

    private static IItemHandler items(BlockEntity be) {
        TaskScreenBlockEntity screen = core(be);
        return screen != null
                        && screen.getTask() instanceof ThroughputTask task
                        && task.getResource() == ThroughputTask.Resource.ITEM
                ? new Items(screen, task)
                : null;
    }

    private static IFluidHandler fluids(BlockEntity be) {
        TaskScreenBlockEntity screen = core(be);
        return screen != null
                        && screen.getTask() instanceof ThroughputTask task
                        && task.getResource() == ThroughputTask.Resource.FLUID
                ? new Fluids(screen, task)
                : null;
    }

    private static IEnergyStorage energy(BlockEntity be) {
        TaskScreenBlockEntity screen = core(be);
        return screen != null
                        && screen.getTask() instanceof ThroughputTask task
                        && task.getResource() == ThroughputTask.Resource.ENERGY
                ? new Energy(screen, task)
                : null;
    }

    private record Items(TaskScreenBlockEntity screen, ThroughputTask task) implements IItemHandler {
        @Override
        public int getSlots() {
            return 1;
        }

        @Override
        public ItemStack getStackInSlot(int slot) {
            return ItemStack.EMPTY;
        }

        @Override
        public ItemStack insertItem(int slot, ItemStack stack, boolean simulate) {
            if (slot != 0 || stack.isEmpty() || !task.acceptsItem(stack)) {
                return stack;
            }
            TeamData data = screen.getCachedTeamData();
            long accepted = task.record(data, ThroughputTask.Resource.ITEM, stack.getCount(), simulate);
            return stack.copyWithCount((int) (stack.getCount() - accepted));
        }

        @Override
        public ItemStack extractItem(int slot, int amount, boolean simulate) {
            return ItemStack.EMPTY;
        }

        @Override
        public int getSlotLimit(int slot) {
            return 64;
        }

        @Override
        public boolean isItemValid(int slot, ItemStack stack) {
            return slot == 0 && task.acceptsItem(stack);
        }
    }

    private record Fluids(TaskScreenBlockEntity screen, ThroughputTask task) implements IFluidHandler {
        @Override
        public int getTanks() {
            return 1;
        }

        @Override
        public net.neoforged.neoforge.fluids.FluidStack getFluidInTank(int tank) {
            return net.neoforged.neoforge.fluids.FluidStack.EMPTY;
        }

        @Override
        public int getTankCapacity(int tank) {
            return Integer.MAX_VALUE;
        }

        @Override
        public boolean isFluidValid(int tank, net.neoforged.neoforge.fluids.FluidStack stack) {
            return tank == 0 && task.acceptsFluid(stack.getFluid());
        }

        @Override
        public int fill(net.neoforged.neoforge.fluids.FluidStack resource, FluidAction action) {
            if (resource.isEmpty() || !task.acceptsFluid(resource.getFluid())) {
                return 0;
            }
            return (int) task.record(
                    screen.getCachedTeamData(), ThroughputTask.Resource.FLUID, resource.getAmount(), action.simulate());
        }

        @Override
        public net.neoforged.neoforge.fluids.FluidStack drain(
                net.neoforged.neoforge.fluids.FluidStack resource, FluidAction action) {
            return net.neoforged.neoforge.fluids.FluidStack.EMPTY;
        }

        @Override
        public net.neoforged.neoforge.fluids.FluidStack drain(int maxDrain, FluidAction action) {
            return net.neoforged.neoforge.fluids.FluidStack.EMPTY;
        }
    }

    private record Energy(TaskScreenBlockEntity screen, ThroughputTask task) implements IEnergyStorage {
        @Override
        public int receiveEnergy(int maxReceive, boolean simulate) {
            return (int) task.record(screen.getCachedTeamData(), ThroughputTask.Resource.ENERGY, maxReceive, simulate);
        }

        @Override
        public int extractEnergy(int maxExtract, boolean simulate) {
            return 0;
        }

        @Override
        public int getEnergyStored() {
            return 0;
        }

        @Override
        public int getMaxEnergyStored() {
            return Integer.MAX_VALUE;
        }

        @Override
        public boolean canExtract() {
            return false;
        }

        @Override
        public boolean canReceive() {
            return true;
        }
    }
}
