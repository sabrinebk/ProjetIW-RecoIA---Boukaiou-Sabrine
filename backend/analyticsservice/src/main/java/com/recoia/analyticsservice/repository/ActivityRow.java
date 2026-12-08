package com.recoia.analyticsservice.repository;

import com.recoia.analyticsservice.enums.EventType;

/** Nombre d'événements d'un type pour un jour donné (année / mois / jour). */
public interface ActivityRow {
    Integer getYr();

    Integer getMo();

    Integer getDy();

    EventType getEventType();

    Long getTotal();
}
