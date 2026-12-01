package dev.bettersodium.ui;

import java.util.ArrayList;
import java.util.List;

/**
 * Sodium 0.8-style options screen in red: a header with logo + page tabs on the left, option rows on the
 * right (name left, value or checkbox right, reset arrow when not default, struck-through when unavailable,
 * scrollbar), floating tooltip, Apply / Done buttons. Pure Java so it can be unit-tested; the Minecraft
 * Screen only forwards events.
 */
public final class UiController {
    static final int PAD = 8, ROW_H = 18, HEADER_H = 14, BTN_H = 20, BTN_W = 66, SIDEBAR_W = 124, GAP = 6,
            LIST_W = 380, TAB_H = 20, LOGO_H = 36, SEARCH_H = 16, RESET_W = 16, SLIDER_W = 150,
            SCROLL_W = 6, MAX_SEARCH = 40;

    private record Row(String header, boolean separator, UiOption option, int y) {}

    private final OptionBook book;
    private final String title, subtitle;
    private final Runnable onClose, onApplied;

    private int width, height, selected, scroll;
    private String search = "";
    private boolean searchFocused;
    private IntOption dragging;
    private int dragLeft, dragWidth;
    private Rect sidebar, list, searchBox, applyBtn, doneBtn;

    public UiController(OptionBook book, String title, String subtitle, Runnable onClose, Runnable onApplied) {
        this.book = book; this.title = title; this.subtitle = subtitle; this.onClose = onClose; this.onApplied = onApplied;
    }

    public void resize(int w, int h) {
        width = w; height = h;
        int blockW = Math.min(w - 2 * PAD, SIDEBAR_W + GAP + LIST_W);
        int x0 = (w - blockW) / 2;
        int btnTop = h - PAD - BTN_H;
        sidebar = new Rect(x0, PAD, Math.min(SIDEBAR_W, blockW / 3), LOGO_H + 4 + book.pages().size() * (TAB_H + 2) + 4);
        int listX = sidebar.right() + GAP;
        int top = PAD + SEARCH_H + 4;
        list = new Rect(listX, top, Math.max(80, x0 + blockW - listX), Math.max(40, btnTop - 4 - top));
        searchBox = new Rect(list.right() - Math.min(150, list.w()), PAD, Math.min(150, list.w()), SEARCH_H);
        doneBtn = new Rect(list.right() - BTN_W, btnTop, BTN_W, BTN_H);
        applyBtn = new Rect(doneBtn.x() - 2 - BTN_W, btnTop, BTN_W, BTN_H);
        scroll = Math.min(scroll, maxScroll());
    }

    // ---- rows ----------------------------------------------------------------------------------

    private List<Row> rows() {
        List<Row> rows = new ArrayList<>();
        int y = 0;
        if (!search.isBlank()) {
            String last = null;
            for (OptionBook.Match m : book.search(search)) {
                if (!m.page().name().equals(last)) {
                    rows.add(new Row(m.page().name(), last != null, null, y)); y += HEADER_H; last = m.page().name();
                }
                rows.add(new Row(null, false, m.option(), y)); y += ROW_H;
            }
        } else if (!book.pages().isEmpty()) {
            boolean first = true;
            for (OptionPage.OptionGroup g : book.pages().get(selected).groups()) {
                if (!g.name().isEmpty()) { rows.add(new Row(g.name(), !first, null, y)); y += HEADER_H; }
                else if (!first) { rows.add(new Row(null, true, null, y)); y += 3; }
                for (UiOption o : g.options()) { rows.add(new Row(null, false, o, y)); y += ROW_H; }
                first = false;
            }
        }
        return rows;
    }

    private static int rowHeight(Row r) { return r.option() != null ? ROW_H : (r.header() != null ? HEADER_H : 3); }

    private int contentHeight() {
        List<Row> r = rows();
        return r.isEmpty() ? 0 : r.get(r.size() - 1).y() + rowHeight(r.get(r.size() - 1));
    }

    private int maxScroll() { return list == null ? 0 : Math.max(0, contentHeight() - list.h()); }
    private boolean hasScrollbar() { return contentHeight() > list.h(); }
    private int rowRight() { return list.right() - (hasScrollbar() ? SCROLL_W + 2 : 0); }

    private Rect rowRect(Row r) { return new Rect(list.x(), list.y() + r.y() - scroll, rowRight() - list.x(), rowHeight(r)); }
    private Rect resetRect(Row r) { Rect rr = rowRect(r); return new Rect(rr.right() - RESET_W, rr.y(), RESET_W, rr.h()); }
    private Rect tabRect(int i) { return new Rect(sidebar.x() + 4, sidebar.y() + LOGO_H + 4 + i * (TAB_H + 2), sidebar.w() - 8, TAB_H); }

