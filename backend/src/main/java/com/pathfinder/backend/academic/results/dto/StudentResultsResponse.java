package com.pathfinder.backend.academic.results.dto;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

public record StudentResultsResponse(
        List<MonthlyResult> monthlyResults,
        List<TermResult> termResults
) {
    public record MonthlyResult(
            UUID id,
            String assessmentTitle,
            String subjectCode,
            String subjectName,
            Short year,
            Short month,
            Short assessmentNumber,
            BigDecimal marksObtained,
            Integer maxMarks,
            String grade
    ) {}

    public record TermResult(
            UUID id,
            String examinationTitle,
            BigDecimal marksObtained,
            Integer maxMarks,
            String grade
    ) {}
}
