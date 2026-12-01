package dev.bettersodium.ui;

import java.util.List;

public record OptionPage(String name, List<OptionGroup> groups) {
    public record OptionGroup(String name, List<UiOption> options) {}
}
