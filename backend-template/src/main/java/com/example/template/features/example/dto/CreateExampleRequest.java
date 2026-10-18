package com.example.template.features.example.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record CreateExampleRequest(
        @NotBlank @Size(max = 100) String name,
        @Size(max = 500) String description) {}
