package com.recoia.analyticsservice.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.Size;

import java.util.List;

public record BatchEventRequest(
        @NotEmpty @Size(max = 500, message = "at most 500 events per batch") List<@Valid EventRequest> events) {
}