    private Row rowAt(double mx, double my) {
        if (!list.contains(mx, my)) return null;
        for (Row r : rows()) if (r.option() != null && rowRect(r).contains(mx, my)) return r;
        return null;
    }

    // ---- rendering -----------------------------------------------------------------------------

    private static final String[] LOGO = {
        "......##......", ".....####.....", "....######....", "...###..###...", "..###....###..",
        "..##..##..##..", "..##.####.##..", "..##.####.##..", "..###.##.###..", "...###..###...",
        "....######....", ".....####....." };
    private static final String[] RESET = {
        "..#####..", ".#.....#.", "#.......#", "#.......#", "###.....#", ".#......#", "..#....#.", "...####.." };

    private void bitmap(Painter p, String[] bm, int x, int y, int scale, int argb) {
        for (int r = 0; r < bm.length; r++)
            for (int c = 0; c < bm[r].length(); c++)
                if (bm[r].charAt(c) == '#') p.fill(x + c * scale, y + r * scale, scale, scale, argb);
    }

    private void outline(Painter p, Rect r, int argb) {
        p.fill(r.x(), r.y(), r.w(), 1, argb); p.fill(r.x(), r.bottom() - 1, r.w(), 1, argb);
        p.fill(r.x(), r.y(), 1, r.h(), argb); p.fill(r.right() - 1, r.y(), 1, r.h(), argb);
    }

    public void render(Painter p, int mx, int my) {
        p.fill(0, 0, width, height, RedTheme.BACKDROP);

        // sidebar: logo + title + tabs
        p.fill(sidebar.x(), sidebar.y(), sidebar.w(), sidebar.h(), RedTheme.PANEL);
        bitmap(p, LOGO, sidebar.x() + 8, sidebar.y() + 9, 2, RedTheme.ACCENT_BRIGHT);
        p.text(title, sidebar.x() + 40, sidebar.y() + 8, RedTheme.TEXT);
        p.text(subtitle, sidebar.x() + 40, sidebar.y() + 8 + p.lineHeight() + 2, RedTheme.TEXT_DIM);
        for (int i = 0; i < book.pages().size(); i++) {
            Rect t = tabRect(i);
            boolean sel = i == selected && search.isBlank();
            if (sel) { p.fill(t.x(), t.y(), t.w(), t.h(), RedTheme.ACCENT_DIM); p.fill(t.x(), t.y(), 2, t.h(), RedTheme.ACCENT); }
            else if (t.contains(mx, my)) p.fill(t.x(), t.y(), t.w(), t.h(), RedTheme.ROW_HOVER);
            p.text(book.pages().get(i).name(), t.x() + 8, t.y() + 6, sel ? RedTheme.TEXT : RedTheme.TAB_TEXT);
        }

        // search
        p.fill(searchBox.x(), searchBox.y(), searchBox.w(), searchBox.h(), RedTheme.PANEL);
        if (searchFocused) outline(p, searchBox, RedTheme.ACCENT);
        p.text(search.isEmpty() ? "Search..." : search, searchBox.x() + 4, searchBox.y() + 4, search.isEmpty() ? RedTheme.TEXT_DISABLED : RedTheme.TEXT);
        if (searchFocused) p.fill(searchBox.x() + 4 + (search.isEmpty() ? 0 : p.textWidth(search)), searchBox.y() + 3, 1, 10, RedTheme.ACCENT_BRIGHT);

        // rows
        p.pushClip(list);
        List<Row> rows = rows();
        if (rows.isEmpty()) p.text(search.isBlank() ? "No options" : "No results", list.x() + PAD, list.y() + PAD, RedTheme.TEXT_DISABLED);
        Row hover = rowAt(mx, my);
        for (Row r : rows) {
            Rect rr = rowRect(r);
            if (rr.bottom() < list.y() || rr.y() > list.bottom()) continue;
            if (r.option() == null) {
                if (r.separator()) p.fill(rr.x(), rr.y() + 1, rr.w(), 1, RedTheme.SEPARATOR);
                if (r.header() != null) p.text(r.header(), rr.x() + 4, rr.y() + 3, RedTheme.ACCENT_BRIGHT);
                continue;
            }
            drawRow(p, r, rr, r == hover, mx, my);
        }
        p.popClip();
        if (hasScrollbar()) drawScrollbar(p);

        // buttons
        boolean dirty = book.hasDirty();
        button(p, applyBtn, "Apply", dirty, mx, my);
        button(p, doneBtn, "Done", true, mx, my);

        if (hover != null) drawTooltip(p, hover, mx, my);
    }

