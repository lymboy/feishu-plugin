package com.example.feishuproject.dto;
import jakarta.validation.constraints.PositiveOrZero;
public record ContributionRequest(@PositiveOrZero double completedItems,
                                  @PositiveOrZero double acceptedHours,
                                  @PositiveOrZero double qualityScore) { }
