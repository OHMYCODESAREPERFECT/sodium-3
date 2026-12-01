package dev.bettersodium.client;

import dev.bettersodium.ui.OptionBook;
import dev.bettersodium.ui.UiController;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.CharacterEvent;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;

/**
 * Thin Minecraft Screen that forwards events to the tested UiController.
 * UNVERIFIED against 1.21.11: the input event types (MouseButtonEvent, KeyEvent, CharacterEvent) were
 * introduced in 1.21.9; their package and accessor names must be confirmed in Phase 0.
 */
public final class BetterSodiumScreen extends Screen {
    private static final int KEY_ESCAPE = 256, KEY_BACKSPACE = 259;

    private final Screen parent;
    private final UiController ui;

    public BetterSodiumScreen(Screen parent, OptionBook book, String version, Runnable onApplied) {
        super(Component.literal("Better Sodium"));
        this.parent = parent;
        this.ui = new UiController(book, "Better Sodium", version, this::onClose, onApplied);
    }

    @Override protected void init() { ui.resize(this.width, this.height); }

    @Override public void render(GuiGraphics g, int mouseX, int mouseY, float delta) {
        ui.render(new GuiPainter(g, this.font), mouseX, mouseY);
    }

    @Override public boolean mouseClicked(MouseButtonEvent e, boolean doubleClick) {
        return ui.mouseClicked(e.x(), e.y(), e.button()) || super.mouseClicked(e, doubleClick);
    }

    @Override public boolean mouseDragged(MouseButtonEvent e, double dx, double dy) {
        return ui.mouseDragged(e.x()) || super.mouseDragged(e, dx, dy);
    }

    @Override public boolean mouseReleased(MouseButtonEvent e) {
        return ui.mouseReleased() || super.mouseReleased(e);
    }

    @Override public boolean mouseScrolled(double x, double y, double scrollX, double scrollY) {
        return ui.mouseScrolled(x, y, scrollY) || super.mouseScrolled(x, y, scrollX, scrollY);
    }

    @Override public boolean charTyped(CharacterEvent e) {
        return ui.charTyped(e.codepoint()) || super.charTyped(e);
    }

    @Override public boolean keyPressed(KeyEvent e) {
        if (e.key() == KEY_ESCAPE && ui.escape()) return true;
        if (e.key() == KEY_BACKSPACE && ui.backspace()) return true;
        return super.keyPressed(e);
    }

    @Override public void onClose() { this.minecraft.setScreen(parent); }
}
