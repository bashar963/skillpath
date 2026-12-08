// skillpath web app: one page over the REST API (/api/v1). No framework and no build step.
// Every value from the API is put on the page as text (textContent), never as HTML.

const API = 'api/v1';
const LEVELS = ['BEGINNER', 'INTERMEDIATE', 'ADVANCED', 'EXPERT'];
const SOURCE_LABELS = {
	LLM: 'Claude',
	ROLE_TEMPLATE: 'Rules: role template',
	KEYWORDS: 'Rules: keywords',
	STACK: 'Your stack',
	NONE: 'No match',
	RULES: 'Rules',
};

const state = {
	skills: [],
	skillsByName: new Map(),
	skillsById: new Map(),
	profileId: null,
	profile: null,
};

const main = document.getElementById('main');

// ---------------------------------------------------------------- helpers

class ApiError extends Error {
	constructor(status, message) {
		super(message);
		this.status = status;
	}
}

async function api(method, path, body) {
	const response = await fetch(`${API}${path}`, {
		method,
		headers: body === undefined ? {} : { 'Content-Type': 'application/json' },
		body: body === undefined ? undefined : JSON.stringify(body),
	});
	const text = await response.text();
	const data = text ? JSON.parse(text) : null;
	if (!response.ok) {
		throw new ApiError(response.status, data?.detail ?? data?.title ?? `HTTP ${response.status}`);
	}
	return data;
}

/** Creates an element; props starting with "on" are listeners, children are nodes or text. */
function el(tag, props = {}, ...children) {
	const node = document.createElement(tag);
	for (const [key, value] of Object.entries(props ?? {})) {
		if (value === null || value === undefined || value === false) continue;
		if (key.startsWith('on')) node.addEventListener(key.slice(2), value);
		else if (key === 'class') node.className = value;
		else if (key === 'value') continue;
		else node.setAttribute(key, value === true ? '' : value);
	}
	node.append(...children.flat(Infinity)
		.filter((child) => child !== null && child !== undefined && child !== false)
		.map((child) => (child instanceof Node ? child : document.createTextNode(String(child)))));
	if (props && 'value' in props && props.value !== undefined) node.value = props.value;
	return node;
}

function toast(message, isError = false) {
	const box = document.getElementById('toast');
	box.textContent = message;
	box.classList.toggle('error', isError);
	box.hidden = false;
	clearTimeout(toast.timer);
	toast.timer = setTimeout(() => { box.hidden = true; }, isError ? 7000 : 3500);
}

/**
 * Runs a change, reports it, and reloads the profile so every section shows the new state.
 * With {@code busy}, that card shows the thinking animation until the new state is in.
 */
async function act(change, message, busy) {
	document.body.classList.add('busy');
	const overlay = busy ? el('div', { class: 'busy-overlay' }, thinking(busy.steps)) : null;
	if (overlay) {
		busy.card.classList.add('card-busy');
		busy.card.append(overlay);
	}
	try {
		await change();
		if (message) toast(message);
		await openProfile(state.profileId, { refresh: true });
	} catch (error) {
		toast(error.message, true);
	} finally {
		document.body.classList.remove('busy');
		overlay?.remove();
		busy?.card.classList.remove('card-busy');
	}
}

/** What each wait is really doing, in order, for the thinking animation. */
const STEPS = {
	gap: ['Claude is reading your goal', 'Looking through the skill catalog', 'Picking what your goal needs',
		'Checking every pick against the skill graph'],
	path: ['Claude is coaching your path', 'Weighing the skills you already have', 'Estimating hours for each step',
		'Keeping every step after what it builds on'],
};

const SVG = 'http://www.w3.org/2000/svg';

function svg(tag, attributes = {}, ...children) {
	const node = document.createElementNS(SVG, tag);
	for (const [key, value] of Object.entries(attributes)) node.setAttribute(key, value);
	node.append(...children);
	return node;
}

/**
 * A learning path drawing itself: a gold line runs through five skill nodes that light up in
 * turn, while the caption walks through {@code steps} and a counter shows the seconds waited.
 */
