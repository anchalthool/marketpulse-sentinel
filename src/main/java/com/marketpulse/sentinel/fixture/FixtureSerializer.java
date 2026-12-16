package com.marketpulse.sentinel.fixture;

import tools.jackson.databind.ObjectMapper;
import tools.jackson.databind.json.JsonMapper;
import tools.jackson.databind.DeserializationFeature;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.charset.StandardCharsets;
import java.util.Objects;

public final class FixtureSerializer {

    private static final int SUPPORTED_VERSION = 1;

    private final ObjectMapper objectMapper;

    public FixtureSerializer() {

        this.objectMapper = JsonMapper.builder()

                .enable(
                    DeserializationFeature.USE_BIG_DECIMAL_FOR_FLOATS
                )

                .build();
    }

    public String serialize(RegressionFixture fixture) {

        Objects.requireNonNull(fixture);

        validateVersion(fixture);

        return objectMapper
                .writerWithDefaultPrettyPrinter()
                .writeValueAsString(fixture);
    }

    public RegressionFixture deserialize(String json) {

        Objects.requireNonNull(json);

        RegressionFixture fixture =
                objectMapper.readValue(
                        json,
                        RegressionFixture.class
                );

        Objects.requireNonNull(
                fixture,
                "Fixture cannot be null"
        );

        validateVersion(fixture);

        return fixture;
    }

    public void write(
            RegressionFixture fixture,
            Path destination) throws IOException {

        Objects.requireNonNull(destination);

        String json = serialize(fixture);

        Path parent = destination
                .toAbsolutePath()
                .getParent();

        if (parent != null) {

            Files.createDirectories(parent);
        }

        Files.writeString(
                destination,
                json,
                StandardCharsets.UTF_8
        );
    }

    public RegressionFixture read(Path source)
            throws IOException {

        Objects.requireNonNull(source);

        String json = Files.readString(
                source,
                StandardCharsets.UTF_8
        );

        return deserialize(json);
    }

    private void validateVersion(
            RegressionFixture fixture) {

        if (fixture.schemaVersion() != SUPPORTED_VERSION) {

            throw new IllegalArgumentException(
                    "Unsupported fixture schema version: "
                            + fixture.schemaVersion()
            );
        }
    }
}