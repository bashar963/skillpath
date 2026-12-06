package dev.skillpath.skillgraph;

import com.fasterxml.jackson.annotation.JsonProperty;
import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.util.Arrays;
import java.util.List;
import org.springframework.core.io.Resource;
import tools.jackson.databind.json.JsonMapper;

/** Reads the challenge's {@code skills.json}: a flat array of {@code {id, name, parent_id}}. */
final class CatalogFile {

	private record Entry(int id, String name, @JsonProperty("parent_id") Integer parentId) {
	}

	private CatalogFile() {
	}

	static List<SkillDefinition> read(JsonMapper jsonMapper, Resource resource) {
		try (InputStream in = resource.getInputStream()) {
			return Arrays.stream(jsonMapper.readValue(in, Entry[].class))
					.map(e -> new SkillDefinition(new Skill(e.id(), e.name(), SkillOrigin.CATALOG), e.parentId()))
					.toList();
		}
		catch (IOException e) {
			throw new UncheckedIOException("Cannot read skill catalog " + resource, e);
		}
	}
}
