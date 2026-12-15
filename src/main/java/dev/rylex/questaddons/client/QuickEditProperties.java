package dev.rylex.questaddons.client;

import dev.ftb.mods.ftblibrary.client.config.ConfigCallback;
import dev.ftb.mods.ftblibrary.client.config.EditableConfigGroup;
import dev.ftb.mods.ftblibrary.client.config.editable.EditableConfigValue;
import dev.ftb.mods.ftblibrary.client.config.gui.EditConfigScreen;
import dev.ftb.mods.ftblibrary.client.gui.input.MouseButton;
import dev.ftb.mods.ftblibrary.client.gui.theme.Theme;
import dev.ftb.mods.ftblibrary.client.gui.widget.ContextMenuItem;
import dev.ftb.mods.ftblibrary.client.gui.widget.Widget;
import dev.ftb.mods.ftblibrary.icon.Color4I;
import dev.ftb.mods.ftblibrary.icon.Icon;
import dev.ftb.mods.ftblibrary.icon.Icons;
import dev.ftb.mods.ftblibrary.util.TooltipList;
import dev.ftb.mods.ftbquests.quest.Quest;
import dev.ftb.mods.ftbquests.quest.QuestObject;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.Function;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;

public final class QuickEditProperties {
    private static final String ANCHOR_KEY = "ftbquests.gui.bulk_change_size";
    private static final String ROOT_ID = "ftbquests";
    private static final Set<String> SHARED = Set.of(
            "disable_toast",
            "appearance.shape",
            "appearance.size",
            "appearance.min_width",
            "appearance.icon_scale",
            "appearance.preset",
            "visibility.hide_until_deps_complete",
            "visibility.hide_until_deps_visible",
            "visibility.invisible",
            "visibility.invisible_until_tasks",
            "visibility.hide_details_until_startable",
            "visibility.hide_text_until_complete",
            "visibility.hide_lock_icon",
            "dependencies.dependency_requirement",
            "dependencies.min_required_dependencies",
            "dependencies.hide_dependency_lines",
            "dependencies.hide_dependent_lines",
            "dependencies.max_completable_dependents",
            "misc.disable_jei",
            "misc.can_repeat",
            "misc.repeat_cooldown",
            "misc.optional",
            "misc.ignore_reward_blocking",
            "misc.progression_mode",
            "misc.require_sequential_tasks");

    private QuickEditProperties() {}

    public static void insertInto(
            List<ContextMenuItem> menu, QuestObject clicked, List<QuestObject> targets, Runnable screen) {
        int anchor = MenuAnchors.indexOf(menu, ANCHOR_KEY);
        if (anchor >= 0 && !SelectionTargets.quests(targets).isEmpty()) {
            menu.add(
                    anchor + 1,
                    new ContextMenuItem(
                            Component.translatable("questaddons.gui.quick_edit", targets.size()),
                            Icons.SETTINGS,
                            button -> open(clicked, targets, screen)));
        }
    }

    private static void open(QuestObject clicked, List<QuestObject> targets, Runnable screen) {
        List<Quest> quests = SelectionTargets.quests(targets);
        Quest clickedQuest = SelectionTargets.questOf(clicked);
        Quest base = quests.contains(clickedQuest) ? clickedQuest : quests.getFirst();
        QuestObject baseTarget = targets.contains(clicked) ? clicked : base;
        Map<QuestObject, Map<String, EditableConfigValue<?>>> cache = new HashMap<>();
        Function<QuestObject, Map<String, EditableConfigValue<?>>> valuesOf =
                object -> cache.computeIfAbsent(object, SelectionTargets::values);
        List<Tracked<?>> tracked = new ArrayList<>();
        Component title = Component.translatable("questaddons.gui.quick_edit_title", targets.size());
        EditableConfigGroup root =
                new EditableConfigGroup(ROOT_ID, accepted -> {
                    if (accepted) {
                        apply(targets, quests, tracked);
                    }
                    screen.run();
                }) {
                    @Override
                    public Component getName() {
                        return title;
                    }
                };
        EditableConfigGroup questGroup = base.createSubGroup(root);
        base.fillConfigGroup(questGroup);
        Comparison comparison = key -> {
            boolean onTargets = SelectionTargets.isLinkKey(key);
            QuestObject own = onTargets ? baseTarget : base;
            return (onTargets ? targets : List.<QuestObject>copyOf(quests))
                    .stream()
                            .filter(object -> object != own)
                            .<EditableConfigValue<?>>map(
                                    object -> SelectionTargets.value(valuesOf.apply(object), object, key))
                            .toList();
        };
        Comparison seed = key -> SelectionTargets.isLinkKey(key) && baseTarget != base
                ? Collections.singletonList(SelectionTargets.value(valuesOf.apply(baseTarget), baseTarget, key))
                : List.of();
        keepShared(questGroup, questGroup.getPath() + ".", comparison, seed, tracked);
        new EditConfigScreen(root).openGui();
    }