function thinking(steps) {
	const points = [[16, 44], [68, 20], [120, 38], [172, 14], [224, 30]];
	const d = `M ${points.map(([x, y]) => `${x} ${y}`).join(' L ')}`;
	const drawing = svg('svg', { class: 'thinking-path', viewBox: '0 0 240 58', 'aria-hidden': 'true' },
		svg('path', { class: 'track', d, pathLength: 100 }),
		svg('path', { class: 'trace', d, pathLength: 100 }),
		...points.map(([x, y], i) => svg('circle', { class: 'node', cx: x, cy: y, r: 6, style: `--i:${i}` })),
		svg('circle', { class: 'spark', r: 4 },
			svg('animateMotion', { dur: '2.4s', repeatCount: 'indefinite', path: d, keyPoints: '0;1;1',
				keyTimes: '0;0.8;1', calcMode: 'linear' })));
	const caption = el('span', { class: 'thinking-caption' }, steps[0]);
	const seconds = el('span', { class: 'thinking-seconds' });
	const box = el('div', { class: 'thinking', role: 'status' }, drawing, el('p', {}, caption, seconds));

	const started = Date.now();
	let step = 0;
	const timer = setInterval(() => {
		if (!box.isConnected) {
			clearInterval(timer);
			return;
		}
		const waited = Math.floor((Date.now() - started) / 1000);
		seconds.textContent = waited >= 2 ? ` · ${waited} s` : '';
		if (waited > 0 && waited % 3 === 0 && step < steps.length - 1 && waited / 3 > step) {
			step += 1;
			caption.classList.remove('enter');
			void caption.offsetWidth; // restart the fade-in
			caption.textContent = steps[step];
			caption.classList.add('enter');
		}
	}, 250);
	return box;
}

function badge(source) {
	const claude = source === 'LLM';
	return el('span', { class: `badge ${claude ? 'badge-claude' : 'badge-rules'}`,
		title: claude ? 'Claude answered this part' : 'The built-in rules answered this part' },
		SOURCE_LABELS[source] ?? source);
}

/** A quiet placeholder for a section that waits on another one. */
function waiting(text) {
	return el('p', { class: 'small muted' }, text);
}

function card(number, title, ...content) {
	return el('section', { class: 'card' },
		el('div', { class: 'card-head' }, el('span', { class: 'step-no' }, number), el('h2', {}, title)),
		...content);
}

function levelLabel(level) {
	return level.charAt(0) + level.slice(1).toLowerCase();
}

function skillByName(name) {
	return state.skillsByName.get(name.trim().toLowerCase());
}

function goalText(goal) {
	switch (goal.type) {
		case 'role': return goal.title;
		case 'project': return goal.description;
		case 'stack': return `${state.skillsById.get(goal.skillId)?.name ?? `skill ${goal.skillId}`} stack`;
		default: return '';
	}
}

function plural(count, word) {
	return `${count} ${word}${count === 1 ? '' : 's'}`;
}

function hoursPerWeek() {
	return Number(localStorage.getItem(`skillpath.hours.${state.profileId}`)) || 10;
}

function date(iso) {
	return new Date(iso).toLocaleDateString('en', { day: 'numeric', month: 'short', year: 'numeric' });
}

/** A skill name field with catalog suggestions. */
function skillInput(placeholder, name = 'skill') {
	return el('input', { type: 'text', name, list: 'skill-names', placeholder, autocomplete: 'off', required: true });
}

function levelSelect(value = 'INTERMEDIATE', props = {}) {
	return el('select', { ...props, value }, LEVELS.map((level) => el('option', { value: level }, levelLabel(level))));
}

/** Builds the goal JSON from a type and the text typed for it; throws if the stack skill is unknown. */
function goalFrom(type, text) {
	const value = text.trim();
	switch (type) {
		case 'role': return { type, title: value };
		case 'project': return { type, description: value };
		case 'stack': {
			const skill = skillByName(value);
			if (!skill) throw new Error(`"${value}" is not a skill in the catalog. Pick one from the list.`);
			return { type, skillId: skill.id };
		}
		default: throw new Error(`Unknown goal type ${type}`);
	}
}

