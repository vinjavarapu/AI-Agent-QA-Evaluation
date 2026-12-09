package com.qa.saucedemo.driver;

import java.util.Arrays;
import java.util.Locale;
import java.util.stream.Collectors;

/**
 * Browsers supported by the framework.
 */
public enum BrowserType {

    /** Google Chrome or Chromium. */
    CHROME("chrome", "chromium"),
    /** Mozilla Firefox. */
    FIREFOX("firefox"),
    /** Microsoft Edge. */
    EDGE("edge", "msedge");

    private final String[] aliases;

    BrowserType(String... aliases) {
        this.aliases = aliases;
    }

    /**
     * Resolves a browser from its configured name.
     *
     * @param value configured browser name, case insensitive
     * @return the matching browser type
     * @throws IllegalArgumentException if the name is not supported
     */
    public static BrowserType from(String value) {
        String normalized = value == null ? "" : value.trim().toLowerCase(Locale.ROOT);
        for (BrowserType type : values()) {
            if (Arrays.asList(type.aliases).contains(normalized)) {
                return type;
            }
        }
        String supported = Arrays.stream(values())
                .map(type -> type.aliases[0])
                .collect(Collectors.joining(", "));
        throw new IllegalArgumentException("Unsupported browser '" + value + "'. Supported values: " + supported + ".");
    }
}
