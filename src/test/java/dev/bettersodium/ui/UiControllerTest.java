package dev.bettersodium.ui;

import static org.junit.jupiter.api.Assertions.*;

import dev.bettersodium.core.BetterSodiumConfig;
import dev.bettersodium.core.ParticleVisibility;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

class UiControllerTest {

    static final class FakePainter implements Painter {
        final List<String> texts = new ArrayList<>();
        int clipDepth;
        @Override public void fill(int x, int y, int w, int h, int argb) { assertTrue(w >= 0 && h >= 0, "negative size"); }
        @Override public void text(String s, int x, int y, int argb) { texts.add(s); assertEquals(0xFF, argb >>> 24, "text must be opaque"); }
        @Override public int textWidth(String s) { return s.length() * 6; }
        @Override public int lineHeight() { return 9; }
        @Override public void pushClip(Rect r) { clipDepth++; }
        @Override public void popClip() { clipDepth--; }
    }

    /** In-memory stand-in for vanilla settings. */
    static final class FakeVanilla implements VanillaSettings {
        final Map<String, Object> m = new HashMap<>();
        FakeVanilla() {
            m.put("rd", 12); m.put("sd", 12); m.put("br", Brightness.NORMAL); m.put("gui", 0); m.put("fs", false);
            m.put("vs", true); m.put("fps", 120); m.put("atk", AttackIndicator.CROSSHAIR); m.put("auto", true);
            m.put("part", ParticleLevel.ALL); m.put("sl", true); m.put("bb", 2); m.put("ed", 100); m.put("sh", true); m.put("mm", 4);
        }
        @SuppressWarnings("unchecked")
        private <T> Binding<T> b(String k) { return new Binding<>(() -> (T) m.get(k), v -> m.put(k, v)); }
        public Binding<Integer> renderDistance() { return b("rd"); }
        public Binding<Integer> simulationDistance() { return b("sd"); }
        public Binding<Brightness> brightness() { return b("br"); }
        public Binding<Integer> guiScale() { return b("gui"); }
        public Binding<Boolean> fullscreen() { return b("fs"); }
        public Binding<Boolean> vsync() { return b("vs"); }
        public Binding<Integer> maxFramerate() { return b("fps"); }
        public Binding<AttackIndicator> attackIndicator() { return b("atk"); }
        public Binding<Boolean> autosaveIndicator() { return b("auto"); }
        public Binding<ParticleLevel> particles() { return b("part"); }
        public Binding<Boolean> smoothLighting() { return b("sl"); }
        public Binding<Integer> biomeBlend() { return b("bb"); }
        public Binding<Integer> entityDistancePercent() { return b("ed"); }
        public Binding<Boolean> entityShadows() { return b("sh"); }
        public Binding<Integer> mipmapLevels() { return b("mm"); }
    }

    final FakeVanilla vanilla = new FakeVanilla();
    final BetterSodiumConfig cfg = new BetterSodiumConfig();
    int applied = 0, closed = 0;

    private UiController make() {
        UiController c = new UiController(PageCatalog.build(vanilla, cfg), "Better Sodium", "1.21.11", () -> closed++, () -> applied++);
        c.resize(640, 360);
        return c;
    }

    private static void click(UiController c, Rect r) { c.mouseClicked(r.x() + r.w() / 2.0, r.y() + r.h() / 2.0, 0); }
    /** Click the left part of a row: toggles / cycles, away from the slider area and reset arrow. */
    private static void clickName(UiController c, Rect r) { c.mouseClicked(r.x() + 8, r.y() + r.h() / 2.0, 0); }

    @Test void hasTheFivePagesInOrder() {
        OptionBook b = PageCatalog.build(vanilla, cfg);
        List<String> names = new ArrayList<>();
        for (OptionPage p : b.pages()) names.add(p.name());
        assertEquals("[General, Quality, Performance, Advanced, Particles]", names.toString());
    }

    @Test void rendersEveryPageWithBalancedClips() {
        UiController c = make();
        for (int i = 0; i < 5; i++) {
            click(c, c.tab(i));
            assertEquals(i, c.selectedPage());
            FakePainter p = new FakePainter();
            c.render(p, 5, 5);
            assertEquals(0, p.clipDepth);
            assertTrue(p.texts.contains("Better Sodium") && p.texts.contains("Apply") && p.texts.contains("Done"));
        }
    }

    @Test void smallWindowDoesNotCrash() {
        UiController c = make();
        c.resize(300, 200);
        c.render(new FakePainter(), 5, 5);
    }

