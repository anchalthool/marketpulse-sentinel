package com.marketpulse.sentinel.anomaly;

import java.time.DayOfWeek;
import java.time.Instant;
import java.time.LocalTime;
import java.time.ZoneId;
import java.time.ZonedDateTime;

public class MarketSession {

    private static final ZoneId MARKET_ZONE =
        ZoneId.of("America/New_York");

    private static final LocalTime MARKET_OPEN =
        LocalTime.of(9, 30);

    private static final LocalTime MARKET_CLOSE =
        LocalTime.of(16, 0);

    public boolean isRegularSession(Instant instant) {

        ZonedDateTime marketTime =
            instant.atZone(MARKET_ZONE);

        DayOfWeek day = marketTime.getDayOfWeek();

        if (day == DayOfWeek.SATURDAY
                || day == DayOfWeek.SUNDAY) {

            return false;
        }

        LocalTime time = marketTime.toLocalTime();

        return !time.isBefore(MARKET_OPEN)
            && time.isBefore(MARKET_CLOSE);
    }
}