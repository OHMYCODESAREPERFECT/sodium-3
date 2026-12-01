package dev.bettersodium.ui;

import java.util.function.Consumer;
import java.util.function.IntFunction;
import java.util.function.Supplier;

public final class IntOption implements UiOption {
    private final String name, tooltip;
    private final int min, max, step;
    private final Consumer<Integer> setter;
    private final IntFunction<String> fmt;
    private int baseline, pending, defaultValue;

    public IntOption(String name, String tooltip, int min, int max, int step,
                     Supplier<Integer> getter, Consumer<Integer> setter, IntFunction<String> fmt) {
        if (max <= min) throw new IllegalArgumentException("max must exceed min");
        this.name = name; this.tooltip = tooltip; this.min = min; this.max = max;
        this.step = Math.max(1, step); this.setter = setter; this.fmt = fmt;
        this.baseline = this.pending = Math.max(min, Math.min(max, getter.get()));
        this.defaultValue = this.baseline;
    }

    public IntOption defaultTo(int v) { this.defaultValue = v; return this; }
    public int pending() { return pending; }
    public int min() { return min; }
    public int max() { return max; }

    public void setPending(int v) {
        v = Math.max(min, Math.min(max, v));
        if (step > 1) {
            v = min + Math.round((float) (v - min) / step) * step;
            v = Math.max(min, Math.min(max, v));
        }
        pending = v;
    }

    public double fraction() { return (pending - min) / (double) (max - min); }
    public void setFraction(double f) {
        f = Math.max(0, Math.min(1, f));
        setPending(min + (int) Math.round(f * (max - min)));
    }

    @Override public Kind kind() { return Kind.SLIDER; }
    @Override public String name() { return name; }
    @Override public String tooltip() { return tooltip; }
    @Override public String valueText() { return fmt.apply(pending); }
    @Override public boolean isDefault() { return pending == defaultValue; }
    @Override public void reset() { setPending(defaultValue); }
    @Override public boolean isDirty() { return pending != baseline; }
    @Override public void apply() { if (isDirty()) setter.accept(pending); baseline = pending; }
    @Override public void undo() { pending = baseline; }
}