    private static void keepShared(
            EditableConfigGroup group,
            String prefix,
            Comparison comparison,
            Comparison seed,
            List<Tracked<?>> tracked) {
        for (EditableConfigValue<?> value : List.copyOf(group.getValues())) {
            String key = value.getPath().substring(prefix.length());
            if (SHARED.contains(key)) {
                tracked.add(track(group, value, key, comparison.valuesFor(key), seed.valuesFor(key)));
            }
        }
        group.getValues().removeIf(value -> !(value instanceof Tracked));
        group.getSubgroups().forEach(sub -> keepShared(sub, prefix, comparison, seed, tracked));
        group.getSubgroups()
                .removeIf(sub -> sub.getValues().isEmpty() && sub.getSubgroups().isEmpty());
    }

    @SuppressWarnings("unchecked")
    private static <T> Tracked<T> track(
            EditableConfigGroup group,
            EditableConfigValue<T> value,
            String key,
            List<EditableConfigValue<?>> others,
            List<EditableConfigValue<?>> seed) {
        seed.stream()
                .filter(Objects::nonNull)
                .findFirst()
                .ifPresent(own -> value.setValue(value.copy((T) own.getValue())));
        boolean mixed = others.stream()
                .anyMatch(other -> other != null && !value.isEqual(value.getValue(), (T) other.getValue()));
        Tracked<T> tracked = new Tracked<>(value, key, mixed);
        group.add(value.id, tracked, value.getValue(), ignored -> {}, value.getDefaultValue());
        return tracked;
    }

    private static void apply(List<QuestObject> targets, List<Quest> quests, List<Tracked<?>> tracked) {
        List<Tracked<?>> touched =
                tracked.stream().filter(value -> value.touched).toList();
        if (touched.isEmpty()) {
            return;
        }
        Set<QuestObject> objects = new LinkedHashSet<>(targets);
        objects.addAll(quests);
        List<QuestObject> changed = new ArrayList<>();
        for (QuestObject object : objects) {
            Map<String, EditableConfigValue<?>> values = SelectionTargets.values(object);
            boolean edited = false;
            for (Tracked<?> value : touched) {
                boolean applies = SelectionTargets.isLinkKey(value.key)
                        ? targets.contains(object)
                        : object instanceof Quest quest && quests.contains(quest);
                if (applies && value.transferTo(SelectionTargets.value(values, object, value.key))) {
                    edited = true;
                }
            }
            if (edited) {
                changed.add(object);
            }
        }
        SelectionTargets.send(changed);
        Hints.toast(Component.translatable(
                touched.size() == 1 ? "questaddons.gui.quick_edit_done_one" : "questaddons.gui.quick_edit_done",
                touched.size(),
                changed.size()));
    }

    @FunctionalInterface
    private interface Comparison {
        List<EditableConfigValue<?>> valuesFor(String key);
    }

    private static final class Tracked<T> extends EditableConfigValue<T> {
        private static final Component MIXED =
                Component.translatable("questaddons.gui.quick_edit_mixed").withStyle(ChatFormatting.ITALIC);

        private final EditableConfigValue<T> original;
        private final String key;
        private final boolean mixed;
        private boolean touched;

        private Tracked(EditableConfigValue<T> original, String key, boolean mixed) {
            this.original = original;
            this.key = key;
            this.mixed = mixed;
        }

        @SuppressWarnings("unchecked")
        private boolean transferTo(EditableConfigValue<?> target) {
            if (target == null) {
                return false;
            }
            EditableConfigValue<T> typed = (EditableConfigValue<T>) target;
            typed.setValue(original.copy(original.getValue()));
            typed.applyValue();
            return true;
        }

        private boolean showsMixed() {
            return mixed && !touched;
        }

        @Override
        public T getValue() {
            return original.getValue();
        }

        @Override
        public void setValue(T value) {
            original.setValue(value);
        }

        @Override
        public boolean isEqual(T first, T second) {
            return original.isEqual(first, second);
        }

        @Override
        public T copy(T value) {
            return original.copy(value);
        }

        @Override
        public Color4I getColor(T value, Theme theme) {
            return showsMixed()
                    ? (theme.hasDarkBackground() ? Color4I.GRAY : Color4I.DARK_GRAY)
                    : original.getColor(original.getValue(), theme);
        }

        @Override
        public Component getStringForGUI(T value) {
            return showsMixed() ? MIXED : original.getStringForGUI(original.getValue());
        }

        @Override
        public Icon<?> getIcon(T value) {
            return original.getIcon(original.getValue());
        }

        @Override
        public String getNameKey() {
            return original.getNameKey();
        }

        @Override
        public String getTooltip() {
            return original.getTooltip();
        }

        @Override
        public boolean getCanEdit() {
            return original.getCanEdit();
        }

        @Override
        public void addInfo(TooltipList list, Theme theme) {
            original.addInfo(list, theme);
        }

        @Override
        public void onClicked(Widget clicked, MouseButton button, ConfigCallback callback) {
            original.onClicked(clicked, button, accepted -> {
                touched |= accepted;
                callback.save(accepted);
            });
        }

        @Override
        public void applyValue() {}
    }
}
