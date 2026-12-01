package dev.bettersodium.ui;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public final class OptionBook {
    public record Match(OptionPage page, UiOption option) {}

    private final List<OptionPage> pages;

    public OptionBook(List<OptionPage> pages) { this.pages = List.copyOf(pages); }

    public List<OptionPage> pages() { return pages; }

    private Iterable<UiOption> all() {
        List<UiOption> l = new ArrayList<>();
        for (OptionPage p : pages) for (OptionPage.OptionGroup g : p.groups()) l.addAll(g.options());
        return l;
    }

    public boolean hasDirty() { for (UiOption o : all()) if (o.isDirty()) return true; return false; }
    public void applyAll() { for (UiOption o : all()) o.apply(); }
    public void undoAll() { for (UiOption o : all()) o.undo(); }

    /** Case-insensitive match on option name, tooltip or page name. */
    public List<Match> search(String query) {
        String q = query == null ? "" : query.trim().toLowerCase(Locale.ROOT);
        List<Match> out = new ArrayList<>();
        if (q.isEmpty()) return out;
        for (OptionPage p : pages) {
            boolean pageHit = p.name().toLowerCase(Locale.ROOT).contains(q);
            for (OptionPage.OptionGroup g : p.groups()) {
                for (UiOption o : g.options()) {
                    if (pageHit || o.name().toLowerCase(Locale.ROOT).contains(q)
                            || o.tooltip().toLowerCase(Locale.ROOT).contains(q)) {
                        out.add(new Match(p, o));
                    }
                }
            }
        }
        return out;
    }
}
