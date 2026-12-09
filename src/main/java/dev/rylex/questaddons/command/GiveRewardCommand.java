package dev.rylex.questaddons.command;

import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.RequiredArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.brigadier.exceptions.DynamicCommandExceptionType;
import com.mojang.brigadier.exceptions.SimpleCommandExceptionType;
import com.mojang.brigadier.suggestion.SuggestionProvider;
import dev.ftb.mods.ftblibrary.integration.currency.CurrencyHelper;
import dev.ftb.mods.ftblibrary.integration.currency.CurrencyProvider;
import dev.ftb.mods.ftbquests.quest.Chapter;
import dev.ftb.mods.ftbquests.quest.Quest;
import dev.ftb.mods.ftbquests.quest.QuestObjectBase;
import dev.ftb.mods.ftbquests.quest.ServerQuestFile;
import dev.ftb.mods.ftbquests.quest.loot.RewardTable;
import dev.ftb.mods.ftbquests.quest.loot.WeightedReward;
import dev.ftb.mods.ftbquests.quest.reward.ChoiceReward;
import dev.ftb.mods.ftbquests.quest.reward.CurrencyReward;
import dev.ftb.mods.ftbquests.quest.reward.Reward;
import dev.rylex.questaddons.QuestAddons;
import dev.rylex.questaddons.data.PendingRewardChoices;
import java.util.Collection;
import java.util.Optional;
import java.util.stream.Stream;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.permissions.Permissions;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.RegisterCommandsEvent;

@EventBusSubscriber(modid = QuestAddons.MOD_ID)
public final class GiveRewardCommand {
    private static final String KEY = "questaddons.give_reward.";
    private static final SimpleCommandExceptionType NO_FILE =
            new SimpleCommandExceptionType(Component.translatable(KEY + "no_file"));
    private static final SimpleCommandExceptionType NO_CURRENCY =
            new SimpleCommandExceptionType(Component.translatable(KEY + "no_currency"));
    private static final SimpleCommandExceptionType NOTHING_PENDING =
            new SimpleCommandExceptionType(Component.translatable("questaddons.reward_choice.nothing_pending"));
    private static final SimpleCommandExceptionType CHOICE_NEEDS_CLIENT =
            new SimpleCommandExceptionType(Component.translatableWithFallback(
                    "questaddons.reward_choice.no_client", "Choosing a reward needs Quest Addons on your client"));
    private static final SimpleCommandExceptionType BLOCKED =
            new SimpleCommandExceptionType(Component.translatable(KEY + "blocked"));
    private static final DynamicCommandExceptionType NO_TABLE =
            new DynamicCommandExceptionType(name -> Component.translatable(KEY + "no_table", name));
    private static final DynamicCommandExceptionType EMPTY_TABLE =
            new DynamicCommandExceptionType(title -> Component.translatable(KEY + "empty_table", title));
    private static final DynamicCommandExceptionType NO_REWARD =
            new DynamicCommandExceptionType(id -> Component.translatable(KEY + "no_reward", id));

    private static final SuggestionProvider<CommandSourceStack> TABLES = (context, builder) ->
            SharedSuggestionProvider.suggest(tableNames().map(StringArgumentType::escapeIfRequired), builder);
    private static final SuggestionProvider<CommandSourceStack> REWARDS =
            (context, builder) -> SharedSuggestionProvider.suggest(rewardIds(), builder);

    private GiveRewardCommand() {}

    @SubscribeEvent
    public static void register(RegisterCommandsEvent event) {
        event.getDispatcher()
                .register(Commands.literal("ftbquests")
                        .then(Commands.literal("give_reward")
                                .requires(source -> source.permissions().hasPermission(Permissions.COMMANDS_GAMEMASTER))
                                .then(Commands.argument("players", EntityArgument.players())
                                        .then(Commands.literal("currency")
                                                .then(Commands.argument("amount", IntegerArgumentType.integer(1))
                                                        .executes(context -> currency(
                                                                context,
                                                                IntegerArgumentType.getInteger(context, "amount")))))
                                        .then(Commands.literal("roll")
                                                .then(tableArgument()
                                                        .executes(context -> roll(context, 1))
                                                        .then(Commands.argument(
                                                                        "rolls", IntegerArgumentType.integer(1, 1000))
                                                                .executes(context -> roll(
                                                                        context,
                                                                        IntegerArgumentType.getInteger(
                                                                                context, "rolls"))))))
                                        .then(Commands.literal("all")
                                                .then(tableArgument().executes(GiveRewardCommand::all)))
                                        .then(Commands.literal("choice")
                                                .then(tableArgument().executes(GiveRewardCommand::choice)))
                                        .then(Commands.literal("reward")
                                                .then(Commands.argument("reward", StringArgumentType.word())
                                                        .suggests(REWARDS)
                                                        .executes(GiveRewardCommand::reward)))))
                        .then(Commands.literal("choose_reward").executes(GiveRewardCommand::chooseReward)));
    }

    private static RequiredArgumentBuilder<CommandSourceStack, String> tableArgument() {
        return Commands.argument("table", StringArgumentType.string()).suggests(TABLES);
    }

    private static int currency(CommandContext<CommandSourceStack> context, int amount) throws CommandSyntaxException {
        ServerQuestFile file = file();
        CurrencyProvider provider = CurrencyHelper.getInstance().getProvider();
        if (!provider.isValidProvider()) {
            throw NO_CURRENCY.create();
        }
        Collection<ServerPlayer> players = EntityArgument.getPlayers(context, "players");
        Quest quest = detachedQuest(file);
        Collection<ServerPlayer> paid = players.stream()
                .filter(player -> new CurrencyReward(0L, quest, amount).tryClaim(player, true))
                .toList();
        if (paid.isEmpty()) {
            throw BLOCKED.create();
        }
        return success(context, paid, "currency", amount, provider.coinName(amount > 1));
    }

