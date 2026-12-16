package com.marketpulse.sentinel.runtime;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class MarketDataLifecycleTest {

    private MarketDataRuntime runtime;

    private MarketDataLifecycle lifecycle;

    @BeforeEach
    void setUp() {

        runtime = mock(MarketDataRuntime.class);

        lifecycle = new MarketDataLifecycle(runtime);
    }

    @Test
    void shouldStartRuntime() {

        when(runtime.isRunning()).thenReturn(false);

        lifecycle.start();

        verify(runtime, times(1)).start();
    }

    @Test
    void shouldNotStartAlreadyRunningRuntime() {

        when(runtime.isRunning()).thenReturn(true);

        lifecycle.start();

        verify(runtime, never()).start();
    }

    @Test
    void shouldStopRuntime() {

        lifecycle.stop();

        verify(runtime, times(1)).stop();
    }

    @Test
    void shouldReportRunningState() {

        when(runtime.isRunning()).thenReturn(true);

        assertTrue(lifecycle.isRunning());
    }

    @Test
    void shouldReportStoppedState() {

        when(runtime.isRunning()).thenReturn(false);

        assertFalse(lifecycle.isRunning());
    }

    @Test
    void shouldEnableAutomaticStartup() {

        assertTrue(lifecycle.isAutoStartup());
    }

    @Test
    void shouldReturnConfiguredPhase() {

        assertEquals(100, lifecycle.getPhase());
    }

    @Test
    void shouldExecuteShutdownCallback() {

        Runnable callback = mock(Runnable.class);

        lifecycle.stop(callback);

        verify(runtime, times(1)).stop();

        verify(callback, times(1)).run();
    }

    @Test
    void shouldExecuteCallbackAfterRuntimeStops() {

        Runnable callback = mock(Runnable.class);

        lifecycle.stop(callback);

        var order = inOrder(runtime, callback);

        order.verify(runtime).stop();

        order.verify(callback).run();
    }

    @Test
    void shouldExecuteCallbackEvenIfShutdownFails() {

        Runnable callback = mock(Runnable.class);

        doThrow(new IllegalStateException("Shutdown failed"))
                .when(runtime)
                .stop();

        assertThrows(
                IllegalStateException.class,
                () -> lifecycle.stop(callback)
        );

        verify(callback, times(1)).run();
    }

    @Test
    void shouldPropagateStartupFailure() {

        when(runtime.isRunning()).thenReturn(false);

        doThrow(new IllegalStateException("Startup failed"))
                .when(runtime)
                .start();

        assertThrows(
                IllegalStateException.class,
                lifecycle::start
        );
    }

    @Test
    void shouldReflectRuntimeStateTransitions() {

        when(runtime.isRunning())
                .thenReturn(false, true, false);

        assertFalse(lifecycle.isRunning());

        assertTrue(lifecycle.isRunning());

        assertFalse(lifecycle.isRunning());
    }
}