package dev.skillpath.path;

import dev.skillpath.path.dto.PathResponse;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/profiles/{profileId}/path")
public class PathController {

	private final PathService paths;

	public PathController(PathService paths) {
		this.paths = paths;
	}

	/** The steps to close the gap, in learning order, scheduled at {@code hoursPerWeek}. */
	@GetMapping
	public PathResponse get(@PathVariable long profileId,
			@RequestParam(defaultValue = "10") @Min(1) @Max(60) int hoursPerWeek) {
		return PathResponse.of(profileId, paths.pathFor(profileId, hoursPerWeek));
	}

	/**
	 * Forgets Claude's advice for this profile and builds the path again, asking Claude anew;
	 * the fixed rule answers for any step Claude cannot advise.
	 */
	@DeleteMapping("/advice")
	public PathResponse readvise(@PathVariable long profileId,
			@RequestParam(defaultValue = "10") @Min(1) @Max(60) int hoursPerWeek) {
		return PathResponse.of(profileId, paths.readvise(profileId, hoursPerWeek));
	}
}
