package com.example.feishuproject.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Positive;
import java.time.LocalDate;

public record WorklogRequest(
        @NotBlank String workItemId,
        @NotBlank String userId,
        @Positive double hours,
        LocalDate workDate,
        String note) { }
