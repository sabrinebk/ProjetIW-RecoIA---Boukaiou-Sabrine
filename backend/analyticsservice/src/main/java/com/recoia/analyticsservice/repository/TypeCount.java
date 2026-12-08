package com.recoia.analyticsservice.repository;

import com.recoia.analyticsservice.enums.EventType;

public interface TypeCount {
    EventType getEventType();

    Long getTotal();
}
