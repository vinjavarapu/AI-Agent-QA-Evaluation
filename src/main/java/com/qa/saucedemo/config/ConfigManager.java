package com.qa.saucedemo.config;

import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.net.URI;
import java.util.Locale;
import java.util.Properties;

/**
 * Single source of truth for framework configuration.
 *
 * <p>Values are resolved with the following precedence, which allows CI pipelines and local
 * runs to override the packaged defaults without editing any file:</p>
 * <ol>
 *   <li>JVM system property (for example {@code -Dbrowser=firefox})</li>
 *   <li>Environment variable (for example {@code BROWSER=firefox})</li>
 *   <li>{@code config.properties} on the classpath</li>
 * </ol>
 *
 * <p>The instance is immutable after construction and therefore thread safe.</p>
 */
public final class ConfigManager {

    private static final String CONFIG_RESOURCE = "config.properties";
    private static final ConfigManager INSTANCE = new ConfigManager();

    private final Properties properties;

    private ConfigManager() {
        this.properties = load(CONFIG_RESOURCE);
    }

    /**
     * Returns the shared configuration instance.
     *
     * @return the singleton {@code ConfigManager}
     */
    public static ConfigManager getInstance() {
        return INSTANCE;
    }

    /**
     * Returns a mandatory configuration value.
     *
     * @param key property key
     * @return the resolved, trimmed value
     * @throws IllegalStateException if the key cannot be resolved to a non-blank value
     */
    public String get(String key) {
        String value = resolve(key);
        if (value == null || value.isBlank()) {
            throw new IllegalStateException("Missing required configuration value '" + key
                    + "'. Provide it via system property -D" + key
                    + "=..., environment variable " + toEnvironmentName(key)
                    + ", or in " + CONFIG_RESOURCE + ".");
        }
        return value.trim();
    }

    /**
     * Returns an optional configuration value.
     *
     * @param key          property key
     * @param defaultValue value returned when the key is absent or blank
     * @return the resolved, trimmed value or {@code defaultValue}
     */
    public String get(String key, String defaultValue) {
        String value = resolve(key);
        return (value == null || value.isBlank()) ? defaultValue : value.trim();
    }

    /**
     * Returns a mandatory integer configuration value.
     *
     * @param key property key
     * @return the parsed integer value
     * @throws IllegalStateException if the value is missing or not a valid integer
     */
    public int getInt(String key) {
        String value = get(key);
        try {
            return Integer.parseInt(value);
        } catch (NumberFormatException e) {
            throw new IllegalStateException("Configuration value '" + key + "' must be an integer but was '" + value + "'.", e);
        }
    }

    /**
     * Returns an optional boolean configuration value.
     *
     * @param key          property key
     * @param defaultValue value returned when the key is absent or blank
     * @return the parsed boolean value
     */
    public boolean getBoolean(String key, boolean defaultValue) {
        String value = resolve(key);
        if (value == null || value.isBlank()) {
            return defaultValue;
        }
        return switch (value.trim().toLowerCase(Locale.ROOT)) {
            case "true", "yes", "on", "1" -> true;
            case "false", "no", "off", "0" -> false;
            default -> throw new IllegalStateException("Configuration value '" + key
                    + "' must be a boolean (true/false) but was '" + value + "'.");
        };
    }

    /**
     * Returns the application under test base URL.
     *
     * @return the base URL without a trailing slash
     * @throws IllegalStateException if the value is not an absolute http(s) URL
     */
    public String baseUrl() {
        String value = stripTrailingSlashes(get("base.url"));
        URI uri;
        try {
            uri = URI.create(value);
        } catch (IllegalArgumentException e) {
            throw new IllegalStateException("Configuration value 'base.url' must be an absolute http(s) URL but was '"
                    + value + "'.", e);
        }
        String scheme = uri.getScheme();
        boolean supportedScheme = scheme != null
                && (scheme.equalsIgnoreCase("http") || scheme.equalsIgnoreCase("https"));
        if (!supportedScheme || uri.getHost() == null) {
            throw new IllegalStateException("Configuration value 'base.url' must be an absolute http(s) URL but was '"
                    + value + "'.");
        }
        return value;
    }