function goalFields(goal) {
	const type = el('select', { name: 'goalType', value: goal?.type ?? 'role' },
		el('option', { value: 'role' }, 'A role'),
		el('option', { value: 'project' }, 'A project'),
		el('option', { value: 'stack' }, 'A stack'));
	const text = el('input', { type: 'text', name: 'goalText', required: true, maxlength: 500,
		value: goal ? (goal.type === 'stack' ? state.skillsById.get(goal.skillId)?.name ?? '' : goalText(goal)) : '' });
	const hints = {
		role: ['e.g. Backend developer', null],
		project: ['e.g. A mobile app that tracks running routes', null],
		stack: ['e.g. Spring Boot', 'skill-names'],
	};
	const update = () => {
		const [placeholder, list] = hints[type.value];
		text.placeholder = placeholder;
		if (list) text.setAttribute('list', list); else text.removeAttribute('list');
	};
	type.addEventListener('change', update);
	update();
	return { type, text };
}

// ---------------------------------------------------------------- sidebar

async function loadProfiles() {
	const list = document.getElementById('profiles');
	try {
		const page = await api('GET', '/profiles?size=100&sort=name');
		list.replaceChildren(...(page.content.length === 0
			? [el('li', { class: 'empty' }, 'No profiles yet.')]
			: page.content.map((profile) => el('li', {},
				el('a', { href: `#profile/${profile.id}`, 'aria-current': profile.id === state.profileId ? 'page' : null },
					el('span', { class: 'name' }, profile.name),
					el('span', { class: 'muted' }, goalText(profile.goal)))))));
	} catch (error) {
		list.replaceChildren(el('li', { class: 'empty' }, error.message));
	}
}

// ---------------------------------------------------------------- pages

function showWelcome() {
	state.profileId = null;
	main.replaceChildren(
		el('section', { class: 'hero' },
			el('h1', {}, 'Learn your way into a new stack'),
			el('p', {}, 'Tell skillpath what you know and where you want to go. It works out which skills you are missing, '
				+ 'orders them so every skill comes after the ones it builds on, and tracks your progress as your goal changes. '
				+ 'Claude reads your goal and coaches each step; when it cannot, the built-in rules answer and say why.'),
			el('div', {}, el('a', { class: 'btn btn-accent', href: '#new' }, 'Create a profile'))),
		el('div', { class: 'how' },
			...[
				['1', 'Profile', 'The skills you have, how well, and a goal: a role, a project or a stack.'],
				['2', 'Gap', 'The skills the goal needs that you lack, with the skills they build on.'],
				['3', 'Path', 'Those skills in learning order, with hours and weeks at your pace.'],
				['4', 'Progress', 'Mark steps done and see what changes when the path changes.'],
			].map(([number, title, text]) => el('div', { class: 'card' },
				el('h3', {}, el('span', { class: 'tag tag-gold' }, number), title),
				el('p', { class: 'small muted' }, text)))));
	loadProfiles();
}