    private void drawRow(Painter p, Row r, Rect rr, boolean hovered, int mx, int my) {
        UiOption o = r.option();
        p.fill(rr.x(), rr.y(), rr.w(), rr.h(), RedTheme.ROW_BG);
        if (hovered && o.enabled()) { p.fill(rr.x(), rr.y(), rr.w(), rr.h(), 0x20FFFFFF); outline(p, rr, RedTheme.OUTLINE); }
        int nameColor = !o.enabled() ? RedTheme.TEXT_DISABLED : (o.isDirty() ? RedTheme.ACCENT_BRIGHT : RedTheme.TEXT);
        int ty = rr.y() + (rr.h() - p.lineHeight()) / 2 + 1;
        p.text(o.name(), rr.x() + 6, ty, nameColor);
        if (!o.enabled()) p.fill(rr.x() + 6, ty + p.lineHeight() / 2, p.textWidth(o.name()), 1, RedTheme.TEXT_DISABLED);

        int valueRight = rr.right() - RESET_W - 4;
        if (o.kind() == UiOption.Kind.TOGGLE) {
            Rect box = new Rect(valueRight - 11, rr.y() + (rr.h() - 11) / 2, 11, 11);
            outline(p, box, o.enabled() ? RedTheme.OUTLINE : RedTheme.TEXT_DISABLED);
            if (o.checked()) p.fill(box.x() + 2, box.y() + 2, 7, 7, o.enabled() ? RedTheme.ACCENT : RedTheme.TEXT_DISABLED);
        } else {
            String v = o.valueText();
            p.text(v, valueRight - p.textWidth(v), ty, o.enabled() ? RedTheme.TEXT : RedTheme.TEXT_DISABLED);
        }
        if (o instanceof IntOption s && o.enabled() && (hovered || dragging == o)) {
            int sx = rr.right() - RESET_W - SLIDER_W;
            p.fill(sx, rr.bottom() - 3, SLIDER_W - 4, 1, RedTheme.SEPARATOR);
            p.fill(sx, rr.bottom() - 3, (int) Math.round((SLIDER_W - 4) * s.fraction()), 2, RedTheme.ACCENT);
        }
        if (o.enabled() && !o.isDefault()) {
            Rect rs = new Rect(rr.right() - RESET_W, rr.y(), RESET_W, rr.h());
            p.fill(rs.x(), rs.y(), rs.w(), rs.h(), RedTheme.RESET_BG);
            bitmap(p, RESET, rs.x() + 4, rs.y() + (rs.h() - RESET.length) / 2, 1, RedTheme.RESET_ICON);
        }
    }

    private void drawScrollbar(Painter p) {
        int x = list.right() - SCROLL_W, h = list.h();
        p.fill(x, list.y(), SCROLL_W, h, RedTheme.SCROLL_TRACK);
        outline(p, new Rect(x, list.y(), SCROLL_W, h), RedTheme.SEPARATOR);
        int thumbH = Math.max(16, (int) ((long) h * h / contentHeight()));
        int ms = maxScroll();
        int ty = list.y() + (ms == 0 ? 0 : (int) ((long) (h - thumbH) * scroll / ms));
        p.fill(x + 1, ty + 1, SCROLL_W - 2, thumbH - 2, RedTheme.SCROLL_THUMB);
    }

    private void button(Painter p, Rect r, String label, boolean enabled, int mx, int my) {
        p.fill(r.x(), r.y(), r.w(), r.h(), enabled && r.contains(mx, my) ? RedTheme.BUTTON_HOVER : RedTheme.BUTTON);
        if (enabled && r.contains(mx, my)) outline(p, r, RedTheme.OUTLINE);
        p.text(label, r.x() + (r.w() - p.textWidth(label)) / 2, r.y() + 6, enabled ? RedTheme.TEXT : RedTheme.TEXT_DISABLED);
    }

    private void drawTooltip(Painter p, Row r, int mx, int my) {
        UiOption o = r.option();
        int w = 190;
        List<String> lines = wrap(p, o.tooltip(), w - 10);
        int h = 8 + p.lineHeight() + 4 + lines.size() * (p.lineHeight() + 2);
        Rect rr = rowRect(r);
        int x = Math.min(width - w - 4, Math.max(4, mx + 10));
        int y = rr.bottom() + 2;
        if (y + h > height - 4) y = Math.max(4, rr.y() - h - 2);
        p.fill(x - 1, y - 1, w + 2, h + 2, RedTheme.ACCENT);
        p.fill(x, y, w, h, 0xF0101010);
        p.text(o.name(), x + 5, y + 4, RedTheme.ACCENT_BRIGHT);
        int ly = y + 4 + p.lineHeight() + 4;
        for (String line : lines) { p.text(line, x + 5, ly, RedTheme.TEXT_DIM); ly += p.lineHeight() + 2; }
    }

