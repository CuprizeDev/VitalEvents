package com.vitaldev.events.events;

public enum EventType {
    CITADEL,
    CONQUEST,
    DTC,
    ENVOY,
    LMS,
    LTS,
    METEORS,
    MOB,
    ODDBALL;

    public static boolean isValidEvent(String name) {
        for (EventType event : EventType.values()) {
            if (event.name().equalsIgnoreCase(name)) {
                return true;
            }
        }
        return false;
    }

    public static EventType getEvent(String name) {
        for (EventType event : EventType.values()) {
            if (event.name().equalsIgnoreCase(name)) {
                return event;
            }
        }
        return null;
    }
}
