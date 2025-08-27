package com.trionix.joystick.events;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.DisplayName;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.*;

@DisplayName("EventBus Tests")
class EventBusTest {

    private EventBus eventBus;
    private InputEvent testEvent;

    @BeforeEach
    void setUp() {
        eventBus = new EventBus();
        testEvent = new InputEvent(0, Control.A, InputEvent.Kind.PRESS, 1.0f, System.nanoTime());
    }

    @Test
    @DisplayName("Should start with zero subscribers")
    void shouldStartWithZeroSubscribers() {
        assertEquals(0, eventBus.getSubscriberCount());
    }

    @Test
    @DisplayName("Should add subscriber successfully")
    void shouldAddSubscriber() {
        EventSubscriber<InputEvent> subscriber = event -> {};
        
        eventBus.subscribe(subscriber);
        
        assertEquals(1, eventBus.getSubscriberCount());
    }

    @Test
    @DisplayName("Should reject null subscriber")
    void shouldRejectNullSubscriber() {
        assertThrows(IllegalArgumentException.class, () -> {
            eventBus.subscribe(null);
        });
    }

    @Test
    @DisplayName("Should remove subscriber successfully")
    void shouldRemoveSubscriber() {
        EventSubscriber<InputEvent> subscriber = event -> {};
        eventBus.subscribe(subscriber);
        
        boolean removed = eventBus.unsubscribe(subscriber);
        
        assertTrue(removed);
        assertEquals(0, eventBus.getSubscriberCount());
    }

    @Test
    @DisplayName("Should return false when removing non-existent subscriber")
    void shouldReturnFalseForNonExistentSubscriber() {
        EventSubscriber<InputEvent> subscriber = event -> {};
        
        boolean removed = eventBus.unsubscribe(subscriber);
        
        assertFalse(removed);
    }

    @Test
    @DisplayName("Should deliver event to single subscriber")
    void shouldDeliverEventToSingleSubscriber() {
        List<InputEvent> receivedEvents = new ArrayList<>();
        EventSubscriber<InputEvent> subscriber = receivedEvents::add;
        eventBus.subscribe(subscriber);
        
        eventBus.publish(testEvent);
        
        assertEquals(1, receivedEvents.size());
        assertEquals(testEvent, receivedEvents.get(0));
    }

    @Test
    @DisplayName("Should deliver event to multiple subscribers")
    void shouldDeliverEventToMultipleSubscribers() {
        List<InputEvent> events1 = new ArrayList<>();
        List<InputEvent> events2 = new ArrayList<>();
        List<InputEvent> events3 = new ArrayList<>();
        
        eventBus.subscribe(events1::add);
        eventBus.subscribe(events2::add);
        eventBus.subscribe(events3::add);
        
        eventBus.publish(testEvent);
        
        assertEquals(1, events1.size());
        assertEquals(1, events2.size());
        assertEquals(1, events3.size());
        assertEquals(testEvent, events1.get(0));
        assertEquals(testEvent, events2.get(0));
        assertEquals(testEvent, events3.get(0));
    }

    @Test
    @DisplayName("Should deliver events in subscription order")
    void shouldDeliverEventsInSubscriptionOrder() {
        List<Integer> deliveryOrder = new ArrayList<>();
        
        eventBus.subscribe(event -> deliveryOrder.add(1));
        eventBus.subscribe(event -> deliveryOrder.add(2));
        eventBus.subscribe(event -> deliveryOrder.add(3));
        
        eventBus.publish(testEvent);
        
        assertEquals(List.of(1, 2, 3), deliveryOrder);
    }

    @Test
    @DisplayName("Should reject null event")
    void shouldRejectNullEvent() {
        assertThrows(IllegalArgumentException.class, () -> {
            eventBus.publish(null);
        });
    }

    @Test
    @DisplayName("Should continue delivery when subscriber throws exception")
    void shouldContinueDeliveryWhenSubscriberThrows() {
        AtomicInteger successfulDeliveries = new AtomicInteger(0);
        
        // First subscriber throws exception
        eventBus.subscribe(event -> {
            throw new RuntimeException("Test exception");
        });
        
        // Second subscriber should still receive event
        eventBus.subscribe(event -> successfulDeliveries.incrementAndGet());
        
        // Third subscriber should also receive event
        eventBus.subscribe(event -> successfulDeliveries.incrementAndGet());
        
        // Should not throw exception
        assertDoesNotThrow(() -> eventBus.publish(testEvent));
        
        // Both non-throwing subscribers should have received the event
        assertEquals(2, successfulDeliveries.get());
    }

    @Test
    @DisplayName("Should handle multiple events to same subscribers")
    void shouldHandleMultipleEvents() {
        List<InputEvent> receivedEvents = new ArrayList<>();
        eventBus.subscribe(receivedEvents::add);
        
        InputEvent event1 = new InputEvent(0, Control.A, InputEvent.Kind.PRESS, 1.0f, 1000L);
        InputEvent event2 = new InputEvent(0, Control.B, InputEvent.Kind.RELEASE, 0.0f, 2000L);
        InputEvent event3 = new InputEvent(1, Control.LX, InputEvent.Kind.AXIS, 0.5f, 3000L);
        
        eventBus.publish(event1);
        eventBus.publish(event2);
        eventBus.publish(event3);
        
        assertEquals(3, receivedEvents.size());
        assertEquals(event1, receivedEvents.get(0));
        assertEquals(event2, receivedEvents.get(1));
        assertEquals(event3, receivedEvents.get(2));
    }

    @Test
    @DisplayName("Should clear all subscribers")
    void shouldClearAllSubscribers() {
        eventBus.subscribe(event -> {});
        eventBus.subscribe(event -> {});
        eventBus.subscribe(event -> {});
        
        assertEquals(3, eventBus.getSubscriberCount());
        
        eventBus.clear();
        
        assertEquals(0, eventBus.getSubscriberCount());
    }

    @Test
    @DisplayName("Should handle subscription after unsubscription")
    void shouldHandleResubscription() {
        List<InputEvent> receivedEvents = new ArrayList<>();
        EventSubscriber<InputEvent> subscriber = receivedEvents::add;
        
        // Subscribe, publish, unsubscribe
        eventBus.subscribe(subscriber);
        eventBus.publish(testEvent);
        eventBus.unsubscribe(subscriber);
        
        // Subscribe again and publish
        eventBus.subscribe(subscriber);
        InputEvent secondEvent = new InputEvent(1, Control.B, InputEvent.Kind.PRESS, 1.0f, System.nanoTime());
        eventBus.publish(secondEvent);
        
        assertEquals(2, receivedEvents.size());
        assertEquals(testEvent, receivedEvents.get(0));
        assertEquals(secondEvent, receivedEvents.get(1));
    }

    @Test
    @DisplayName("Should handle empty subscriber list")
    void shouldHandleEmptySubscriberList() {
        // Should not throw exception when no subscribers
        assertDoesNotThrow(() -> eventBus.publish(testEvent));
    }
}