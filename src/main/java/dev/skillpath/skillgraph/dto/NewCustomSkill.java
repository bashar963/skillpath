package dev.skillpath.skillgraph.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * Request to add a skill the catalog does not have.
 *
 * @param name     unique among all skills, ignoring case
 * @param parentId the prerequisite skill, or absent for a new root
 */
public record NewCustomSkill(@NotBlank @Size(max = 100) String name, Integer parentId) {
}
