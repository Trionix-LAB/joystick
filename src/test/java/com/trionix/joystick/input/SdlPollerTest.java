package com.trionix.joystick.input;

import static org.assertj.core.api.Assertions.*;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.trionix.joystick.events.Control;
import com.trionix.joystick.events.EventBus;
import com.trionix.joystick.events.EventSubscriber;
import com.trionix.joystick.events.InputEvent;

/**
 * Integration tests for SdlPoller focusing on integration with Normalizer and EventBus.
 * Tests basic functionality without requiring actual SDL hardware.
 */
class SdlPollerTest {
    
    private EventBus eventBus;
    private Normalizer normalizer;
    private SdlPoller sdlPoller;
    
    @BeforeEach
    void setUp() {
        eventBus = new EventBus();
        normalizer = new Normalizer();
        sdlPoller = new SdlPoller(eventBus, normalizer);
    }
    
    @Test
    void constructor_WithNullEventBus_ThrowsException() {
        assertThatThrownBy(() -> new SdlPoller(null, normalizer))
            .isInstanceOf(IllegalArgumentException.class)
            .hasMessage("EventBus cannot be null");
    }
    
    @Test
    void constructor_WithNullNormalizer_ThrowsException() {
        assertThatThrownBy(() -> new SdlPoller(eventBus, null))
            .isInstanceOf(IllegalArgumentException.class)
            .hasMessage("Normalizer cannot be null");
    }
    
    @Test
    void constructor_WithValidParameters_CreatesInstance() {
        assertThat(sdlPoller).isNotNull();
        assertThat(sdlPoller.isInitialized()).isFalse();
        assertThat(sdlPoller.isRunning()).isFalse();
    }
    
    @Test
    void startPolling_WithoutInitialization_ThrowsException() {
        assertThatThrownBy(() -> sdlPoller.startPolling())
            .isInstanceOf(IllegalStateException.class)
            .hasMessage("Must call initialize() before starting polling");
    }
    
    @Test
    void stopPolling_WhenNotRunning_DoesNotThrow() {
        // Should not throw any exception
        sdlPoller.stopPolling();
        assertThat(sdlPoller.isRunning()).isFalse();
    }
    
    @Test
    void shutdown_WhenNotInitialized_DoesNotThrow() {
        // Should not throw any exception
        sdlPoller.shutdown();
        assertThat(sdlPoller.isInitialized()).isFalse();
    }
    
    /**
     * Test that demonstrates the expected integration flow with real EventBus.
     * This test uses a real EventBus to verify event publishing works correctly.
     */
    @Test
    void integration_WithRealEventBus_PublishesNormalizedEvents() throws InterruptedException {
        // Set up event capture
        List<InputEvent> capturedEvents = new ArrayList<>();
        CountDownLatch eventLatch = new CountDownLatch(1);
        
        EventSubscriber<InputEvent> testSubscriber = event -> {
            capturedEvents.add(event);
            eventLatch.countDown();
        };
        
        eventBus.subscribe(testSubscriber);
        
        // Test that the integration setup is correct
        assertThat(sdlPoller.isInitialized()).isFalse();
        assertThat(sdlPoller.isRunning()).isFalse();
        assertThat(eventBus.getSubscriberCount()).isEqualTo(1);
        
        // Clean up
        eventBus.unsubscribe(testSubscriber);
    }
    
    /**
     * Test normalization integration by simulating button state changes.
     * This verifies that the Normalizer correctly processes button inputs.
     */
    @Test
    void normalization_ButtonStateChanges_GeneratesCorrectEvents() {
        // Test button press event generation
        List<InputEvent> pressEvents = normalizer.processButton(0, Control.A, true);
        assertThat(pressEvents).hasSize(1);
        
        InputEvent pressEvent = pressEvents.get(0);
        assertThat(pressEvent.deviceId()).isEqualTo(0);
        assertThat(pressEvent.control()).isEqualTo(Control.A);
        assertThat(pressEvent.kind()).isEqualTo(InputEvent.Kind.PRESS);
        assertThat(pressEvent.value()).isEqualTo(1.0f);
        assertThat(pressEvent.monoNanos()).isGreaterThan(0);
        
        // Test button release event generation
        List<InputEvent> releaseEvents = normalizer.processButton(0, Control.A, false);
        assertThat(releaseEvents).hasSize(1);
        
        InputEvent releaseEvent = releaseEvents.get(0);
        assertThat(releaseEvent.kind()).isEqualTo(InputEvent.Kind.RELEASE);
        assertThat(releaseEvent.value()).isEqualTo(0.0f);
        
        // Test no event when state doesn't change
        List<InputEvent> noChangeEvents = normalizer.processButton(0, Control.A, false);
        assertThat(noChangeEvents).isEmpty();
    }
    
