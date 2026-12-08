# Agent session logs

The Claude Code sessions that built skillpath, from 6 to 8 December 2026, one JSON object per
line. The agent configuration they ran under is [`CLAUDE.md`](../../CLAUDE.md) in the repository
root.

| File | What it covers |
|---|---|
| `session-1-…jsonl` | The main session: the five capabilities, the Claude agent, the web app, the review, the demo. It was compacted several times; each summary is an entry with `"summary": true`. |
| `session-2-…jsonl` | A two-message session. |
| `session-3-…jsonl` | An early session on the project setup. |

Each entry keeps only `type`, `timestamp`, `role`, `model` and `content`: the messages, the tool
calls with their inputs, and the tool results. Before publishing, these were removed or replaced:

- every other field the tool stores, including account, credential and session metadata;
- screenshots and other images, shown as `[screenshot removed]`;
- email addresses (`[email]`), names (`[name]`), the home folder (`~`), the repository folder
  (`<repo>`), drive letters (`<drive>`), temp folders (`<temp>`), and ids such as UUIDs and API
  request ids (`[id]`, `[request id]`).

The text itself, prompts and answers, is unchanged otherwise.