    private static int roll(CommandContext<CommandSourceStack> context, int rolls) throws CommandSyntaxException {
        RewardTable table = table(context);
        Collection<ServerPlayer> players = EntityArgument.getPlayers(context, "players");
        for (ServerPlayer player : players) {
            for (WeightedReward reward : table.generateWeightedRandomRewards(player.getRandom(), rolls, true)) {
                give(context, player, reward.getReward());
            }
        }
        return rolls == 1
                ? success(context, players, "roll", label(table))
                : success(context, players, "roll_times", label(table), rolls);
    }

    private static int all(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
        RewardTable table = table(context);
        Collection<ServerPlayer> players = EntityArgument.getPlayers(context, "players");
        for (ServerPlayer player : players) {
            table.getWeightedRewards().forEach(reward -> give(context, player, reward.getReward()));
        }
        return success(context, players, "all", label(table));
    }

    private static int choice(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
        return grantChoice(context, table(context));
    }

    private static int reward(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
        ServerQuestFile file = file();
        String id = StringArgumentType.getString(context, "reward");
        Reward reward = file.getReward(parseId(id));
        if (reward == null) {
            throw NO_REWARD.create(id);
        }
        if (reward instanceof ChoiceReward choiceReward) {
            RewardTable table = choiceReward.getTable();
            if (table == null) {
                throw EMPTY_TABLE.create(reward.getTitle());
            }
            return grantChoice(context, table);
        }
        Collection<ServerPlayer> players = EntityArgument.getPlayers(context, "players");
        Collection<ServerPlayer> given =
                players.stream().filter(player -> reward.tryClaim(player, true)).toList();
        if (given.isEmpty()) {
            throw BLOCKED.create();
        }
        return success(context, given, "reward", reward.getTitle());
    }

    private static int chooseReward(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
        ServerPlayer player = context.getSource().getPlayerOrException();
        if (!PendingRewardChoices.hasPending(player)) {
            throw NOTHING_PENDING.create();
        }
        if (!PendingRewardChoices.open(player)) {
            throw CHOICE_NEEDS_CLIENT.create();
        }
        return 1;
    }

    private static int grantChoice(CommandContext<CommandSourceStack> context, RewardTable table)
            throws CommandSyntaxException {
        if (table.getWeightedRewards().isEmpty()) {
            throw EMPTY_TABLE.create(label(table));
        }
        Collection<ServerPlayer> players = EntityArgument.getPlayers(context, "players");
        Collection<ServerPlayer> able =
                players.stream().filter(PendingRewardChoices::canChoose).toList();
        for (ServerPlayer player : players) {
            if (!able.contains(player)) {
                context.getSource().sendFailure(Component.translatable(KEY + "no_client", player.getDisplayName()));
            }
        }
        if (able.isEmpty()) {
            return 0;
        }
        able.forEach(player -> PendingRewardChoices.grant(player, table));
        return success(context, able, "choice", label(table));
    }

    private static void give(CommandContext<CommandSourceStack> context, ServerPlayer player, Reward reward) {
        if (!PendingRewardChoices.give(player, reward)
                && reward instanceof ChoiceReward
                && !PendingRewardChoices.canChoose(player)) {
            context.getSource().sendFailure(Component.translatable(KEY + "no_client", player.getDisplayName()));
        }
    }

    private static int success(
            CommandContext<CommandSourceStack> context, Collection<ServerPlayer> players, String key, Object... args) {
        Object[] withTarget =
                Stream.concat(Stream.of(args), Stream.of(target(players))).toArray();
        context.getSource().sendSuccess(() -> Component.translatable(KEY + key, withTarget), true);
        return players.size();
    }

    private static Component target(Collection<ServerPlayer> players) {
        return players.size() == 1
                ? players.iterator().next().getDisplayName()
                : Component.translatable(KEY + "players", players.size());
    }

    private static RewardTable table(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
        ServerQuestFile file = file();
        String name = StringArgumentType.getString(context, "table");
        return file.getRewardTables().stream()
                .filter(table ->
                        tableName(table).equals(name) || table.getCodeString().equalsIgnoreCase(name))
                .findFirst()
                .orElseThrow(() -> NO_TABLE.create(name));
    }

    private static Stream<String> tableNames() {
        return loadedFile().stream()
                .flatMap(file -> file.getRewardTables().stream())
                .map(GiveRewardCommand::tableName);
    }

    private static Stream<String> rewardIds() {
        return loadedFile().stream()
                .flatMap(file -> file.getAllObjects().stream())
                .filter(object -> object instanceof Reward)
                .map(object -> object.getCodeString());
    }

    private static Component label(RewardTable table) {
        return Component.literal(tableName(table));
    }

    private static String tableName(RewardTable table) {
        return table.getPath()
                .map(path -> path.getFileName().toString())
                .map(name -> name.contains(".") ? name.substring(0, name.lastIndexOf('.')) : name)
                .orElseGet(table::getCodeString);
    }

    private static long parseId(String id) throws CommandSyntaxException {
        try {
            return QuestObjectBase.parseCodeString(id);
        } catch (NumberFormatException e) {
            throw NO_REWARD.create(id);
        }
    }

    private static Quest detachedQuest(ServerQuestFile file) {
        return new Quest(-1L, new Chapter(-1L, file, file.getDefaultChapterGroup()));
    }

    private static ServerQuestFile file() throws CommandSyntaxException {
        return loadedFile().orElseThrow(NO_FILE::create);
    }

    private static Optional<ServerQuestFile> loadedFile() {
        return ServerQuestFile.exists() ? Optional.of(ServerQuestFile.getInstance()) : Optional.empty();
    }
}
