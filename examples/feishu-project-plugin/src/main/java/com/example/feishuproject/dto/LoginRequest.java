package com.example.feishuproject.dto;
import jakarta.validation.constraints.NotBlank;
public record LoginRequest(@NotBlank String code) { }