function showNewProfile() {
	state.profileId = null;
	loadProfiles();
	const { type, text } = goalFields(null);
	const skills = [];
	const skillRows = el('ul', { class: 'chips' });
	const skillName = skillInput('Add a skill you have, e.g. Kotlin', 'newSkill');
	skillName.required = false;
	const level = levelSelect('ADVANCED');
	const years = el('input', { type: 'number', min: 0, max: 60, value: 2, 'aria-label': 'Years' });

	const renderSkills = () => skillRows.replaceChildren(...skills.map((skill, index) =>
		el('li', { class: 'chip' }, `${skill.name} · ${levelLabel(skill.level)} · ${plural(skill.years, 'year')}`,
			el('button', { type: 'button', class: 'btn-icon', 'aria-label': `Remove ${skill.name}`,
				onclick: () => { skills.splice(index, 1); renderSkills(); } }, '×'))));

	/** Adds the typed skill to the list; false if it is not in the catalog. */
	const addSkill = () => {
		const skill = skillByName(skillName.value);
		if (!skill) {
			toast(`"${skillName.value}" is not a skill in the catalog. Pick one from the list.`, true);
			return false;
		}
		if (!skills.some((s) => s.skillId === skill.id)) {
			skills.push({ skillId: skill.id, name: skill.name, level: level.value, years: Number(years.value) });
			renderSkills();
		}
		skillName.value = '';
		skillName.focus();
		return true;
	};

	const form = el('form', { class: 'card', novalidate: false,
		onsubmit: async (event) => {
			event.preventDefault();
			// A skill typed but not yet added with "Add" is meant to be part of the profile.
			if (skillName.value.trim() && !addSkill()) return;
			const data = new FormData(form);
			try {
				const profile = await api('POST', '/profiles', {
					name: data.get('name'),
					yearsOfExperience: Number(data.get('years')),
					skills: skills.map(({ skillId, level: lvl, years: yrs }) => ({ skillId, level: lvl, years: yrs })),
					goal: goalFrom(type.value, text.value),
				});
				toast(`Profile for ${profile.name} created`);
				location.hash = `profile/${profile.id}`;
			} catch (error) {
				toast(error.message, true);
			}
		} },
		el('div', { class: 'form-grid' },
			el('label', { class: 'field' }, el('span', {}, 'Name'),
				el('input', { type: 'text', name: 'name', required: true, maxlength: 100, placeholder: 'e.g. Sam' })),
			el('label', { class: 'field' }, el('span', {}, 'Years of experience'),
				el('input', { type: 'number', name: 'years', min: 0, max: 60, value: 3, required: true }))),
		el('div', { class: 'section' },
			el('h3', {}, 'Skills you have'),
			el('div', { class: 'inline-form' }, skillName, level, years,
				el('button', { type: 'button', class: 'btn btn-secondary', onclick: addSkill }, 'Add')),
			skillRows),
		el('div', { class: 'section' },
			el('h3', {}, 'Your goal'),
			el('div', { class: 'inline-form' }, type, text)),
		el('div', {}, el('button', { type: 'submit', class: 'btn btn-primary' }, 'Create profile')));

	skillName.addEventListener('keydown', (event) => {
		if (event.key === 'Enter') { event.preventDefault(); addSkill(); }
	});
	main.replaceChildren(
		el('div', { class: 'page-head' }, el('h1', {}, 'New profile'),
			el('p', {}, 'Skills come from the catalog; start typing to see suggestions.')),
		form);
	form.querySelector('input').focus();
}

/**
 * Shows a profile and its gap, path and progress. A first visit shows each section as it loads,
 * since Claude can take a while; a refresh after a change keeps the page as it is and swaps
 * everything at once, so nothing jumps under the user's pointer.
 */
async function openProfile(id, { refresh = false } = {}) {
	state.profileId = id;
	loadProfiles();

	let profile;
	try {
		profile = await api('GET', `/profiles/${id}`);
	} catch (error) {
		main.replaceChildren(el('div', { class: 'alert alert-error' }, error.message));
		return;
	}
	state.profile = profile;
	const head = el('div', { class: 'page-head' }, el('h1', {}, profile.name),
		el('p', {}, `${plural(profile.yearsOfExperience, 'year')} of experience · Goal: ${goalText(profile.goal)}`));

	if (refresh) {
		const sections = await loadSections(id);
		if (state.profileId === id) main.replaceChildren(head, profileCard(profile), ...sections);
		return;
	}
	const gapCard = card(2, 'Gap', thinking(STEPS.gap));
	const pathCard = card(3, 'Path', waiting('Waiting for the gap'));
	main.replaceChildren(head, profileCard(profile), gapCard, pathCard, card(4, 'Progress', waiting('Waiting for the path')));
	const sections = await loadSections(id, (gap) => {
		gapCard.replaceWith(gap);
		pathCard.replaceChildren(pathCard.firstChild, thinking(STEPS.path));
	});
	if (state.profileId === id) main.replaceChildren(head, main.children[1], ...sections);
}

/**
 * Loads the gap, the path and the progress, one after the other: the path needs the gap, so
 * loading them together would ask Claude the same question twice. Returns the three sections.
 */
