package com.recoia.interactionservice.repository;

/** Projection : moyenne et nombre de notes d'un livre, calculés par MySQL. */
public interface RatingAggregate {
    Long getBookId();

    Double getAverage();

    Long getTotal();
}
