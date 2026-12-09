package dev.rylex.questaddons.throughput;

import de.marhali.json5.Json5Object;
import dev.ftb.mods.ftblibrary.client.config.EditableConfigGroup;
import dev.ftb.mods.ftblibrary.client.gui.widget.Widget;
import dev.ftb.mods.ftblibrary.client.util.ClientUtils;
import dev.ftb.mods.ftblibrary.client.util.PositionedIngredient;
import dev.ftb.mods.ftblibrary.client.util.TextureAtlasSpriteRef;
import dev.ftb.mods.ftblibrary.icon.Color4I;
import dev.ftb.mods.ftblibrary.icon.Icon;
import dev.ftb.mods.ftblibrary.icon.ItemIcon;
import dev.ftb.mods.ftblibrary.json5.Json5Util;
import dev.ftb.mods.ftblibrary.platform.fluid.FluidStack;
import dev.ftb.mods.ftblibrary.util.NameMap;
import dev.ftb.mods.ftblibrary.util.StringUtils;
import dev.ftb.mods.ftblibrary.util.TooltipList;
import dev.ftb.mods.ftbquests.integration.item_filtering.ItemMatchingSystem;
import dev.ftb.mods.ftbquests.integration.item_filtering.ItemMatchingSystem.ComponentMatchType;
import dev.ftb.mods.ftbquests.item.MissingItem;
import dev.ftb.mods.ftbquests.quest.Quest;
import dev.ftb.mods.ftbquests.quest.TeamData;
import dev.ftb.mods.ftbquests.quest.task.FluidTask;
import dev.ftb.mods.ftbquests.quest.task.Task;
import dev.ftb.mods.ftbquests.quest.task.TaskType;
import dev.ftb.mods.ftbquests.quest.task.TaskTypes;
import dev.rylex.questaddons.QuestAddons;
import java.util.Optional;
import net.minecraft.ChatFormatting;
import net.minecraft.core.HolderLookup;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.Fluids;

public class ThroughputTask extends Task {
    public static final Identifier TYPE_ID = Identifier.fromNamespaceAndPath(QuestAddons.MOD_ID, "throughput");
    public static final String LANG = "questaddons.task.throughput";
    private static final int DEFAULT_WINDOW = 20;
    private static final int DEFAULT_GRACE = 20;
    private static final long DEFAULT_RATE = 8L;
    private static final long DEFAULT_DURATION = 1200L;
    private static final long DEFAULT_REGRESSION = 20L;
    private static TaskType type;

    private Resource resource = Resource.ITEM;
    private ItemStack item = ItemStack.EMPTY;
    private ComponentMatchType matchComponents = ComponentMatchType.NONE;
    private FluidStack fluid = defaultFluid();
    private long requiredRate = DEFAULT_RATE;
    private long duration = DEFAULT_DURATION;
    private int window = DEFAULT_WINDOW;
    private int graceTicks = DEFAULT_GRACE;
    private FailureMode failureMode = FailureMode.RESET;
    private long regressionRate = DEFAULT_REGRESSION;

    public ThroughputTask(long id, Quest quest) {
        super(id, quest);
    }

    public static void register() {
        if (type == null) {
            type = TaskTypes.register(TYPE_ID, ThroughputTask::new, () -> ItemIcon.ofItem(Items.HOPPER));
        }
    }

    public static TaskType type() {
        return type;
    }

    @Override
    public TaskType getType() {
        return type;
    }

    @Override
    public long getMaxProgress() {
        return duration;
    }

    @Override
    public String formatMaxProgress() {
        return formatTicks(duration);
    }

    @Override
    public String formatProgress(TeamData teamData, long progress) {
        String text = formatTicks(progress);
        if (teamData == null) {
            return text;
        }
        return ThroughputTelemetry.get(teamData.getTeamId(), id)
                .map(entry -> text + " (" + formatRate(entry.currentRate()) + ")")
                .orElse(text);
    }

    @Override
    public boolean consumesResources() {
        return true;
    }

    @Override
    public boolean canInsertItem() {
        return resource == Resource.ITEM;
    }

    @Override
    public MutableComponent getAltTitle() {
        return Component.literal(formatRate(requiredRate) + " for " + formatTicks(duration));
    }

    @Override
    public Icon<?> getAltIcon() {
        return switch (resource) {
            case ITEM -> item.isEmpty() ? ItemIcon.ofItem(Items.HOPPER) : ItemIcon.ofItemStack(item);
            case FLUID ->
                new TextureAtlasSpriteRef(ClientUtils.getStillTexture(fluid))
                        .createIcon(Color4I.rgb(ClientUtils.getFluidColor(fluid)));
            case ENERGY -> ItemIcon.ofItem(Items.REDSTONE);
        };
    }

    @Override
    public Optional<PositionedIngredient> getIngredient(Widget widget) {
        return switch (resource) {
            case ITEM -> PositionedIngredient.of(item, widget);
            case FLUID -> PositionedIngredient.of(fluid, widget);
            case ENERGY -> super.getIngredient(widget);
        };
    }

