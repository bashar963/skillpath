package dev.skillpath.gap;

import dev.skillpath.gap.dto.GapResponse;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** The gap belongs to a profile, so it lives under the profile's path. */
@RestController
@RequestMapping("/api/v1/profiles/{profileId}/gap")
public class GapController {

	private final GapService gaps;

	public GapController(GapService gaps) {
		this.gaps = gaps;
	}

	@GetMapping
	public GapResponse get(@PathVariable long profileId) {
		return GapResponse.of(profileId, gaps.analyse(profileId));
	}

	/** Adds a skill to the gap. */
	@PutMapping("/skills/{skillId}")
	public GapResponse addSkill(@PathVariable long profileId, @PathVariable int skillId) {
		return GapResponse.of(profileId, gaps.addSkill(profileId, skillId));
	}

	/** Removes a skill from the gap. */
	@DeleteMapping("/skills/{skillId}")
	public GapResponse removeSkill(@PathVariable long profileId, @PathVariable int skillId) {
		return GapResponse.of(profileId, gaps.removeSkill(profileId, skillId));
	}

	/** Drops all additions and removals. */
	/**
	 * Forgets how Claude read the goal and asks again. Useful after a fallback, or to see a fresh
	 * reading; the deterministic rules answer if Claude still cannot.
	 */
	@DeleteMapping("/interpretation")
	public GapResponse reinterpretGoal(@PathVariable long profileId) {
		return GapResponse.of(profileId, gaps.reinterpretGoal(profileId));
	}

	@DeleteMapping("/adjustments")
	public GapResponse resetAdjustments(@PathVariable long profileId) {
		return GapResponse.of(profileId, gaps.resetAdjustments(profileId));
	}
}
