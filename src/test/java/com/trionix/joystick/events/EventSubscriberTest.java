package com.trionix.joystick.events;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.DisplayName;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

@DisplayName("EventSubscriber Interface Tests")
class EventSubscriberTest {

    @Test
    @DisplayName("Should work as functional interface with lambda")
    void shouldWorkWithLambda() {
        List<InputEvent> receivedEvents = new ArrayList<>();
        
        // Create subscriber using lambda
        EventSubscriber<InputEvent> subscriber = receivedEvents::add;
        
        InputEvent testEvent = new InputEvent(0, Control.A, InputEvent.Kind.PRESS, 1.0f, System.nanoTime());
        subscriber.onEvent(testEvent);
        
        assertEquals(1, receivedEvents.size());
        assertEquals(testEvent, receivedEvents.get(0));
    }

    @Test
    @DisplayName("Should work with anonymous class implementation")
    void shouldWorkWithAnonymousClass() {
        List<InputEvent> receivedEvents = new ArrayList<>();
        
        // Create subscriber using anonymous class
        EventSubscriber<InputEvent> subscriber = new EventSubscriber<InputEvent>() {
            @Override
            public void onEvent(InputEvent event) {
                receivedEvents.add(event);
            }
        };
        
        InputEvent testEvent = new InputEvent(0, Control.B, InputEvent.Kind.RELEASE, 0.0f, System.nanoTime());
        subscriber.onEvent(testEvent);
        
        assertEquals(1, receivedEvents.size());
        assertEquals(testEvent, receivedEvents.get(0));
    }

    @Test
    @DisplayName("Should work with method reference")
    void shouldWorkWithMethodReference() {
        TestEventHandler handler = new TestEventHandler();
        
        // Create subscriber using method reference
        EventSubscriber<InputEvent> subscriber = handler::handleEvent;
        
        InputEvent testEvent = new InputEvent(1, Control.LX, InputEvent.Kind.AXIS, 0.5f, System.nanoTime());
        subscriber.onEvent(testEvent);
        
        assertEquals(1, handler.getEventCount());
        assertEquals(testEvent, handler.getLastEvent());
    }

    /**
     * Helper class for testing method references
     */
    private static class TestEventHandler {
        private int eventCount = 0;
        private InputEvent lastEvent;

        public void handleEvent(InputEvent event) {
            eventCount++;
            lastEvent = event;
        }

        public int getEventCount() {
            return eventCount;
        }

        public InputEvent getLastEvent() {
            return lastEvent;
        }
    }
}