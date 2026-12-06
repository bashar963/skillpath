package dev.skillpath.profile;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.PositiveOrZero;

/** A skill a user has, how well, and for how many years. */
public record ProfileSkill(@Positive int skillId, @NotNull Proficiency level, @PositiveOrZero @Max(60) int years) {
}
