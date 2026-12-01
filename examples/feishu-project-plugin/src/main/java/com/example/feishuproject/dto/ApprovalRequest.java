package com.example.feishuproject.dto;

import jakarta.validation.constraints.NotBlank;
import java.util.List;

public record ApprovalRequest(
        @NotBlank String workItemId,
        @NotBlank String requesterId,
        @NotBlank String action,
        List<String> approverIds,
        String reason) { }
