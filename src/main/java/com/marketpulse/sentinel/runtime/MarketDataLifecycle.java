package com.marketpulse.sentinel.runtime;

import org.springframework.boot.autoconfigure.condition
        .ConditionalOnProperty;
import org.springframework.context.SmartLifecycle;
import org.springframework.stereotype.Component;

@Component
@ConditionalOnProperty(
        name = "marketpulse.runtime.enabled",
        havingValue = "true"
)
public class MarketDataLifecycle implements SmartLifecycle {

    private final MarketDataRuntime runtime;

    public MarketDataLifecycle(
            MarketDataRuntime runtime) {

        this.runtime = runtime;
    }

    @Override
    public synchronized void start() {

        if (runtime.isRunning()) {
            return;
        }

        System.out.println(
                "[MarketDataLifecycle] Starting financial engine"
        );

        runtime.start();

        System.out.println(
                "[MarketDataLifecycle] Financial engine started"
        );
    }

    @Override
    public synchronized void stop() {

        System.out.println(
                "[MarketDataLifecycle] Stopping financial engine"
        );

        runtime.stop();

        System.out.println(
                "[MarketDataLifecycle] Financial engine stopped"
        );
    }

    @Override
    public boolean isRunning() {

        return runtime.isRunning();
    }

    @Override
    public boolean isAutoStartup() {

        return true;
    }

    @Override
    public int getPhase() {

        return 100;
    }

    @Override
    public void stop(Runnable callback) {

        try {

            stop();

        } finally {

            callback.run();
        }
    }
}