package com.trionix.joystick.events;

/**
 * Generic interface for type-safe event subscribers.
 * Implementations receive events of the specified type.
 *
 * @param <T> the type of event this subscriber handles
 */
@FunctionalInterface
public interface EventSubscriber<T> {
    /**
     * Handle an event of the specified type.
     *
     * @param event the event to handle
     */
    void onEvent(T event);
}