    /**
     * Builds an absolute URL for a path relative to {@link #baseUrl()}.
     *
     * @param path absolute or relative path, for example {@code /inventory.html}
     * @return the fully qualified URL
     */
    public String url(String path) {
        String suffix = path.startsWith("/") ? path : "/" + path;
        return baseUrl() + suffix;
    }

    /**
     * Returns the browser to launch.
     *
     * @return {@code chrome}, {@code firefox} or {@code edge}
     */
    public String browser() {
        return get("browser", "chrome");
    }

    /**
     * Indicates whether the browser must run without a visible window.
     *
     * @return {@code true} for headless execution
     */
    public boolean headless() {
        return getBoolean("headless", true);
    }

    /**
     * Returns the explicit wait timeout.
     *
     * @return timeout in seconds, always greater than zero
     * @throws IllegalStateException if the value is missing, not an integer, or not positive
     */
    public int explicitWaitTimeoutSeconds() {
        return positiveInt("explicit.wait.timeout.seconds");
    }

    /**
     * Returns the page load timeout.
     *
     * @return timeout in seconds, always greater than zero
     * @throws IllegalStateException if the value is missing, not an integer, or not positive
     */
    public int pageLoadTimeoutSeconds() {
        return positiveInt("page.load.timeout.seconds");
    }

    private int positiveInt(String key) {
        int value = getInt(key);
        if (value <= 0) {
            throw new IllegalStateException("Configuration value '" + key
                    + "' must be greater than zero but was " + value + ".");
        }
        return value;
    }

    /**
     * Returns the valid SauceDemo account used by positive scenarios.
     *
     * @return the standard user name
     */
    public String standardUser() {
        return get("user.standard", "standard_user");
    }

    /**
     * Returns the locked SauceDemo account used by the lockout scenario.
     *
     * @return the locked-out user name
     */
    public String lockedOutUser() {
        return get("user.locked.out", "locked_out_user");
    }

    /**
     * Returns the password shared by all SauceDemo demo accounts.
     *
     * <p>{@code config.properties} carries the demo password SauceDemo publishes on its own login
     * page, so a clean clone runs without setup. Override it with {@code -Dtest.password=...} or
     * the {@code TEST_PASSWORD} environment variable for any other environment.</p>
     *
     * @return the configured test password
     * @throws IllegalStateException if no password is configured
     */
    public String password() {
        String value = resolve("test.password");
        if (value == null || value.isBlank()) {
            throw new IllegalStateException("Test password is not configured. "
                    + "Set the TEST_PASSWORD environment variable or pass -Dtest.password=<value>.");
        }
        return value.trim();
    }

    private String resolve(String key) {
        String systemValue = System.getProperty(key);
        if (systemValue != null && !systemValue.isBlank()) {
            return systemValue;
        }
        String environmentValue = System.getenv(toEnvironmentName(key));
        if (environmentValue != null && !environmentValue.isBlank()) {
            return environmentValue;
        }
        return properties.getProperty(key);
    }

    private static Properties load(String resource) {
        Properties loaded = new Properties();
        try (InputStream stream = ConfigManager.class.getClassLoader().getResourceAsStream(resource)) {
            if (stream == null) {
                throw new IllegalStateException("Configuration resource not found on the classpath: " + resource);
            }
            loaded.load(stream);
        } catch (IOException e) {
            throw new UncheckedIOException("Unable to read configuration resource: " + resource, e);
        }
        return loaded;
    }

    private static String toEnvironmentName(String key) {
        return key.toUpperCase(Locale.ROOT).replace('.', '_').replace('-', '_');
    }

    private static String stripTrailingSlashes(String value) {
        return value.replaceAll("/+$", "");
    }
}
