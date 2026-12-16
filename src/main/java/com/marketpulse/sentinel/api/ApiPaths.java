package com.marketpulse.sentinel.api;

public final class ApiPaths {

    private ApiPaths() {}

    public static final String V1 = "/api/v1";

    public static final String SYMBOLS =
            V1 + "/symbols";

    public static final String TRADES =
            V1 + "/trades";

    public static final String ANALYTICS =
            V1 + "/analytics";

    public static final String HEALTH =
            V1 + "/health";

    public static final String METRICS =
            V1 + "/metrics";

    public static final String ANOMALIES =
            V1 + "/anomalies";

    public static final String INCIDENTS =
            V1 + "/incidents";
}