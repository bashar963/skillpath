package dev.skillpath.profile.dto;

import dev.skillpath.profile.Proficiency;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;

/** Body of {@code PUT /api/v1/profiles/{id}/skills/{skillId}}: the skill id comes from the path. */
public record SkillRating(@NotNull Proficiency level, @PositiveOrZero @Max(60) int years) {
}
