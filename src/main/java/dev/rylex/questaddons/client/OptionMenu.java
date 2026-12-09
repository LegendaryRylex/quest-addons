package dev.rylex.questaddons.client;

import dev.ftb.mods.ftblibrary.client.gui.widget.BaseScreen;
import dev.ftb.mods.ftblibrary.client.gui.widget.ContextMenu;
import dev.ftb.mods.ftblibrary.client.gui.widget.ContextMenuItem;
import dev.ftb.mods.ftblibrary.client.gui.widget.Widget;
import java.util.List;

public final class OptionMenu {
    private OptionMenu() {}

    public static void open(Widget anchor, List<ContextMenuItem> options) {
        ContextMenu menu = new ContextMenu(anchor.getParent(), options);
        BaseScreen gui = anchor.getGui();
        gui.openContextMenu(menu);
        int x = MenuPlacement.beside(
                anchor.getX(), anchor.getX() + anchor.width, menu.width, gui.getX(), gui.getX() + gui.width);
        int y = MenuPlacement.within(anchor.getY(), menu.height, gui.getY(), gui.getY() + gui.height);
        menu.setPos(x - anchor.getX() + anchor.getPosX(), y - anchor.getY() + anchor.getPosY());
    }

    public static void openBelow(Widget anchor, List<ContextMenuItem> options) {
        ContextMenu menu = new ContextMenu(anchor.getParent(), options);
        BaseScreen gui = anchor.getGui();
        gui.openContextMenu(menu);
        int x = MenuPlacement.within(anchor.getMouseX(), menu.width, gui.getX(), gui.getX() + gui.width);
        int y = MenuPlacement.below(
                anchor.getY(), anchor.getY() + anchor.height, menu.height, gui.getY(), gui.getY() + gui.height);
        menu.setPos(x - anchor.getX() + anchor.getPosX(), y - anchor.getY() + anchor.getPosY());
    }
}
