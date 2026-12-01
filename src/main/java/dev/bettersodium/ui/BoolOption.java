package dev.bettersodium.ui;

import java.util.function.Consumer;
import java.util.function.Supplier;

public final class BoolOption implements UiOption {
    private final String name, tooltip;
    private final Consumer<Boolean> setter;
    private boolean baseline, pending, defaultValue;

    public BoolOption(String name, String tooltip, Supplier<Boolean> getter, Consumer<Boolean> setter) {
        this.name = name; this.tooltip = tooltip; this.setter = setter;
        this.baseline = this.pending = getter.get();
        this.defaultValue = this.baseline;
    }

    public BoolOption defaultTo(boolean v) { this.defaultValue = v; return this; }
    public boolean pending() { return pending; }
    public void toggle() { pending = !pending; }

    @Override public Kind kind() { return Kind.TOGGLE; }
    @Override public String name() { return name; }
    @Override public String tooltip() { return tooltip; }
    @Override public String valueText() { return pending ? "ON" : "OFF"; }
    @Override public boolean checked() { return pending; }
    @Override public boolean isDefault() { return pending == defaultValue; }
    @Override public void reset() { pending = defaultValue; }
    @Override public boolean isDirty() { return pending != baseline; }
    @Override public void apply() { if (isDirty()) setter.accept(pending); baseline = pending; }
    @Override public void undo() { pending = baseline; }
}