    static List<String> wrap(Painter p, String text, int maxW) {
        List<String> out = new ArrayList<>();
        StringBuilder line = new StringBuilder();
        for (String w : text.split("\\s+")) {
            if (w.isEmpty()) continue;
            String t = line.length() == 0 ? w : line + " " + w;
            if (line.length() > 0 && p.textWidth(t) > maxW) { out.add(line.toString()); line = new StringBuilder(w); }
            else line = new StringBuilder(t);
        }
        if (line.length() > 0) out.add(line.toString());
        return out;
    }

    // ---- input ---------------------------------------------------------------------------------

    public boolean mouseClicked(double mx, double my, int button) {
        searchFocused = searchBox.contains(mx, my);
        if (searchFocused) return true;
        if (button != 0 && button != 1) return false;

        if (doneBtn.contains(mx, my)) { book.undoAll(); onClose.run(); return true; }
        if (applyBtn.contains(mx, my)) { if (book.hasDirty()) { book.applyAll(); onApplied.run(); } return true; }

        for (int i = 0; i < book.pages().size(); i++) {
            if (tabRect(i).contains(mx, my)) { selected = i; scroll = 0; search = ""; return true; }
        }

        Row r = rowAt(mx, my);
        if (r == null) return list.contains(mx, my) || sidebar.contains(mx, my);
        UiOption o = r.option();
        if (!o.enabled()) return true;
        if (resetRect(r).contains(mx, my)) { if (!o.isDefault()) o.reset(); return true; }
        switch (o.kind()) {
            case SLIDER -> {
                Rect rr = rowRect(r);
                int sx = rr.right() - RESET_W - SLIDER_W;
                if (button == 0 && mx >= sx) { dragging = (IntOption) o; dragLeft = sx; dragWidth = SLIDER_W - 4; dragTo(mx); }
            }
            case TOGGLE -> { if (button == 0) ((BoolOption) o).toggle(); }
            case CYCLE -> cycle(o, button == 0 ? 1 : -1);
        }
        return true;
    }

    @SuppressWarnings({"rawtypes"})
    private void cycle(UiOption o, int dir) { ((EnumOption) o).cycle(dir); }

    public boolean mouseDragged(double mx) { if (dragging == null) return false; dragTo(mx); return true; }
    public boolean mouseReleased() { boolean was = dragging != null; dragging = null; return was; }
    private void dragTo(double mx) { dragging.setFraction((mx - dragLeft) / dragWidth); }

    public boolean mouseScrolled(double mx, double my, double amount) {
        if (!list.contains(mx, my)) return false;
        scroll = Math.max(0, Math.min(maxScroll(), scroll - (int) Math.round(amount * ROW_H)));
        return true;
    }

    public boolean charTyped(int codepoint) {
        if (!searchFocused || codepoint < 32 || codepoint == 127 || search.length() >= MAX_SEARCH) return false;
        search += new String(Character.toChars(codepoint));
        scroll = 0;
        return true;
    }

    public boolean backspace() {
        if (!searchFocused || search.isEmpty()) return false;
        search = search.substring(0, search.length() - 1);
        scroll = 0;
        return true;
    }

    /** Returns true if Escape was consumed (clearing/leaving search); false means the screen should close. */
    public boolean escape() {
        if (searchFocused || !search.isEmpty()) { searchFocused = false; search = ""; scroll = 0; return true; }
        return false;
    }

    // ---- test hooks ----------------------------------------------------------------------------
    String searchText() { return search; }
    int selectedPage() { return selected; }
    int scrollOffset() { return scroll; }
    Rect applyButton() { return applyBtn; }
    Rect doneButton() { return doneBtn; }
    Rect searchRect() { return searchBox; }
    Rect tab(int i) { return tabRect(i); }
    /** Row rectangle of the n-th option on the current view (0-based). */
    Rect optionRow(int n) { int i = 0; for (Row r : rows()) if (r.option() != null) { if (i++ == n) return rowRect(r); } return null; }
    Rect optionReset(int n) { Rect rr = optionRow(n); return new Rect(rr.right() - RESET_W, rr.y(), RESET_W, rr.h()); }
    int sliderX(int n) { Rect rr = optionRow(n); return rr.right() - RESET_W - SLIDER_W; }
    int sliderW() { return SLIDER_W - 4; }
}
