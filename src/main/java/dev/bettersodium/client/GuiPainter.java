package dev.bettersodium.client;

import dev.bettersodium.ui.Painter;
import dev.bettersodium.ui.Rect;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;

/**
 * The only class that draws through Minecraft. UNVERIFIED against 1.21.11: method names follow Mojang
 * mappings as I know them (GuiGraphics.fill / drawString / enableScissor). Fix any compile errors here.
 */
final class GuiPainter implements Painter {
    private final GuiGraphics g;
    private final Font font;

    GuiPainter(GuiGraphics g, Font font) { this.g = g; this.font = font; }

    @Override public void fill(int x, int y, int w, int h, int argb) { g.fill(x, y, x + w, y + h, argb); }
    @Override public void text(String s, int x, int y, int argb) { g.drawString(font, s, x, y, argb); }
    @Override public int textWidth(String s) { return font.width(s); }
    @Override public int lineHeight() { return font.lineHeight; }
    @Override public void pushClip(Rect r) { g.enableScissor(r.x(), r.y(), r.right(), r.bottom()); }
    @Override public void popClip() { g.disableScissor(); }
}
