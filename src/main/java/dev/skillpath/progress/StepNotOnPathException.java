package dev.skillpath.progress;

import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.web.ErrorResponseException;

/** A skill marked done that is not a step of the current path: a 409 problem. */
public class StepNotOnPathException extends ErrorResponseException {

	public StepNotOnPathException(long profileId, int skillId, String skillName) {
		super(HttpStatus.CONFLICT, problem(profileId, skillId, skillName), null);
	}

	private static ProblemDetail problem(long profileId, int skillId, String skillName) {
		var problem = ProblemDetail.forStatusAndDetail(HttpStatus.CONFLICT,
				"%s is not a step of profile %d's path".formatted(skillName, profileId));
		problem.setTitle("Not a step of the path");
		problem.setProperty("profileId", profileId);
		problem.setProperty("skillId", skillId);
		return problem;
	}
}
