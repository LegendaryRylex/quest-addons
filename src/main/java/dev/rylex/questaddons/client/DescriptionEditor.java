package dev.rylex.questaddons.client;

import dev.ftb.mods.ftbquests.quest.Quest;
import java.util.Optional;
import org.jetbrains.annotations.Nullable;

public interface DescriptionEditor {
    @Nullable
    Quest questaddons$previewQuest();

    void questaddons$fixJson();

    void questaddons$removeJson();

    void questaddons$insert(DescriptionInsert insert, int anchorX, int anchorY, boolean fresh);

    Optional<String> questaddons$cursorLine();

    void questaddons$addSnippet(String text);

    void questaddons$newSnippet();

    EditorButtonRow questaddons$buttonRow();

    SnippetCapturePrompt questaddons$capturePrompt();
}
