package com.marketpulse.sentinel.config;

import jakarta.validation.Valid;
import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotBlank;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

import java.time.Duration;
import java.util.Set;

@Validated
@ConfigurationProperties(prefix = "marketpulse")
public record MarketPulseProperties(

        @NotEmpty
        Set<@NotBlank String> symbols,

        @NotNull @Valid
        Processing processing,

        @NotNull @Valid
        Persistence persistence,

        @NotNull @Valid
        Anomaly anomaly,

        @NotNull @Valid
        Incident incident,

        @NotNull @Valid
        Monitoring monitoring

) {

    public MarketPulseProperties {
        if (symbols != null) {
            symbols = Set.copyOf(symbols);
        }
    }

    public record Processing(

            @Min(1)
            int partitionCount,

            @Min(1)
            int queueCapacity

    ) {}

    public record Persistence(

            @Min(1)
            int queueCapacity,

            @Min(1)
            int batchSize,

            @NotNull
            Duration flushInterval

    ) {

        @AssertTrue(message = "Flush interval must be at least 1 ms")
        public boolean isFlushIntervalValid() {

            return flushInterval != null
                    && flushInterval.compareTo(
                            Duration.ofMillis(1)
                    ) >= 0;
        }
    }

    public record Anomaly(

            @NotNull
            Duration staleThreshold,

            @Min(1)
            int warningThreshold,

            @Min(1)
            int recoveryThreshold

    ) {

        @AssertTrue(message = "Stale threshold must be positive")
        public boolean isStaleThresholdValid() {

            return staleThreshold != null
                    && !staleThreshold.isNegative()
                    && !staleThreshold.isZero();
        }
    }

    public record Incident(

            @NotNull
            Duration preCapture,

            @NotNull
            Duration postCapture,

            @Min(1)
            int bufferCapacity,

            @Min(1)
            int eventCapacity,

            @Min(1)
            int persistenceQueueCapacity

    ) {

        @AssertTrue(message = "Capture durations must be positive")
        public boolean isCaptureDurationValid() {

            return preCapture != null
                    && postCapture != null
                    && !preCapture.isNegative()
                    && !preCapture.isZero()
                    && !postCapture.isNegative()
                    && !postCapture.isZero();
        }

        @AssertTrue(message = "Event capacity must be >= buffer capacity")
        public boolean isCapacityValid() {

            return eventCapacity >= bufferCapacity;
        }
    }

    public record Monitoring(

            @NotNull
            Duration reportInterval,

            @NotNull
            Duration incidentCheckInterval

    ) {

        @AssertTrue(message = "Monitoring intervals must be at least 1 ms")
        public boolean isIntervalsValid() {

            return reportInterval != null
                    && incidentCheckInterval != null
                    && reportInterval.compareTo(
                            Duration.ofMillis(1)
                    ) >= 0
                    && incidentCheckInterval.compareTo(
                            Duration.ofMillis(1)
                    ) >= 0;
        }
    }
}