async function loadSections(id, gapShown = () => {}) {
	const failed = (number, title, error) => card(number, title, el('div', { class: 'alert alert-error' }, error.message));
	const skipped = (number, title) => card(number, title, el('p', { class: 'small muted' }, 'Not shown: an earlier section failed.'));

	let gap;
	try {
		gap = gapView(await api('GET', `/profiles/${id}/gap`));
	} catch (error) {
		return [failed(2, 'Gap', error), skipped(3, 'Path'), skipped(4, 'Progress')];
	}
	gapShown(gap);
	let path;
	try {
		path = await api('GET', `/profiles/${id}/path?hoursPerWeek=${hoursPerWeek()}`);
	} catch (error) {
		return [gap, failed(3, 'Path', error), skipped(4, 'Progress')];
	}
	let progress = null;
	try {
		progress = await api('GET', `/profiles/${id}/progress`);
	} catch (error) {
		if (!(error instanceof ApiError && error.status === 404)) {
			return [gap, pathView(path, new Set(), undefined), failed(4, 'Progress', error)];
		}
	}
	const done = new Set(progress?.done.map((d) => d.skill.id) ?? []);
	return [gap, pathView(path, done, progress?.remaining[0]?.skill.id), progressView(progress)];
}

// ---------------------------------------------------------------- 1. profile

function profileCard(profile) {
	const id = profile.id;
	const rows = profile.skills.map((skill) => {
		const years = el('input', { type: 'number', min: 0, max: 60, value: skill.years, 'aria-label': `Years of ${skill.name}` });
		const level = levelSelect(skill.level, { 'aria-label': `Level of ${skill.name}` });
		const save = () => act(() => api('PUT', `/profiles/${id}/skills/${skill.skillId}`,
			{ level: level.value, years: Number(years.value) }), `${skill.name} updated`);
		level.addEventListener('change', save);
		years.addEventListener('change', save);
		return el('tr', {},
			el('td', {}, skill.name), el('td', {}, level), el('td', {}, years),
			el('td', {}, el('button', { type: 'button', class: 'btn-icon', 'aria-label': `Remove ${skill.name}`,
				onclick: () => act(() => api('DELETE', `/profiles/${id}/skills/${skill.skillId}`), `${skill.name} removed`) }, '×')));
	});

	const newSkill = skillInput('Add a skill, e.g. Java');
	const newLevel = levelSelect('BEGINNER');
	const newYears = el('input', { type: 'number', min: 0, max: 60, value: 1, 'aria-label': 'Years' });
	const addForm = el('form', { class: 'inline-form',
		onsubmit: (event) => {
			event.preventDefault();
			const skill = skillByName(newSkill.value);
			if (!skill) {
				toast(`"${newSkill.value}" is not a skill in the catalog. Pick one from the list.`, true);
				return;
			}
			act(() => api('PUT', `/profiles/${id}/skills/${skill.id}`, { level: newLevel.value, years: Number(newYears.value) }),
				`${skill.name} added`);
		} }, newSkill, newLevel, newYears, el('button', { type: 'submit', class: 'btn btn-secondary' }, 'Add skill'));

	const { type, text } = goalFields(profile.goal);
	const goalForm = el('form', { class: 'inline-form',
		onsubmit: (event) => {
			event.preventDefault();
			let goal;
			try {
				goal = goalFrom(type.value, text.value);
			} catch (error) {
				toast(error.message, true);
				return;
			}
			act(() => api('PUT', `/profiles/${id}/goal`, goal), 'Goal changed');
		} }, type, text, el('button', { type: 'submit', class: 'btn btn-primary' }, 'Change goal'));

	return card(1, 'You',
		el('div', { class: 'section' },
			el('h3', {}, 'Skills'),
			profile.skills.length === 0
				? el('p', { class: 'small muted' }, 'No skills yet: every skill the goal needs will be in the gap.')
				: el('table', {},
					el('thead', {}, el('tr', {}, el('th', {}, 'Skill'), el('th', {}, 'Level'), el('th', {}, 'Years'),
						el('th', {}))),
					el('tbody', {}, rows)),
			addForm),
		el('div', { class: 'section' }, el('h3', {}, 'Goal'), goalForm));
}

// ---------------------------------------------------------------- 2. gap

