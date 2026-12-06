package dev.skillpath.progress;

import dev.skillpath.progress.dto.ProgressResponse;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/profiles/{profileId}/progress")
public class ProgressController {

	private final ProgressService progress;

	public ProgressController(ProgressService progress) {
		this.progress = progress;
	}

	/** What is done, what comes next, and how the path changed since it was accepted. */
	@GetMapping
	public ProgressResponse get(@PathVariable long profileId) {
		return ProgressResponse.of(profileId, progress.progress(profileId));
	}

	/** Follow the current path from now on: later changes are measured against it. */
	@PutMapping("/plan")
	public ProgressResponse acceptPath(@PathVariable long profileId,
			@RequestParam(defaultValue = "10") @Min(1) @Max(60) int hoursPerWeek) {
		return ProgressResponse.of(profileId, progress.acceptPath(profileId, hoursPerWeek));
	}

	/** Mark the step for this skill done. */
	@PutMapping("/steps/{skillId}")
	public ProgressResponse complete(@PathVariable long profileId, @PathVariable int skillId) {
		return ProgressResponse.of(profileId, progress.complete(profileId, skillId));
	}

	/** Take back a step marked done. */
	@DeleteMapping("/steps/{skillId}")
	public ProgressResponse undo(@PathVariable long profileId, @PathVariable int skillId) {
		return ProgressResponse.of(profileId, progress.undo(profileId, skillId));
	}
}
