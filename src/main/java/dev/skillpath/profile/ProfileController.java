package dev.skillpath.profile;

import dev.skillpath.profile.dto.ProfileRequest;
import dev.skillpath.profile.dto.ProfileResponse;
import dev.skillpath.profile.dto.ProfileSummary;
import dev.skillpath.profile.dto.SkillRating;
import dev.skillpath.skillgraph.SkillCatalog;
import jakarta.validation.Valid;
import java.net.URI;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.data.web.PagedModel;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/profiles")
public class ProfileController {

	private final ProfileService profiles;
	private final SkillCatalog catalog;

	public ProfileController(ProfileService profiles, SkillCatalog catalog) {
		this.profiles = profiles;
		this.catalog = catalog;
	}

	/** One page of profiles, by id unless the client asks for another sort. */
	@GetMapping
	public PagedModel<ProfileSummary> list(@PageableDefault(sort = "id") Pageable pageable) {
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
