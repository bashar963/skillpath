package dev.skillpath.profile;

import dev.skillpath.profile.dto.ProfileRequest;
import dev.skillpath.profile.dto.ProfileResponse;
import dev.skillpath.profile.dto.ProfileSummary;
import dev.skillpath.profile.dto.SkillRating;
import dev.skillpath.skillgraph.SkillCatalog;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Pattern;
import java.net.URI;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PagedModel;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/profiles")
public class ProfileController {

	/** Sortable fields of the list, each optionally followed by {@code ,asc} or {@code ,desc}. */
	private static final String SORT_PATTERN = "(id|name|yearsOfExperience)(,(asc|desc))?";

	private final ProfileService profiles;
	private final SkillCatalog catalog;

	public ProfileController(ProfileService profiles, SkillCatalog catalog) {
		this.profiles = profiles;
		this.catalog = catalog;
	}

	/**
	 * One page of profiles. The parameters are checked here rather than left to Spring Data, so a
	 * wrong page, size or sort is a 400 that says what is allowed, never silently replaced.
	 */
	@GetMapping
	public PagedModel<ProfileSummary> list(
			@RequestParam(defaultValue = "0") @Min(0) int page,
			@RequestParam(defaultValue = "10") @Min(1) @Max(100) int size,
			@RequestParam(defaultValue = "id") @Pattern(regexp = SORT_PATTERN,
					message = "must be id, name or yearsOfExperience, optionally followed by ,asc or ,desc") String sort) {
		var field = sort.split(",");
		var direction = field.length == 2 ? Sort.Direction.fromString(field[1]) : Sort.Direction.ASC;
		var pageable = PageRequest.of(page, size, Sort.by(direction, field[0]));
		return new PagedModel<>(profiles.list(pageable).map(ProfileSummary::of));
	}

	@GetMapping("/{id}")
	public ProfileResponse get(@PathVariable long id) {
		return view(profiles.get(id));
	}

	@PostMapping
	public ResponseEntity<ProfileResponse> create(@Valid @RequestBody ProfileRequest request) {
		var profile = profiles.create(request);
		return ResponseEntity.created(URI.create("/api/v1/profiles/" + profile.id())).body(view(profile));
	}

	@PutMapping("/{id}")
	public ProfileResponse replace(@PathVariable long id, @Valid @RequestBody ProfileRequest request) {
		return view(profiles.replace(id, request));
	}

	@PutMapping("/{id}/skills/{skillId}")
	public ProfileResponse rateSkill(@PathVariable long id, @PathVariable int skillId,
			@Valid @RequestBody SkillRating rating) {
		return view(profiles.rateSkill(id, skillId, rating));
	}

	@DeleteMapping("/{id}/skills/{skillId}")
	public ProfileResponse removeSkill(@PathVariable long id, @PathVariable int skillId) {
		return view(profiles.removeSkill(id, skillId));
	}

	@PutMapping("/{id}/goal")
	public ProfileResponse changeGoal(@PathVariable long id, @Valid @RequestBody Goal goal) {
		return view(profiles.changeGoal(id, goal));
	}

	private ProfileResponse view(Profile profile) {
		return ProfileResponse.of(profile, catalog.graph());
	}
}
