package dev.skillpath.skillgraph;

import dev.skillpath.skillgraph.dto.NewCustomSkill;
import dev.skillpath.skillgraph.dto.SkillDetail;
import jakarta.validation.Valid;
import java.net.URI;
import java.util.List;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/skills")
public class SkillController {

	private final SkillCatalog catalog;

	public SkillController(SkillCatalog catalog) {
		this.catalog = catalog;
	}

	/** All skills sorted by name, or those whose name contains {@code q}. */
	@GetMapping
	public List<Skill> list(@RequestParam(defaultValue = "") String q) {
		var graph = catalog.graph();
		return q.isBlank() ? graph.skills() : graph.search(q);
	}

	@GetMapping("/{id}")
	public SkillDetail get(@PathVariable int id) {
		var graph = catalog.graph();
		return SkillDetail.of(graph, graph.require(id));
	}

	@PostMapping
	public ResponseEntity<SkillDetail> addCustom(@Valid @RequestBody NewCustomSkill request) {
		var skill = catalog.addCustomSkill(request);
		return ResponseEntity.created(URI.create("/api/v1/skills/" + skill.id()))
				.body(SkillDetail.of(catalog.graph(), skill));
	}
}
