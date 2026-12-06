package com.esd.erp.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.util.List;

public record SelectionRequest(
        @NotNull(message = "courseIds is required")
        @Size(min = 4, max = 6, message = "Select minimum 4 and maximum 6 courses")
        List<@NotNull Long> courseIds) {
}