function gapView(gap) {
	const id = gap.profileId;
	const covered = new Set(gap.covered.map((c) => c.id));
	const claudeCanRead = gap.goal.type !== 'stack';
	const fellBack = gap.targets.explanation.startsWith('Claude was not used')
		|| gap.targets.explanation.startsWith('Claude found no');
	const hasChanges = gap.removed.length > 0 || gap.missing.some((m) => m.kind === 'ADDED');

	const addInput = skillInput('Add a skill to the gap, e.g. Kubernetes');
	const addForm = el('form', { class: 'inline-form',
		onsubmit: (event) => {
			event.preventDefault();
			const skill = skillByName(addInput.value);
			if (!skill) {
				toast(`"${addInput.value}" is not a skill in the catalog. Pick one from the list.`, true);
				return;
			}
			act(() => api('PUT', `/profiles/${id}/gap/skills/${skill.id}`), `${skill.name} added to the gap`);
		} }, addInput, el('button', { type: 'submit', class: 'btn btn-secondary' }, 'Add'));

	const kindTag = (missing) => {
		if (missing.kind === 'PREREQUISITE') return el('span', { class: 'tag', title: 'A goal skill builds on it' }, 'prerequisite');
		if (missing.kind === 'ADDED') return el('span', { class: 'tag tag-gold', title: 'You added it' }, 'added');
		return null;
	};

	return el('section', { class: 'card' },
		el('div', { class: 'card-head' },
			el('span', { class: 'step-no' }, 2), el('h2', {}, 'Gap'), badge(gap.targets.source),
			el('div', { class: 'actions' },
				hasChanges ? el('button', { type: 'button', class: 'btn btn-secondary btn-small',
					onclick: () => act(() => api('DELETE', `/profiles/${id}/gap/adjustments`), 'Your changes to the gap were undone') },
				'Undo my changes') : null,
				claudeCanRead ? el('button', { type: 'button', class: 'btn btn-accent btn-small',
					title: 'Forget how Claude read the goal and ask again',
					onclick: (event) => act(() => api('DELETE', `/profiles/${id}/gap/interpretation`), 'Claude read the goal again',
						{ card: event.currentTarget.closest('.card'), steps: STEPS.gap }) },
				'Ask Claude again') : null)),
		el('p', { class: fellBack ? 'alert alert-info' : 'small muted' }, gap.targets.explanation),
		el('div', { class: 'section' },
			el('h3', {}, 'What your goal needs'),
			gap.targets.skills.length === 0
				? el('p', { class: 'small muted' }, 'No skills matched the goal. Try a clearer goal, or add skills to the gap below.')
				: el('ul', { class: 'targets' }, gap.targets.skills.map((skill) => el('li', { class: `target ${covered.has(skill.id) ? 'covered' : ''}` },
					el('span', { class: 'mark', 'aria-hidden': 'true' }, covered.has(skill.id) ? '✓' : '○'),
					el('span', {}, el('span', { class: 'name' }, skill.name), covered.has(skill.id) ? el('span', { class: 'muted' }, ' · you have it') : null),
					el('span', { class: 'reason' }, skill.reason))))),
		el('div', { class: 'section' },
			el('h3', {}, `Missing (${gap.missing.length})`),
			gap.missing.length === 0
				? el('p', { class: 'alert alert-success' }, 'Nothing is missing: you have every skill this goal needs.')
				: el('ul', { class: 'chips' }, gap.missing.map((missing) => el('li', { class: 'chip' },
					missing.name, kindTag(missing),
					missing.reason === 'BEGINNER_ONLY' ? el('span', { class: 'tag', title: 'You are a beginner' }, 'beginner') : null,
					el('button', { type: 'button', class: 'btn-icon', 'aria-label': `Take ${missing.name} out of the gap`,
						title: 'Take it out of the gap',
						onclick: () => act(() => api('DELETE', `/profiles/${id}/gap/skills/${missing.id}`), `${missing.name} taken out of the gap`) }, '×')))),
			gap.removed.length === 0 ? null : el('ul', { class: 'chips' }, gap.removed.map((skill) => el('li', { class: 'chip' },
				el('span', { class: 'chip-removed' }, skill.name),
				el('button', { type: 'button', class: 'btn btn-secondary btn-small',
					onclick: () => act(() => api('PUT', `/profiles/${id}/gap/skills/${skill.id}`), `${skill.name} is back in the gap`) }, 'Put back')))),
			addForm));
}

