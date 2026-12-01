package dev.bettersodium.ui;

/**
 * An option that is part of the layout but NOT implemented in Better Sodium yet. It is drawn struck
 * through (like Sodium's unavailable options), cannot be changed, and says so in its tooltip.
 */
public final class DisabledOption implements UiOption {
    private final String name, value;
    private final Boolean checkbox;

    /** value is shown as text; checkbox (nullable) makes it render as a checkbox instead. */
    public DisabledOption(String name, String value, Boolean checkbox) {
        this.name = name; this.value = value; this.checkbox = checkbox;
    }

    public static DisabledOption text(String name, String value) { return new DisabledOption(name, value, null); }
    public static DisabledOption box(String name, boolean checked) { return new DisabledOption(name, "", checked); }

    @Override public Kind kind() { return checkbox != null ? Kind.TOGGLE : Kind.CYCLE; }
    @Override public String name() { return name; }
    @Override public String tooltip() { return "Not implemented in Better Sodium yet. This option is shown for layout only and has no effect."; }
    @Override public String valueText() { return value; }
    @Override public boolean checked() { return checkbox != null && checkbox; }
    @Override public boolean enabled() { return false; }
    @Override public boolean isDirty() { return false; }
    @Override public void apply() {}
    @Override public void undo() {}
}