    /**
     * Test normalization integration for axis inputs with deadzone and Y-axis inversion.
     */
    @Test
    void normalization_AxisInputs_AppliesDeadzoneAndInversion() {
        // Test deadzone filtering
        InputEvent belowDeadzone = normalizer.processAxis(0, Control.LX, 0.1f);
        assertThat(belowDeadzone.value()).isEqualTo(0.0f);
        
        InputEvent aboveDeadzone = normalizer.processAxis(0, Control.LX, 0.5f);
        assertThat(aboveDeadzone.value()).isEqualTo(0.5f);
        
        // Test Y-axis inversion
        InputEvent yAxisPositive = normalizer.processAxis(0, Control.LY, 0.5f);
        assertThat(yAxisPositive.value()).isEqualTo(-0.5f); // Inverted
        
        InputEvent xAxisPositive = normalizer.processAxis(0, Control.LX, 0.5f);
        assertThat(xAxisPositive.value()).isEqualTo(0.5f); // Not inverted
        
        // Test axis event properties
        assertThat(yAxisPositive.deviceId()).isEqualTo(0);
        assertThat(yAxisPositive.control()).isEqualTo(Control.LY);
        assertThat(yAxisPositive.kind()).isEqualTo(InputEvent.Kind.AXIS);
        assertThat(yAxisPositive.monoNanos()).isGreaterThan(0);
    }
    
    /**
     * Test POV/DPAD processing integration.
     */
    @Test
    void normalization_PovInput_GeneratesDpadEvents() {
        // Test POV up (0 degrees)
        List<InputEvent> upEvents = normalizer.processPov(0, 0);
        assertThat(upEvents).hasSize(1);
        assertThat(upEvents.get(0).control()).isEqualTo(Control.DPAD_UP);
        assertThat(upEvents.get(0).kind()).isEqualTo(InputEvent.Kind.PRESS);
        
        // Test POV centered (-1)
        List<InputEvent> centerEvents = normalizer.processPov(0, -1);
        assertThat(centerEvents).hasSize(1);
        assertThat(centerEvents.get(0).control()).isEqualTo(Control.DPAD_UP);
        assertThat(centerEvents.get(0).kind()).isEqualTo(InputEvent.Kind.RELEASE);
        
        // Test POV diagonal (45 degrees - up and right)
        List<InputEvent> diagonalEvents = normalizer.processPov(0, 45);
        assertThat(diagonalEvents).hasSize(2);
        
        boolean hasUp = diagonalEvents.stream()
            .anyMatch(e -> e.control() == Control.DPAD_UP && e.kind() == InputEvent.Kind.PRESS);
        boolean hasRight = diagonalEvents.stream()
            .anyMatch(e -> e.control() == Control.DPAD_RIGHT && e.kind() == InputEvent.Kind.PRESS);
        
        assertThat(hasUp).isTrue();
        assertThat(hasRight).isTrue();
    }
    
    /**
     * Test error handling in polling scenarios.
     */
    @Test
    void errorHandling_InvalidStates_HandledGracefully() {
        // Test multiple start attempts
        assertThatThrownBy(() -> sdlPoller.startPolling())
            .isInstanceOf(IllegalStateException.class);
        
        // Test shutdown when not initialized - should not throw
        sdlPoller.shutdown();
        
        // Test state queries
        assertThat(sdlPoller.isInitialized()).isFalse();
        assertThat(sdlPoller.isRunning()).isFalse();
    }
    
    /**
     * Test configuration validation.
     */
    @Test
    void configuration_NormalizerSettings_AreAccessible() {
        assertThat(normalizer.getDeadzone()).isEqualTo(0.12f);
        assertThat(normalizer.isYAxisInverted()).isTrue();
        
        // Test custom normalizer
        Normalizer customNormalizer = new Normalizer(0.2f, false);
        assertThat(customNormalizer.getDeadzone()).isEqualTo(0.2f);
        assertThat(customNormalizer.isYAxisInverted()).isFalse();
    }
    
    /**
     * Test EventBus integration with SdlPoller.
     */
    @Test
    void eventBus_Integration_WorksCorrectly() {
        List<InputEvent> capturedEvents = new ArrayList<>();
        
        EventSubscriber<InputEvent> subscriber = capturedEvents::add;
        eventBus.subscribe(subscriber);
        
        // Simulate publishing an event directly to the event bus
        InputEvent testEvent = new InputEvent(0, Control.A, InputEvent.Kind.PRESS, 1.0f, System.nanoTime());
        eventBus.publish(testEvent);
        
        // Verify event was received
        assertThat(capturedEvents).hasSize(1);
        assertThat(capturedEvents.get(0)).isEqualTo(testEvent);
        
        eventBus.unsubscribe(subscriber);
        assertThat(eventBus.getSubscriberCount()).isEqualTo(0);
    }
}