package com.qa.saucedemo.utils;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

/**
 * Reads data-driven test data from comma-separated files on the classpath.
 *
 * <p>The loader performs I/O only. Interpretation of the values, including resolution of
 * credential references such as {@code VALID} or {@code EMPTY}, belongs to the test layer. This
 * separation is deliberate: real passwords never appear in a data file, in TestNG parameters or
 * in execution logs.</p>
 *
 * <p>Quoting is not supported, so data files must not contain commas inside a field.</p>
 */
public final class TestDataLoader {

    private TestDataLoader() {
    }

    /**
     * Reads a CSV resource, skipping the header row and blank or comment lines.
     *
     * <p>Every data row must have the same number of columns as the header. Without that check a
     * missing separator produces a short row, which surfaces later as an opaque data-provider
     * arity error instead of a pointed message.</p>
     *
     * @param resourcePath classpath location, for example {@code testdata/login-negative.csv}
     * @return one array per data row, in file order
     * @throws IllegalStateException if the resource is missing, has no header, has no data rows,
     *                               or contains a row whose column count differs from the header
     * @throws UncheckedIOException  if the resource cannot be read
     */
    public static Object[][] readCsv(String resourcePath) {
        List<String[]> rows = new ArrayList<>();
        try (InputStream stream = TestDataLoader.class.getClassLoader().getResourceAsStream(resourcePath)) {
            if (stream == null) {
                throw new IllegalStateException("Test data resource not found on the classpath: " + resourcePath);
            }
            try (BufferedReader reader = new BufferedReader(new InputStreamReader(stream, StandardCharsets.UTF_8))) {
                String[] header = null;
                String line;
                int lineNumber = 0;
                while ((line = reader.readLine()) != null) {
                    lineNumber++;
                    String trimmed = line.trim();
                    if (trimmed.isEmpty() || trimmed.startsWith("#")) {
                        continue;
                    }
                    if (header == null) {
                        header = trimmed.split(",", -1);
                        continue;
                    }
                    String[] fields = trimmed.split(",", -1);
                    if (fields.length != header.length) {
                        throw new IllegalStateException("Malformed row at " + resourcePath + ":" + lineNumber
                                + ": expected " + header.length + " columns (" + String.join(",", header)
                                + ") but found " + fields.length + " in '" + trimmed + "'.");
                    }
                    rows.add(fields);
                }
                if (header == null) {
                    throw new IllegalStateException("Test data resource has no header row: " + resourcePath);
                }
            }
        } catch (IOException e) {
            throw new UncheckedIOException("Unable to read test data resource: " + resourcePath, e);
        }
        if (rows.isEmpty()) {
            throw new IllegalStateException("Test data resource has no data rows: " + resourcePath);
        }
        return rows.toArray(new Object[0][]);
    }
}
