package dev.skillpath.skillgraph;

import dev.skillpath.skillgraph.dto.NewCustomSkill;
import java.util.stream.Stream;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.Resource;
import org.springframework.stereotype.Service;
import tools.jackson.databind.json.JsonMapper;

/**
 * Owns the live {@link SkillGraph}: the catalog from {@code skills.json} plus the custom skills
 * stored in the database. Other features read {@link #graph()} and get an immutable snapshot.
 */
@Service
public class SkillCatalog {

	private final CustomSkillRepository customSkills;
	private volatile SkillGraph graph;

	public SkillCatalog(JsonMapper jsonMapper, @Value("classpath:skills.json") Resource catalogFile,
			CustomSkillRepository customSkills) {
		this.customSkills = customSkills;
		this.graph = SkillGraph.of(Stream.concat(
						CatalogFile.read(jsonMapper, catalogFile).stream(),
						customSkills.findAll().stream().map(CustomSkillEntity::toDefinition))
				.toList());
	}

	public SkillGraph graph() {
		return graph;
	}

	/**
	 * Stores a custom skill and adds it to the graph. Checks run against the graph first, so
	 * nothing is saved for a rejected skill.
	 */
	public synchronized Skill addCustomSkill(NewCustomSkill request) {
		var current = graph;
		var existing = current.findByName(request.name());
		if (existing.isPresent()) {
			throw CustomSkillRejectedException.duplicateName(existing.get());
		}
		if (request.parentId() != null && current.find(request.parentId()).isEmpty()) {
			throw CustomSkillRejectedException.unknownParent(request.parentId());
		}
		var definition = customSkills.save(new CustomSkillEntity(request.name().strip(), request.parentId()))
				.toDefinition();
		graph = current.with(definition);
		return definition.skill();
	}
}
