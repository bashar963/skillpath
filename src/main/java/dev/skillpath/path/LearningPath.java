package dev.skillpath.path;

import dev.skillpath.gap.Gap;
import dev.skillpath.gap.Gap.MissingSkill;
import dev.skillpath.skillgraph.SkillGraph;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * An ordered plan to learn the skills a gap is missing. Pure: built from the gap and the graph.
 *
 * <p>Order: goal skills first, in the order the goal named them, then added skills. Each one
 * comes right after the missing skills it builds on, so a learner finishes one chain (Java, then
 * Spring Boot) before starting the next (SQL, then PostgreSQL), and every step's prerequisites
 * come before it.
 *
 * <p>Estimates are deliberately simple and visible: {@value #NEW_ROOT_HOURS} hours for a new
 * skill with no prerequisite, {@value #NEW_CHILD_HOURS} for one that builds on another, and half
 * of that to take a beginner skill to intermediate. Claude can then replace a step's focus and
 * hours for the learner ({@link #advised}); the order and the steps never come from Claude.
 *
 * @param coaching who advised the focus and hours, and a sentence on it
 */
public record LearningPath(Gap gap, int hoursPerWeek, List<Step> steps, Coaching coaching) {

	static final int NEW_ROOT_HOURS = 40;
	static final int NEW_CHILD_HOURS = 24;

	public LearningPath {
		steps = List.copyOf(steps);
	}

	public int totalHours() {
		return steps.stream().mapToInt(Step::hours).sum();
	}

	public int weeks() {
		return steps.isEmpty() ? 0 : steps.getLast().endWeek();
	}

	public static LearningPath of(Gap gap, SkillGraph graph, int hoursPerWeek) {
		if (hoursPerWeek < 1) {
			throw new IllegalArgumentException("hoursPerWeek must be at least 1, was " + hoursPerWeek);
		}
		var missingById = gap.missing().stream()
				.collect(Collectors.toUnmodifiableMap(m -> m.skill().id(), Function.identity()));
		var ordered = new LinkedHashMap<Integer, MissingSkill>();
		gap.missing().stream()
				.sorted(learningOrder(gap))
				.forEach(m -> {
					graph.prerequisitesOf(m.skill().id()).stream()
							.filter(p -> missingById.containsKey(p.id()))
							.map(p -> missingById.get(p.id()))
							.forEach(p -> ordered.putIfAbsent(p.skill().id(), p));
					ordered.putIfAbsent(m.skill().id(), m);
				});

		var steps = new ArrayList<Step>();
		for (var missing : ordered.values()) {
			var skill = missing.skill();
			var buildsOn = graph.prerequisitesOf(skill.id()).stream()
					.filter(p -> ordered.containsKey(p.id()))
					.toList();
			var hours = hours(missing, graph);
			steps.add(new Step(steps.size() + 1, skill, missing.kind(), missing.reason(), buildsOn, hours, hours, 0, 0,
					focus(missing, graph), AdviceSource.RULES));
		}
		return new LearningPath(gap, hoursPerWeek, scheduled(steps, hoursPerWeek), Coaching.RULES);
	}

	/**
	 * The same path with Claude's advice for the steps it covers, by skill id, and the weeks set
	 * again from the new hours. Order and steps do not change: only the graph decides those.
	 */
	LearningPath advised(Map<Integer, Advice> advice, Coaching coaching) {
		var advised = steps.stream()
				.map(step -> advice.containsKey(step.skill().id()) ? step.advised(advice.get(step.skill().id())) : step)
				.toList();
		return new LearningPath(gap, hoursPerWeek, scheduled(advised, hoursPerWeek), coaching);
	}

	private static List<Step> scheduled(List<Step> steps, int hoursPerWeek) {
		var scheduled = new ArrayList<Step>();
		var hoursBefore = 0;
		for (var step : steps) {
			scheduled.add(step.scheduled(hoursBefore / hoursPerWeek + 1,
					Math.ceilDiv(hoursBefore + step.hours(), hoursPerWeek)));
			hoursBefore += step.hours();
		}
		return scheduled;
	}

	/** Goal skills in the goal's own order, then added skills, then lone prerequisites by name. */
	private static Comparator<MissingSkill> learningOrder(Gap gap) {
		var targetOrder = new LinkedHashMap<Integer, Integer>();
		gap.targets().skills().forEach(s -> targetOrder.putIfAbsent(s.id(), targetOrder.size()));
		return Comparator.comparing(MissingSkill::kind)
				.thenComparingInt(m -> targetOrder.getOrDefault(m.skill().id(), Integer.MAX_VALUE))
				.thenComparing(m -> m.skill().name(), String.CASE_INSENSITIVE_ORDER);
	}

	private static int hours(MissingSkill missing, SkillGraph graph) {
		var full = graph.parentOf(missing.skill().id()).isPresent() ? NEW_CHILD_HOURS : NEW_ROOT_HOURS;
		return switch (missing.reason()) {
			case NOT_IN_PROFILE -> full;
			case BEGINNER_ONLY -> full / 2;
		};
	}

	private static String focus(MissingSkill missing, SkillGraph graph) {
		var name = missing.skill().name();
		var action = switch (missing.reason()) {
			case NOT_IN_PROFILE -> graph.parentOf(missing.skill().id())
					.map(parent -> "Learn %s, building on %s.".formatted(name, parent.name()))
					.orElse("Learn %s from the basics.".formatted(name));
			case BEGINNER_ONLY -> "Take %s from beginner to intermediate.".formatted(name);
		};
		var why = switch (missing.kind()) {
			case TARGET -> " Your goal needs it.";
			case ADDED -> " You added it to your gap.";
			case PREREQUISITE -> " Later steps build on it.";
		};
		return action + why;
	}
}
