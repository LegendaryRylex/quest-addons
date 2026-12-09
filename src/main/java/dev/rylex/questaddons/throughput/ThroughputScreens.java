package dev.rylex.questaddons.throughput;

import dev.ftb.mods.ftbquests.block.entity.TaskScreenAuxBlockEntity;
import dev.ftb.mods.ftbquests.block.entity.TaskScreenBlockEntity;
import dev.ftb.mods.ftbquests.registry.ModBlockEntityTypes;
import dev.rylex.questaddons.QuestAddons;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;
import net.neoforged.neoforge.transfer.ResourceHandler;
import net.neoforged.neoforge.transfer.energy.EnergyHandler;
import net.neoforged.neoforge.transfer.fluid.FluidResource;
import net.neoforged.neoforge.transfer.item.ItemResource;
import net.neoforged.neoforge.transfer.transaction.SnapshotJournal;
import net.neoforged.neoforge.transfer.transaction.TransactionContext;

@EventBusSubscriber(modid = QuestAddons.MOD_ID)
public final class ThroughputScreens {
    private ThroughputScreens() {}

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void registerCapabilities(RegisterCapabilitiesEvent event) {
        var core = ModBlockEntityTypes.CORE_TASK_SCREEN.get();
        var aux = ModBlockEntityTypes.AUX_TASK_SCREEN.get();
        event.registerBlockEntity(Capabilities.Item.BLOCK, core, (be, side) -> items(be));
        event.registerBlockEntity(Capabilities.Item.BLOCK, aux, (be, side) -> items(be));
        event.registerBlockEntity(Capabilities.Fluid.BLOCK, core, (be, side) -> fluids(be));
        event.registerBlockEntity(Capabilities.Fluid.BLOCK, aux, (be, side) -> fluids(be));
        event.registerBlockEntity(Capabilities.Energy.BLOCK, core, (be, side) -> energy(be));
        event.registerBlockEntity(Capabilities.Energy.BLOCK, aux, (be, side) -> energy(be));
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

    private static boolean feeds(BlockEntity be, ThroughputTask.Resource resource) {
        TaskScreenBlockEntity screen = core(be);
        return screen != null && screen.getTask() instanceof ThroughputTask task && task.getResource() == resource;
    }

    private static ResourceHandler<ItemResource> items(BlockEntity be) {
        return feeds(be, ThroughputTask.Resource.ITEM) ? new Items(core(be)) : null;
    }

    private static ResourceHandler<FluidResource> fluids(BlockEntity be) {
        return feeds(be, ThroughputTask.Resource.FLUID) ? new Fluids(core(be)) : null;
    }

    private static EnergyHandler energy(BlockEntity be) {
        return feeds(be, ThroughputTask.Resource.ENERGY) ? new Energy(core(be)) : null;
    }

    private static final class Pending extends SnapshotJournal<Long> {
        private final TaskScreenBlockEntity screen;
        private final ThroughputTask.Resource resource;
        private long amount;

        Pending(TaskScreenBlockEntity screen, ThroughputTask.Resource resource) {
            this.screen = screen;
            this.resource = resource;
        }

        long offer(long offered, TransactionContext transaction) {
            if (offered <= 0L
                    || !(screen.getTask() instanceof ThroughputTask task)
                    || task.getResource() != resource
                    || !task.isActive(screen.getCachedTeamData())) {
                return 0L;
            }
            updateSnapshots(transaction);
            amount += offered;
            return offered;
        }

        @Override
        protected Long createSnapshot() {
            return amount;
        }

        @Override
        protected void revertToSnapshot(Long snapshot) {
            amount = snapshot;
        }

        @Override
        protected void onRootCommit(Long original) {
            long committed = amount;
            amount = 0L;
            if (committed > 0L && screen.getTask() instanceof ThroughputTask task) {
                task.record(screen.getCachedTeamData(), resource, committed, false);
            }
        }
    }

    private static final class Items implements ResourceHandler<ItemResource> {
        private final TaskScreenBlockEntity screen;
        private final Pending pending;

        Items(TaskScreenBlockEntity screen) {
            this.screen = screen;
            this.pending = new Pending(screen, ThroughputTask.Resource.ITEM);
        }

        private boolean accepts(ItemResource resource) {
            return screen.getTask() instanceof ThroughputTask task && task.acceptsItem(resource.toStack());
        }

        @Override
        public int size() {
            return 1;
        }

        @Override
        public ItemResource getResource(int index) {
            return ItemResource.EMPTY;
        }

        @Override
        public long getAmountAsLong(int index) {
            return 0L;
        }

        @Override
        public long getCapacityAsLong(int index, ItemResource resource) {
            return resource.isEmpty() ? 64L : resource.getMaxStackSize();
        }

        @Override
        public boolean isValid(int index, ItemResource resource) {
            return index == 0 && accepts(resource);
        }

        @Override
        public int insert(int index, ItemResource resource, int amount, TransactionContext transaction) {
            if (index != 0 || resource.isEmpty() || !accepts(resource)) {
                return 0;
            }
            return (int) pending.offer(amount, transaction);
        }

        @Override
        public int extract(int index, ItemResource resource, int amount, TransactionContext transaction) {
            return 0;
        }
    }

    private static final class Fluids implements ResourceHandler<FluidResource> {
        private final TaskScreenBlockEntity screen;
        private final Pending pending;

        Fluids(TaskScreenBlockEntity screen) {
            this.screen = screen;
            this.pending = new Pending(screen, ThroughputTask.Resource.FLUID);
        }

        private boolean accepts(FluidResource resource) {
            return screen.getTask() instanceof ThroughputTask task && task.acceptsFluid(resource.getFluid());
        }

        @Override
        public int size() {
            return 1;
        }

        @Override
        public FluidResource getResource(int index) {
            return FluidResource.EMPTY;
        }

        @Override
        public long getAmountAsLong(int index) {
            return 0L;
        }

        @Override
        public long getCapacityAsLong(int index, FluidResource resource) {
            return Integer.MAX_VALUE;
        }

        @Override
        public boolean isValid(int index, FluidResource resource) {
            return index == 0 && accepts(resource);
        }

        @Override
        public int insert(int index, FluidResource resource, int amount, TransactionContext transaction) {
            if (index != 0 || resource.isEmpty() || !accepts(resource)) {
                return 0;
            }
            return (int) pending.offer(amount, transaction);
        }

        @Override
        public int extract(int index, FluidResource resource, int amount, TransactionContext transaction) {
            return 0;
        }
    }

    private static final class Energy implements EnergyHandler {
        private final Pending pending;

        Energy(TaskScreenBlockEntity screen) {
            this.pending = new Pending(screen, ThroughputTask.Resource.ENERGY);
        }

        @Override
        public long getAmountAsLong() {
            return 0L;
        }

        @Override
        public long getCapacityAsLong() {
            return Integer.MAX_VALUE;
        }

        @Override
        public int insert(int amount, TransactionContext transaction) {
            return (int) pending.offer(amount, transaction);
        }

        @Override
        public int extract(int amount, TransactionContext transaction) {
            return 0;
        }
    }
}
