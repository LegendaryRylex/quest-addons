package dev.rylex.questaddons.client;

import dev.ftb.mods.ftblibrary.client.gui.widget.Widget;
import java.util.List;
import java.util.Optional;

public interface DescriptionEditor {
    void questaddons$fixJson();

    void questaddons$removeJson();

    Optional<String> questaddons$cursorLine();

    void questaddons$insert(DescriptionInsert insert, int anchorX, int anchorY, boolean fresh);

    void questaddons$addSnippet(String text);

    void questaddons$newSnippet();

    SnippetCapturePrompt questaddons$capturePrompt();

    boolean questaddons$hasPreview();

    boolean questaddons$previewFits();

    void questaddons$togglePreview();

    List<Widget> questaddons$previewWidgets();
}
