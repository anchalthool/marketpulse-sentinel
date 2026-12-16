package com.marketpulse.sentinel.runtime;

import org.junit.jupiter.api.Test;

import org.springframework.boot.test.context.runner
        .ApplicationContextRunner;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Import;

import java.util.concurrent.atomic.AtomicBoolean;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class MarketDataLifecycleContextTest {

    @Configuration(proxyBeanMethods = false)
    @Import(MarketDataLifecycle.class)
    static class TestConfiguration {

        @Bean
        MarketDataRuntime marketDataRuntime() {

            MarketDataRuntime runtime =
                    mock(MarketDataRuntime.class);

            AtomicBoolean running =
                    new AtomicBoolean(false);

            when(runtime.isRunning())
                    .thenAnswer(invocation -> running.get());

            doAnswer(invocation -> {

                running.set(true);

                return null;

            }).when(runtime).start();

            doAnswer(invocation -> {

                running.set(false);

                return null;

            }).when(runtime).stop();

            return runtime;
        }
    }

    private final ApplicationContextRunner contextRunner =
            new ApplicationContextRunner()
                    .withUserConfiguration(
                            TestConfiguration.class
                    );

    @Test
    void shouldDisableLifecycleByDefault() {

        contextRunner.run(context -> {

            assertTrue(
                    context.getBeansOfType(
                            MarketDataLifecycle.class
                    ).isEmpty()
            );

            MarketDataRuntime runtime =
                    context.getBean(MarketDataRuntime.class);

            verify(runtime, never()).start();
        });
    }

    @Test
    void shouldDisableLifecycleWhenPropertyIsFalse() {

        contextRunner
                .withPropertyValues(
                        "marketpulse.runtime.enabled=false"
                )
                .run(context -> {

                    assertTrue(
                            context.getBeansOfType(
                                    MarketDataLifecycle.class
                            ).isEmpty()
                    );

                    MarketDataRuntime runtime =
                            context.getBean(
                                    MarketDataRuntime.class
                            );

                    verify(runtime, never()).start();
                });
    }

    @Test
    void shouldEnableLifecycleWhenPropertyIsTrue() {

        contextRunner
                .withPropertyValues(
                        "marketpulse.runtime.enabled=true"
                )
                .run(context -> {

                    MarketDataLifecycle lifecycle =
                            context.getBean(
                                    MarketDataLifecycle.class
                            );

                    MarketDataRuntime runtime =
                            context.getBean(
                                    MarketDataRuntime.class
                            );

                    assertTrue(lifecycle.isRunning());

                    verify(runtime, times(1)).start();
                });
    }

    @Test
    void shouldStopRuntimeWhenContextCloses() {

        MarketDataRuntime[] reference =
                new MarketDataRuntime[1];

        contextRunner
                .withPropertyValues(
                        "marketpulse.runtime.enabled=true"
                )
                .run(context -> {

                    reference[0] =
                            context.getBean(
                                    MarketDataRuntime.class
                            );

                    assertTrue(reference[0].isRunning());
                });

        assertNotNull(reference[0]);

        verify(reference[0], times(1)).stop();

        assertFalse(reference[0].isRunning());
    }
}