// ---------------------------------------------------------------- 3. path

function pathView(path, done, nextSkillId) {
	const id = path.profileId;
	const hours = el('input', { type: 'number', min: 1, max: 60, value: path.hoursPerWeek, 'aria-label': 'Hours per week',
		onchange: () => {
			const value = Math.min(60, Math.max(1, Number(hours.value) || 10));
			localStorage.setItem(`skillpath.hours.${id}`, value);
			act(async () => {});
		} });
	const weeks = Math.max(path.weeks, 1);

	const step = (s) => {
		const isDone = done.has(s.skill.id);
		const advised = s.advisedBy === 'LLM';
		return el('li', { class: `step ${isDone ? 'done' : ''} ${s.skill.id === nextSkillId ? 'next' : ''}` },
			el('span', { class: 'step-no' }, isDone ? '✓' : s.number),
			el('div', { class: 'step-title' }, el('span', {}, s.skill.name),
				s.kind === 'PREREQUISITE' ? el('span', { class: 'tag' }, 'prerequisite') : null,
				s.kind === 'ADDED' ? el('span', { class: 'tag tag-gold' }, 'added') : null,
				s.skill.id === nextSkillId ? el('span', { class: 'tag tag-gold' }, 'next') : null),
			el('div', { class: 'step-side' },
				badge(s.advisedBy),
				isDone
					? el('button', { type: 'button', class: 'btn btn-secondary btn-small',
						onclick: () => act(() => api('DELETE', `/profiles/${id}/progress/steps/${s.skill.id}`), `${s.skill.name} is not done after all`) }, 'Undo')
					: el('button', { type: 'button', class: 'btn btn-primary btn-small',
						onclick: () => act(() => api('PUT', `/profiles/${id}/progress/steps/${s.skill.id}`), `${s.skill.name} done`) }, 'Mark done')),
			el('div', { class: 'step-meta' },
				s.startWeek === s.endWeek ? `Week ${s.startWeek}` : `Weeks ${s.startWeek} to ${s.endWeek}`, ' · ',
				el('span', { class: 'hours' }, `${s.hours} h`),
				s.hours !== s.ruleHours ? el('span', {}, ' (rule: ', el('s', {}, `${s.ruleHours} h`), ')') : null,
				s.buildsOn.length ? ` · builds on ${s.buildsOn.map((b) => b.name).join(' and ')}` : null),
			el('p', { class: 'step-focus' }, s.focus),
			el('div', { class: 'step-bar', 'aria-hidden': 'true' },
				el('span', { class: advised ? 'claude' : '',
					style: `left:${((s.startWeek - 1) / weeks) * 100}%;width:${((s.endWeek - s.startWeek + 1) / weeks) * 100}%` })));
	};

	return el('section', { class: 'card' },
		el('div', { class: 'card-head' },
			el('span', { class: 'step-no' }, 3), el('h2', {}, 'Path'), badge(path.coaching.source),
			el('div', { class: 'actions' },
				path.steps.length ? el('button', { type: 'button', class: 'btn btn-accent btn-small',
					title: "Forget Claude's advice for the steps and ask again",
					onclick: (event) => act(() => api('DELETE', `/profiles/${id}/path/advice?hoursPerWeek=${path.hoursPerWeek}`), 'Claude coached the path again',
						{ card: event.currentTarget.closest('.card'), steps: STEPS.path }) },
				'Ask Claude again') : null,
				path.steps.length ? el('button', { type: 'button', class: 'btn btn-primary btn-small',
					title: 'Measure progress against this path from now on',
					onclick: () => act(() => api('PUT', `/profiles/${id}/progress/plan?hoursPerWeek=${path.hoursPerWeek}`), 'You are following this path') },
				'Follow this path') : null)),
		el('div', { class: 'path-summary' },
			el('p', { class: 'lead' }, path.summary),
			el('label', { class: 'inline-form small' }, hours, 'hours a week')),
		el('p', { class: path.coaching.source === 'LLM' ? 'small muted' : 'alert alert-info' }, path.coaching.note),
		path.steps.length === 0
			? el('p', { class: 'alert alert-success' }, 'No steps: nothing is missing for this goal.')
			: el('ol', { class: 'timeline' }, path.steps.map(step)));
}

