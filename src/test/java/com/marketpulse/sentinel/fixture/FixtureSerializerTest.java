package com.marketpulse.sentinel.fixture;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.math.BigDecimal;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static com.marketpulse.sentinel.fixture.FixtureTestData.*;

class FixtureSerializerTest {

    private final FixtureSerializer serializer =
            new FixtureSerializer();

    @TempDir
    Path tempDir;

    @Test
    void serializesFixtureToJson() {

        String json =
                serializer.serialize(fixture());

        assertNotNull(json);

        assertTrue(json.contains("schemaVersion"));

        assertTrue(json.contains("expectedAnomalies"));

        assertTrue(json.contains("AAPL"));

        assertTrue(json.contains("HIGH_LATENCY"));
    }

    @Test
    void preservesCompleteFixtureDuringRoundTrip() {

        RegressionFixture original = fixture();

        String json =
                serializer.serialize(original);

        RegressionFixture restored =
                serializer.deserialize(json);

        assertEquals(original, restored);
    }

    @Test
    void preservesFinancialPrecision() {

        RegressionFixture restored =
                serializer.deserialize(
                        serializer.serialize(fixture())
                );

        BigDecimal price = restored.incident()
                .events()
                .getFirst()
                .event()
                .price();

        BigDecimal quantity = restored.incident()
                .events()
                .getFirst()
                .event()
                .quantity();

        assertEquals(
                new BigDecimal("250.123456789"),
                price
        );

        assertEquals(
                new BigDecimal("100.25"),
                quantity
        );
    }

    @Test
    void preservesTimestamps() {

        RegressionFixture original = fixture();

        RegressionFixture restored =
                serializer.deserialize(
                        serializer.serialize(original)
                );

        assertEquals(
                original.exportedAt(),
                restored.exportedAt()
        );

        assertEquals(
                original.incident().captureStart(),
                restored.incident().captureStart()
        );

        assertEquals(
                original.incident().events(),
                restored.incident().events()
        );
    }

    @Test
    void rejectsUnsupportedVersionDuringSerialization() {

        RegressionFixture original = fixture();

        RegressionFixture unsupported =
                new RegressionFixture(
                        2,
                        UUID.randomUUID(),
                        original.name(),
                        BASE,
                        original.incident(),
                        original.expectedAnomalies()
                );

        assertThrows(
                IllegalArgumentException.class,
                () -> serializer.serialize(unsupported)
        );
    }

    @Test
    void rejectsUnsupportedVersionDuringDeserialization() {

        String json =
                serializer.serialize(fixture());

        String unsupported = json.replaceFirst(
                "\"schemaVersion\"\\s*:\\s*1",
                "\"schemaVersion\": 2"
        );

        assertNotEquals(json, unsupported);

        assertThrows(
                IllegalArgumentException.class,
                () -> serializer.deserialize(unsupported)
        );
    }

    @Test
    void rejectsMalformedJson() {

        assertThrows(
                RuntimeException.class,
                () -> serializer.deserialize(
                        "{invalid-json"
                )
        );
    }

    @Test
    void writesAndReadsFixtureFile()
            throws IOException {

        RegressionFixture original = fixture();

        Path destination =
                tempDir.resolve("incident.json");

        serializer.write(original, destination);

        assertTrue(Files.exists(destination));

        RegressionFixture restored =
                serializer.read(destination);

        assertEquals(original, restored);
    }

    @Test
    void createsMissingParentDirectories()
            throws IOException {

        Path destination = tempDir.resolve(
                "nested/fixtures/incident.json"
        );

        serializer.write(
                fixture(),
                destination
        );

        assertTrue(Files.exists(destination));

        assertTrue(
                Files.isDirectory(
                        destination.getParent()
                )
        );
    }

    @Test
    void rejectsMissingFile() {

        Path missing =
                tempDir.resolve("missing.json");

        assertThrows(
                IOException.class,
                () -> serializer.read(missing)
        );
    }
}