    @Test void sliderDragAppliesAndResetArrowRestoresDefault() {
        UiController c = make();
        Rect row = c.optionRow(0); // Render Distance
        c.mouseClicked(c.sliderX(0) + c.sliderW(), row.y() + 8, 0); // far right = max
        c.mouseReleased();
        assertEquals(12, vanilla.m.get("rd"), "not applied yet");
        c.mouseClicked(row.right() - 4, row.y() + 8, 0); // reset arrow
        click(c, c.applyButton());
        assertEquals(0, applied, "back at baseline: nothing to apply");
        c.mouseClicked(c.sliderX(0) + c.sliderW(), row.y() + 8, 0);
        c.mouseReleased();
        click(c, c.applyButton());
        assertEquals(32, vanilla.m.get("rd"));
        assertEquals(1, applied);
        c.mouseClicked(row.right() - 4, row.y() + 8, 0); // reset to default 12 (now dirty vs applied)
        click(c, c.applyButton());
        assertEquals(12, vanilla.m.get("rd"));
    }

    @Test void checkboxToggleCycleAndDoneDiscards() {
        UiController c = make();
        // General: 0 render, 1 sim, 2 brightness, 3 gui, 4 fullscreen, 5 fs-res (disabled), 6 vsync
        clickName(c, c.optionRow(4));
        clickName(c, c.optionRow(2));
        click(c, c.applyButton());
        assertEquals(true, vanilla.m.get("fs"));
        assertEquals(VanillaSettings.Brightness.BRIGHT, vanilla.m.get("br"));
        clickName(c, c.optionRow(4));
        click(c, c.doneButton());
        assertEquals(1, closed);
        assertEquals(true, vanilla.m.get("fs"), "Done discards pending changes");
    }

    @Test void disabledOptionsCannotBeChanged() {
        UiController c = make();
        Rect row = c.optionRow(5); // Fullscreen Resolution
        clickName(c, row);
        c.mouseClicked(row.right() - 4, row.y() + 8, 0);
        click(c, c.applyButton());
        assertEquals(0, applied);
        click(c, c.tab(4)); // Particles: Firework (row 2) is not implemented
        clickName(c, c.optionRow(2));
        c.mouseClicked(c.optionRow(2).right() - 4, c.optionRow(2).y() + 8, 0);
        click(c, c.applyButton());
        assertEquals(0, applied);
    }

    @Test void explosionToggleHidesParticlesAndPersists() {
        ParticleVisibility.showExplosion = true;
        ParticleVisibility.showExplosionEmitter = true;
        UiController c = make();
        click(c, c.tab(4));
        clickName(c, c.optionRow(0)); // Explosion
        clickName(c, c.optionRow(1)); // Explosion Emitter
        assertTrue(ParticleVisibility.showExplosion, "nothing changes before Apply");
        click(c, c.applyButton());
        assertFalse(ParticleVisibility.showExplosion);
        assertFalse(ParticleVisibility.showExplosionEmitter);
        assertFalse(cfg.showExplosion);
        assertEquals(1, applied);
        // reset arrow brings it back
        Rect row = c.optionRow(0);
        c.mouseClicked(row.right() - 4, row.y() + 8, 0);
        click(c, c.applyButton());
        assertTrue(ParticleVisibility.showExplosion);
        assertFalse(ParticleVisibility.showExplosionEmitter);
        ParticleVisibility.showExplosion = true;
        ParticleVisibility.showExplosionEmitter = true;
    }

    @Test void searchFindsAcrossPagesAndEscapeClears() {
        UiController c = make();
        click(c, c.searchRect());
        for (char ch : "vsync".toCharArray()) assertTrue(c.charTyped(ch));
        FakePainter p = new FakePainter();
        c.render(p, 0, 0);
        assertTrue(p.texts.contains("VSync"));
        assertFalse(p.texts.contains("Render Distance"));
        assertTrue(c.backspace());
        assertEquals("vsyn", c.searchText());
        assertTrue(c.escape());
        assertEquals("", c.searchText());
        assertFalse(c.escape());
    }

    @Test void scrollIsClamped() {
        UiController c = make();
        click(c, c.tab(1)); // Quality is long
        Rect row = c.optionRow(0);
        c.mouseScrolled(row.x() + 10, row.y() + 5, -100);
        int max = c.scrollOffset();
        assertTrue(max > 0);
        c.mouseScrolled(row.x() + 10, row.y() + 5, -100);
        assertEquals(max, c.scrollOffset());
        c.mouseScrolled(row.x() + 10, row.y() + 5, 100);
        assertEquals(0, c.scrollOffset());
        c.render(new FakePainter(), 0, 0);
    }

    @Test void typingIgnoredWhenSearchNotFocused() {
        assertFalse(make().charTyped('a'));
    }
}
