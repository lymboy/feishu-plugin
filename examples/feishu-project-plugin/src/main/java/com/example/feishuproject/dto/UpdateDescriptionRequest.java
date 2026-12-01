package com.example.feishuproject.dto;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
public record UpdateDescriptionRequest(@NotBlank String projectKey, @NotBlank String workItemTypeKey,
                                      @NotNull Long workItemId, @NotBlank String value) { }
