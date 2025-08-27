package com.trionix.joystick.events;

import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * In-memory event bus for distributing events to subscribers.
 * Provides type-safe event handling with synchronous delivery.
 * Thread-safe for concurrent subscription/unsubscription.
 */
public class EventBus {
    private final List<EventSubscriber<InputEvent>> subscribers = new CopyOnWriteArrayList<>();
    private static final Logger logger = LoggerFactory.getLogger(EventBus.class);

    /**
     * Subscribe to InputEvent notifications.
     *
     * @param subscriber the subscriber to add
     * @throws IllegalArgumentException if subscriber is null
     */
    public void subscribe(EventSubscriber<InputEvent> subscriber) {
        if (subscriber == null) {
            throw new IllegalArgumentException("Subscriber cannot be null");
        }
        subscribers.add(subscriber);
    }

    /**
     * Unsubscribe from InputEvent notifications.
     *
     * @param subscriber the subscriber to remove
     * @return true if the subscriber was removed, false if it wasn't found
     */
    public boolean unsubscribe(EventSubscriber<InputEvent> subscriber) {
        return subscribers.remove(subscriber);
    }

    /**
     * Publish an InputEvent to all subscribers synchronously.
     * Events are delivered in the order subscribers were added.
     * If a subscriber throws an exception, it is caught and logged,
     * but delivery continues to remaining subscribers.
     *
     * @param event the event to publish
     * @throws IllegalArgumentException if event is null
     */
    public void publish(InputEvent event) {
        if (event == null) {
            throw new IllegalArgumentException("Event cannot be null");
        }

        for (EventSubscriber<InputEvent> subscriber : subscribers) {
            try {
                subscriber.onEvent(event);
            } catch (Exception e) {
                // Log error but continue delivery to other subscribers
                logger.error("Error delivering event to subscriber", e);
            }
        }
    }

    /**
     * Get the current number of subscribers.
     *
     * @return the number of active subscribers
     */
    public int getSubscriberCount() {
        return subscribers.size();
    }

    /**
     * Remove all subscribers.
     */
    public void clear() {
        subscribers.clear();
    }
}