// ---------------------------------------------------------------- 4. progress

function progressView(progress) {
	if (!progress) {
		return card(4, 'Progress',
			el('p', { class: 'small muted' }, 'You are not following a path yet. Choose "Follow this path" above, or mark a step done, '
				+ 'and skillpath will measure your progress and tell you when the path changes.'));
	}
	const id = progress.profileId;
	const next = progress.remaining[0];
	return el('section', { class: 'card' },
		el('div', { class: 'card-head' },
			el('span', { class: 'step-no' }, 4), el('h2', {}, 'Progress'),
			progress.changes.length ? el('div', { class: 'actions' },
				el('button', { type: 'button', class: 'btn btn-primary btn-small',
					title: 'Accept the current path; changes are measured from now on',
					onclick: () => act(() => api('PUT', `/profiles/${id}/progress/plan?hoursPerWeek=${progress.hoursPerWeek}`), 'You are following the new path') },
				'Follow the new path')) : null),
		el('p', { class: 'lead' }, progress.summary),
		el('div', { class: 'meter', role: 'progressbar', 'aria-valuenow': progress.percentDone, 'aria-valuemin': 0, 'aria-valuemax': 100,
			'aria-label': 'Hours done' }, el('span', { style: `width:${progress.percentDone}%` })),
		el('div', { class: 'stats' },
			el('div', { class: 'stat' }, el('strong', {}, `${progress.percentDone}%`), el('span', {}, 'of the hours')),
			el('div', { class: 'stat' }, el('strong', {}, progress.stepsDone), el('span', {}, 'steps done')),
			el('div', { class: 'stat' }, el('strong', {}, progress.stepsLeft), el('span', {}, 'steps left')),
			el('div', { class: 'stat' }, el('strong', {}, date(progress.planAcceptedAt)), el('span', {}, 'following since'))),
		next ? el('div', { class: 'alert alert-success' },
			el('strong', {}, `Next: ${next.skill.name}`), ` · ${next.startWeek === next.endWeek ? `week ${next.startWeek}` : `weeks ${next.startWeek} to ${next.endWeek}`}, ${next.hours} h. `,
			next.focus) : null,
		progress.done.length ? el('div', { class: 'section' },
			el('h3', {}, 'Done'),
			el('ul', { class: 'done-list' }, progress.done.map((d) => el('li', {},
				el('span', {}, `${d.skill.name}, ${d.hours} h, ${date(d.completedAt)}`),
				el('button', { type: 'button', class: 'btn btn-secondary btn-small',
					onclick: () => act(() => api('DELETE', `/profiles/${id}/progress/steps/${d.skill.id}`), `${d.skill.name} is not done after all`) }, 'Undo'))))) : null,
		progress.changes.length ? el('div', { class: 'section' },
			el('h3', {}, 'What changed since you started following the path'),
			el('ul', { class: 'changes' }, progress.changes.map((c) => el('li', { class: 'alert alert-info' }, c.message)))) : null);
}

// ---------------------------------------------------------------- start

async function route() {
	const hash = location.hash.slice(1);
	const profile = /^profile\/(\d+)$/.exec(hash);
	if (profile) await openProfile(Number(profile[1]));
	else if (hash === 'new') showNewProfile();
	else showWelcome();
	main.focus({ preventScroll: true });
}

async function start() {
	try {
		state.skills = await api('GET', '/skills');
	} catch (error) {
		toast(`Could not load the skill catalog: ${error.message}`, true);
	}
	for (const skill of state.skills) {
		state.skillsByName.set(skill.name.toLowerCase(), skill);
		state.skillsById.set(skill.id, skill);
	}
	document.getElementById('skill-names').replaceChildren(...state.skills.map((skill) => el('option', { value: skill.name })));
	window.addEventListener('hashchange', route);
	await route();
}

start();
