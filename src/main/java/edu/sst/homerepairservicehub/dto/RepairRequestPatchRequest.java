package edu.sst.homerepairservicehub.dto;

import jakarta.validation.constraints.Size;

import java.util.Set;

public record RepairRequestPatchRequest(
        String title,

        @Size(max = 1000, message = "Description must not exceed 1000 characters")
        String description,

        Set<String> tags,

        Long ownerId
) {
}
