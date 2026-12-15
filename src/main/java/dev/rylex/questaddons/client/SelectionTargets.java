package dev.rylex.questaddons.client;

import dev.ftb.mods.ftblibrary.client.config.EditableConfigGroup;
import dev.ftb.mods.ftblibrary.client.config.editable.EditableConfigValue;
import dev.ftb.mods.ftblibrary.platform.network.Play2ServerNetworking;
import dev.ftb.mods.ftbquests.net.EditObjectMessage;
import dev.ftb.mods.ftbquests.quest.Movable;
import dev.ftb.mods.ftbquests.quest.Quest;
import dev.ftb.mods.ftbquests.quest.QuestLink;
import dev.ftb.mods.ftbquests.quest.QuestObject;
import dev.ftb.mods.ftbquests.quest.QuestObjectBase;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

public final class SelectionTargets {
    private static final String ROOT_ID = "ftbquests";
    private static final int EDIT_BATCH = 32;
    private static final Map<String, String> LINK_KEYS = Map.of("appearance.shape", "shape", "appearance.size", "size");

    private SelectionTargets() {}

    public static List<QuestObject> drawn(List<Movable> selected) {
        return selected.stream()
                .filter(movable -> movable instanceof Quest || movable instanceof QuestLink)
                .map(QuestObject.class::cast)
                .distinct()
                .toList();
    }

    public static List<Quest> quests(List<QuestObject> targets) {
        return targets.stream()
                .map(SelectionTargets::questOf)
                .filter(Objects::nonNull)
                .distinct()
                .toList();
    }

    public static Quest questOf(QuestObject object) {
        if (object instanceof QuestLink link) {
            return link.getQuest().orElse(null);
        }
        return object instanceof Quest quest ? quest : null;
    }

    public static boolean isLinkKey(String questKey) {
        return LINK_KEYS.containsKey(questKey);
    }

    public static Map<String, EditableConfigValue<?>> values(QuestObject object) {
        EditableConfigGroup group = object.createSubGroup(new EditableConfigGroup(ROOT_ID));
        object.fillConfigGroup(group);
        Map<String, EditableConfigValue<?>> values = new HashMap<>();
        collect(group, group.getPath() + ".", values);
        return values;
    }

    public static EditableConfigValue<?> value(
            Map<String, EditableConfigValue<?>> values, QuestObject object, String questKey) {
        return values.get(object instanceof QuestLink ? LINK_KEYS.getOrDefault(questKey, questKey) : questKey);
    }

    public static EditableConfigValue<?> value(QuestObject object, String questKey) {
        return value(values(object), object, questKey);
    }

    @SuppressWarnings("unchecked")
    public static <T> boolean set(QuestObject object, String questKey, T newValue) {
        EditableConfigValue<T> target = (EditableConfigValue<T>) value(object, questKey);
        if (target == null) {
            return false;
        }
        target.setValue(newValue);
        target.applyValue();
        return true;
    }

    public static void send(List<? extends QuestObjectBase> objects) {
        for (int from = 0; from < objects.size(); from += EDIT_BATCH) {
            Play2ServerNetworking.send(EditObjectMessage.forQuestObjects(
                    List.copyOf(objects.subList(from, Math.min(objects.size(), from + EDIT_BATCH)))));
        }
    }

    private static void collect(EditableConfigGroup group, String prefix, Map<String, EditableConfigValue<?>> values) {
        group.getValues().forEach(value -> values.put(value.getPath().substring(prefix.length()), value));
        group.getSubgroups().forEach(sub -> collect(sub, prefix, values));
    }
}
