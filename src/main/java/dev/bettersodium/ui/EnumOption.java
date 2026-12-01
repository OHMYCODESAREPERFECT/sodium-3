package dev.bettersodium.ui;

import java.util.Locale;
import java.util.function.Consumer;
import java.util.function.Supplier;

public final class EnumOption<E extends Enum<E>> implements UiOption {
    private final String name, tooltip;
    private final E[] values;
    private final Consumer<E> setter;
    private E baseline, pending, defaultValue;

    public EnumOption(String name, String tooltip, Class<E> type, Supplier<E> getter, Consumer<E> setter) {
        this.name = name; this.tooltip = tooltip; this.setter = setter;
        this.values = type.getEnumConstants();
        this.baseline = this.pending = getter.get();
        this.defaultValue = this.baseline;
    }

    public EnumOption<E> defaultTo(E v) { this.defaultValue = v; return this; }
    public E pending() { return pending; }
    public void cycle(int dir) {
        int i = (pending.ordinal() + (dir >= 0 ? 1 : -1) + values.length) % values.length;
        pending = values[i];
    }

    @Override public Kind kind() { return Kind.CYCLE; }
    @Override public String name() { return name; }
    @Override public String tooltip() { return tooltip; }
    @Override public String valueText() {
        String s = pending.name().toLowerCase(Locale.ROOT);
        return Character.toUpperCase(s.charAt(0)) + s.substring(1);
    }
    @Override public boolean isDefault() { return pending == defaultValue; }
    @Override public void reset() { pending = defaultValue; }
    @Override public boolean isDirty() { return pending != baseline; }
    @Override public void apply() { if (isDirty()) setter.accept(pending); baseline = pending; }
    @Override public void undo() { pending = baseline; }
}
