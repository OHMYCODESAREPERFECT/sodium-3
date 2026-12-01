package dev.bettersodium.ui;

/** Minimal drawing surface. The only Minecraft-specific adapter lives in the client package. */
public interface Painter {
    void fill(int x, int y, int w, int h, int argb);
    void text(String s, int x, int y, int argb);
    int textWidth(String s);
    int lineHeight();
    void pushClip(Rect r);
    void popClip();
}
