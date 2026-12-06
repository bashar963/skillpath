package dev.skillpath.profile.dto;

import dev.skillpath.profile.Goal;
import dev.skillpath.profile.ProfileSkill;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;
import java.util.List;

/** Body of {@code POST /api/v1/profiles} and {@code PUT /api/v1/profiles/{id}}. */
public record ProfileRequest(
		@NotBlank @Size(max = 100) String name,
		@PositiveOrZero @Max(60) int yearsOfExperience,
		@NotNull List<@NotNull @Valid ProfileSkill> skills,
		@NotNull @Valid Goal goal) {
}
