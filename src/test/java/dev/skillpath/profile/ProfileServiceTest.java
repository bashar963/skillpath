package dev.skillpath.profile;

import dev.skillpath.profile.dto.ProfileRequest;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verifyNoInteractions;

import dev.skillpath.skillgraph.Skill;
import dev.skillpath.skillgraph.SkillCatalog;
import dev.skillpath.skillgraph.SkillGraph;
import dev.skillpath.skillgraph.SkillOrigin;
import java.util.List;
import org.junit.jupiter.api.Test;

class ProfileServiceTest {

	private final ProfileRepository repository = mock(ProfileRepository.class);
	private final SkillCatalog catalog = mock(SkillCatalog.class);
	private final ProfileService service = new ProfileService(repository, catalog);

	@Test
	void rejectsUnknownAndRepeatedSkillsInOneProblem() {
		given(catalog.graph()).willReturn(SkillGraph.builder()
				.root(new Skill(92, "SQL", SkillOrigin.CATALOG))
				.build());
		var request = new ProfileRequest("Sam", 6, List.of(
				new ProfileSkill(92, Proficiency.ADVANCED, 4),
				new ProfileSkill(92, Proficiency.BEGINNER, 1),
				new ProfileSkill(7777, Proficiency.BEGINNER, 1)),
				new Goal.Stack(8888));

		assertThatThrownBy(() -> service.create(request))
				.isInstanceOfSatisfying(InvalidProfileException.class, e -> assertThat(e.getBody().getProperties())
						.containsEntry("errors", List.of(
								"skill 92 is listed 2 times", "unknown skill id 7777", "unknown skill id 8888")));
		verifyNoInteractions(repository);
	}
}