    public Resource getResource() {
        return resource;
    }

    public long getRequiredRate() {
        return requiredRate;
    }

    public int getWindow() {
        return Math.max(1, window);
    }

    public int getGraceTicks() {
        return Math.max(0, graceTicks);
    }

    public FailureMode getFailureMode() {
        return failureMode;
    }

    public long getRegressionRate() {
        return Math.max(1L, regressionRate);
    }

    public boolean acceptsItem(ItemStack stack) {
        return resource == Resource.ITEM
                && !stack.isEmpty()
                && !(item.getItem() instanceof MissingItem)
                && ItemMatchingSystem.INSTANCE.doesItemMatch(
                        item, stack, matchComponents, getQuestFile().holderLookup());
    }

    public boolean acceptsFluid(Fluid candidate) {
        return resource == Resource.FLUID && fluid.fluid() == candidate;
    }

    public boolean acceptsEnergy() {
        return resource == Resource.ENERGY;
    }

    public boolean isActive(TeamData data) {
        return data != null && data.canStartTasks(getQuest()) && checkTaskSequence(data) && !data.isCompleted(this);
    }

    public long record(TeamData data, Resource kind, long amount, boolean simulate) {
        if (amount <= 0L || resource != kind || !isActive(data)) {
            return 0L;
        }
        if (!simulate) {
            ThroughputTracker.record(data.getTeamId(), this, amount);
        }
        return amount;
    }

    public String formatRate(long rate) {
        return switch (resource) {
            case ITEM -> rate + " items/s";
            case FLUID -> FluidTask.getVolumeString(rate) + "/s";
            case ENERGY -> rate + " FE/s";
        };
    }

    @Override
    public void writeData(Json5Object json, HolderLookup.Provider provider) {
        super.writeData(json, provider);
        json.addProperty("resource", Resource.NAME_MAP.getName(resource));
        switch (resource) {
            case ITEM -> {
                Json5Util.store(json, provider, "item", ItemStack.CODEC, item.copyWithCount(1));
                if (matchComponents != ComponentMatchType.NONE) {
                    json.addProperty("match_components", ComponentMatchType.NAME_MAP.getName(matchComponents));
                }
            }
            case FLUID -> Json5Util.store(json, provider, "fluid", FluidStack.CODEC, fluid);
            case ENERGY -> {}
        }
        json.addProperty("required_rate", requiredRate);
        json.addProperty("duration", duration);
        json.addProperty("window", window);
        json.addProperty("grace_ticks", graceTicks);
        json.addProperty("failure_mode", FailureMode.NAME_MAP.getName(failureMode));
        if (failureMode == FailureMode.REGRESS) {
            json.addProperty("regression_rate", regressionRate);
        }
    }

    @Override
    public void readData(Json5Object json, HolderLookup.Provider provider) {
        super.readData(json, provider);
        resource = Json5Util.getString(json, "resource")
                .map(Resource.NAME_MAP::get)
                .orElse(Resource.ITEM);
        item = Json5Util.getJson5Object(json, "item")
                .map(object -> itemOrMissingFromJson(object, provider))
                .orElse(ItemStack.EMPTY);
        matchComponents = Json5Util.getString(json, "match_components")
                .map(ComponentMatchType.NAME_MAP::get)
                .orElse(ComponentMatchType.NONE);
        fluid = Json5Util.fetch(json, provider, "fluid", FluidStack.CODEC)
                .filter(read -> !read.isEmpty() && read.amount() > 0L)
                .orElseGet(ThroughputTask::defaultFluid);
        requiredRate = orDefault(Json5Util.getLong(json, "required_rate").orElse(0L), DEFAULT_RATE);
        duration = orDefault(Json5Util.getLong(json, "duration").orElse(0L), DEFAULT_DURATION);
        window = Json5Util.getInt(json, "window").map(v -> clamp(v, 1, 1200)).orElse(DEFAULT_WINDOW);
        graceTicks = Json5Util.getInt(json, "grace_ticks")
                .map(v -> clamp(v, 0, 1200))
                .orElse(DEFAULT_GRACE);
        failureMode = Json5Util.getString(json, "failure_mode")
                .map(FailureMode.NAME_MAP::get)
                .orElse(FailureMode.RESET);
        regressionRate = orDefault(Json5Util.getLong(json, "regression_rate").orElse(0L), DEFAULT_REGRESSION);
    }

    @Override
    public void writeNetData(RegistryFriendlyByteBuf buffer) {
        super.writeNetData(buffer);
        Resource.NAME_MAP.write(buffer, resource);
        ItemStack.OPTIONAL_STREAM_CODEC.encode(buffer, item);
        ComponentMatchType.NAME_MAP.write(buffer, matchComponents);
        FluidStack.STREAM_CODEC.encode(buffer, fluid);
        buffer.writeVarLong(requiredRate);
        buffer.writeVarLong(duration);
        buffer.writeVarInt(window);
        buffer.writeVarInt(graceTicks);
        FailureMode.NAME_MAP.write(buffer, failureMode);
        buffer.writeVarLong(regressionRate);
    }

