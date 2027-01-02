package com.pathfinder.backend.academic.results.dto;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

/** Published examination results. */
public record StudentResultsResponse(List<TermResult> termResults) {
    public record TermResult(
            UUID id,
            String examinationTitle,
            BigDecimal marksObtained,
            Integer maxMarks,
            String grade
    ) {}
}
