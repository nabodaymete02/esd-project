package com.esd.erp.dto;

import java.util.List;

public record CourseDto(
        Long id,
        String code,
        String name,
        String description,
        Integer year,
        String term,
        String faculty,
        Integer credits,
        Integer capacity,
        long enrolled,
        List<PrerequisiteDto> prerequisites) {
}