    @Override
    public void readNetData(RegistryFriendlyByteBuf buffer) {
        super.readNetData(buffer);
        resource = Resource.NAME_MAP.read(buffer);
        item = ItemStack.OPTIONAL_STREAM_CODEC.decode(buffer);
        matchComponents = ComponentMatchType.NAME_MAP.read(buffer);
        fluid = FluidStack.STREAM_CODEC.decode(buffer);
        requiredRate = buffer.readVarLong();
        duration = buffer.readVarLong();
        window = buffer.readVarInt();
        graceTicks = buffer.readVarInt();
        failureMode = FailureMode.NAME_MAP.read(buffer);
        regressionRate = buffer.readVarLong();
    }

    @Override
    public void fillConfigGroup(EditableConfigGroup config) {
        super.fillConfigGroup(config);
        config.addEnum("resource", resource, v -> resource = v, Resource.NAME_MAP)
                .setNameKey(LANG + ".resource");
        switch (resource) {
            case ITEM -> {
                config.addItemStack("item", item, v -> item = v, ItemStack.EMPTY, false, false)
                        .setNameKey(LANG + ".item");
                config.addEnum(
                                "match_components",
                                matchComponents,
                                v -> matchComponents = v,
                                ComponentMatchType.NAME_MAP)
                        .setNameKey(LANG + ".match_components");
            }
            case FLUID ->
                config.addFluidStack(
                                "fluid",
                                fluid,
                                v -> fluid = v,
                                new FluidStack(Fluids.WATER, FluidStack.bucketFluidAmount()),
                                false)
                        .setNameKey(LANG + ".fluid");
            case ENERGY -> {}
        }
        config.addLong("required_rate", requiredRate, v -> requiredRate = v, DEFAULT_RATE, 1L, Long.MAX_VALUE)
                .setNameKey(LANG + ".required_rate");
        config.addLong("duration", duration, v -> duration = v, DEFAULT_DURATION, 1L, Long.MAX_VALUE)
                .setNameKey(LANG + ".duration");
        config.addInt("window", window, v -> window = v, DEFAULT_WINDOW, 1, 1200)
                .setNameKey(LANG + ".window");
        config.addInt("grace_ticks", graceTicks, v -> graceTicks = v, DEFAULT_GRACE, 0, 1200)
                .setNameKey(LANG + ".grace_ticks");
        config.addEnum("failure_mode", failureMode, v -> failureMode = v, FailureMode.NAME_MAP)
                .setNameKey(LANG + ".failure_mode");
        if (failureMode == FailureMode.REGRESS) {
            config.addLong(
                            "regression_rate",
                            regressionRate,
                            v -> regressionRate = v,
                            DEFAULT_REGRESSION,
                            1L,
                            Long.MAX_VALUE)
                    .setNameKey(LANG + ".regression_rate");
        }
    }

    @Override
    public void addMouseOverText(TooltipList list, TeamData teamData) {
        list.blankLine();
        list.add(Component.translatable(LANG + ".tooltip.required", formatRate(requiredRate))
                .withStyle(ChatFormatting.GRAY));
        list.add(Component.translatable(LANG + ".tooltip.duration", formatTicks(duration))
                .withStyle(ChatFormatting.GRAY));
        list.add(
                Component.translatable(LANG + ".tooltip.window", formatTicks(getWindow()), formatTicks(getGraceTicks()))
                        .withStyle(ChatFormatting.GRAY));
        if (teamData != null) {
            ThroughputTelemetry.get(teamData.getTeamId(), id)
                    .ifPresent(entry ->
                            list.add(Component.translatable(LANG + ".tooltip.current", formatRate(entry.currentRate()))
                                    .withStyle(ChatFormatting.YELLOW)));
        }
    }

    private static FluidStack defaultFluid() {
        return new FluidStack(Fluids.WATER, FluidStack.bucketFluidAmount());
    }

    private static long orDefault(long value, long fallback) {
        return value <= 0L ? fallback : value;
    }

    private static int clamp(int value, int min, int max) {
        return Math.max(min, Math.min(max, value));
    }

    private static String formatTicks(long ticks) {
        if (ticks % 20L == 0L) {
            return StringUtils.formatDouble(ticks / 20.0, true) + "s";
        }
        return ticks + " ticks";
    }

    public enum Resource {
        ITEM("item"),
        FLUID("fluid"),
        ENERGY("energy");

        public static final NameMap<Resource> NAME_MAP = NameMap.of(ITEM, values())
                .id(v -> v.id)
                .baseNameKey(LANG + ".resource")
                .create();

        private final String id;

        Resource(String id) {
            this.id = id;
        }
    }

    public enum FailureMode {
        RESET("reset"),
        REGRESS("regress");

        public static final NameMap<FailureMode> NAME_MAP = NameMap.of(RESET, values())
                .id(v -> v.id)
                .baseNameKey(LANG + ".failure_mode")
                .create();

        private final String id;

        FailureMode(String id) {
            this.id = id;
        }
    }
}
