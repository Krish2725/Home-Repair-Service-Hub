package edu.sst.homerepairservicehub.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.Size;

import java.util.Set;

public record CustomerProfilePatchRequest(
        String name,

        @Email(message = "Email must be valid")
        String email,

        @Size(max = 1000, message = "Description must not exceed 1000 characters")
        String description,

        Set<String> tags
) {
}
