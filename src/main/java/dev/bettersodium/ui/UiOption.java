package dev.bettersodium.ui;

public interface UiOption {
    enum Kind { SLIDER, TOGGLE, CYCLE }
    Kind kind();
    String name();
    String tooltip();
    String valueText();
    /** Checkbox state for TOGGLE options. */
    default boolean checked() { return false; }
    /** False for options that exist in the layout but are not implemented yet. */
    default boolean enabled() { return true; }
    default boolean isDefault() { return true; }
    default void reset() {}
    /** True when the pending value differs from the last applied value. */
    boolean isDirty();
    void apply();
    void undo();
}
