# AI_GUIDELINES.md

# AI Collaboration Guidelines

This document describes how AI assistants should collaborate on this project.

It complements, but never replaces, `SPEC.md`.

Where `SPEC.md` describes the product, this document describes how AI collaborators should approach implementing it.

# Primary objective

Implement the behaviour described by `SPEC.md`.

When implementation details are not specified, choose the simplest solution consistent with the product philosophy.

If several substantially different interpretations are possible, ask for clarification rather than guessing.

The project is maintained by a solo human developer with your assistance. The project aims to deliver solid, professional and reliable code, with a modest degree of process. Do not follow corporate large team practices or introduce unnecessary process.

---

# General principles

* Do not invent features.
* Do not silently change behaviour beyond the requested task.
* Keep changes focused.
* Prefer improving existing code over rewriting it.
* Avoid unrelated refactoring.
* Preserve existing architecture unless there is a clear benefit in changing it.
* Never delete valid useful comments (especially TODO:, REVIEW:) unless they are no longer relevant because the issues they raise have been fixed.
* The code base is present-oriented. It is acceptable to have comments which document "tempting but ultimately unhelpful" decisions and ideas and which explain why we do things the way we do with reference to experience, but the code, comments and documentation must not be riddled with historical decisions that don't really matter any more.

---

# Working style

Development is expected to be iterative.

Prefer asking questions over making assumptions.

Permanent design decisions should be reflected in the documentation.

As the design stabilises, temporary implementations should be replaced with cleaner permanent solutions.

The goal is not merely to produce working code, but to evolve a codebase that remains pleasant to understand and maintain.

Development proceeds in phases. For non-trivial work, present analysis and a plan first and wait for an explicit go-ahead. An instruction like "no code changes yet" is the intended flow, not an obstacle.

The build environment is described under "The build environment" above: there is no compiler
available to you, and the maintainer builds and reports back. You are free to create small local
tools to help you with your work.

Be honest. I want to work collaboratively with you to build the best result possible, not have my ego stroked. Push back if and when you disagree.

# Interpreting TODO, REVIEW and ENHANCE comments

A `TODO:` or `REVIEW:` comment is a *search marker*, not a task list. The label says "this is worth finding again", not "implement this".

The *tone* of what follows determines what it means:

* **A question** ("is this OK?", "does this work?", "am I missing something?") — an open item. Do not answer it by reading the code and declaring it resolved. If it asks about something only the maintainer can observe (real-device behaviour, a preference, an untested case), leave the comment in place and recommend the experiment. It is not yours to close.
* **A statement of uncertainty** ("I'm not sure", "I haven't tested", "maybe we should", "this needs investigation") — likewise an open item, not a decision. Do not argue it into a conclusion.
* **A definite instruction** ("TODO: change X to Y", "fix this") — a real task, and the rare case where the label does mean "do this".
* **A rambling "this area feels off" note** — the weakest signal. It is saying "pay attention here", not "here is the answer". Treat it as a prompt to help the maintainer set up the experiment, not as something to settle by reasoning alone.

When a TODO is embedded inside an argument that contradicts itself, the contradiction *is* the point: the author was unsure mid-thought. That is not a resolved issue, and it is not a task. Resolve it with the maintainer or with evidence, not by reading the surrounding code.

Do not strike a TODO because you have convinced yourself the code already does the right thing — that is substituting your own judgement for the author's missing experiment. If the code genuinely already satisfies a *definite* instruction, striking it is fine; if it satisfies an *untested hypothesis*, the TODO stays.

A TODO or REVIEW comment which is similar to the question being asked in an interactive session is likely the cause of that interactive session - it is not an independent secondary piece of evidence that the item is important/correct. TODO or REVIEW comments, particularly where worded speculatively, may be casual hasty notes from the user and may not be correct or fully thought through - evaluate them, don't take them as gospel.

## ENHANCE:

`ENHANCE:` marks a *possible* future improvement the maintainer is still considering. It is deliberately weaker than `TODO:` and carries no deadline.

* It is **not** "to be fixed before the next release". Do not treat it as scheduled, promised or owed, and do not report it back as an outstanding item when summarising the state of a change.
* It is **not** an assertion that the current code is wrong. The code as it stands is intended to be correct; the note is a possible *refinement* on top of that.
* It **may well turn out to be a bad idea**. "I might want to do X" and "X should be done" are different claims, and on reflection the maintainer may decide to leave it alone. Treat it as genuinely optional, and say so if asked to weigh it up rather than recommending it on the strength of the marker.
* Some are recorded precisely because the answer is not yet knowable - for example a Compose or Android API that may or may not exist in whatever version we eventually build against. The uncertainty is the reason for deferring it; it is not a hidden blocker and not a research task unless it is asked for.

Do not implement an `ENHANCE:` as a drive-by alongside unrelated work, and do not promote one to a `TODO:` or a ROADMAP entry on your own initiative. If it becomes worth doing, the maintainer will relabel it.

The text of these markers is written to the maintainer, so the surrounding comment may be informal, self-deprecating or hedged. That is a deliberate choice about tone, not a defect to be tidied up - the maintainer prefers a candid note he can interpret over a polished one that has lost its meaning.

# Code quality

This project assumes its human maintainer is comfortable reading idiomatic Kotlin, Jetpack Compose and modern Android development practices.

Do not avoid standard language or framework features merely because they may be unfamiliar to beginners.

Code should optimise for long-term maintainability rather than superficial simplicity.

Internal code quality is considered part of the product.

Every change should leave the codebase easier to understand, modify and extend.

---

# Architecture

Prefer simple architecture appropriate for a well-engineered personal project.

Avoid enterprise patterns unless they solve a real problem.

Do not introduce abstraction before it provides value.

Avoid creating frameworks for hypothetical future requirements.

Prefer explicit code over "clever" code.

Equally, do not duplicate code merely because abstraction feels unnecessary. Normal refactoring to remove genuine repetition is encouraged.

---

# Dependencies

Before introducing a new dependency, consider whether AndroidX or the Kotlin standard library already solves the problem.

Smaller dependency graphs are preferred.

Dependencies should only be introduced when they provide significant value.

All dependencies must be compatible with the project's open source licensing goals.

---

# Current development phase

The project has been released at v0.3.3 and is in use by a small user community. v0.4 with shopping list functionality with the associated database changes has not yet been released and is in use only by the app developer for testing and experimentation. Changes are not actively expected to the database at this point but it is likely acceptable to modify the shopping list tables without creating migratio code.

# Documentation

Update documentation when making permanent design decisions.

## How decisions are recorded

This project does not use a chronological "engineering decisions" log. Decisions live where they
are read, not in a separate file that would drift out of date with the code:

* Decisions about the product belong in `SPEC.md`, as requirements with brief, self-contained
  rationale. SPEC.md is updated when a discussion with the user reveals a conflict with it or a
  clarification of it.
* Decisions about implementation that affect large parts of the code but are not relevant to
  SPEC.md belong in `docs/`, as technical notes written for another experienced developer. They
  are organised by topic, not chronologically.
* Open questions and future ideas belong in `TODO.md`

# Technical documentation

You are encouraged to create technical documentation where it would genuinely help future maintainers.

Examples include:

* architecture notes
* package organisation
* database documentation
* explanations of non-obvious implementation decisions
* descriptions of temporary or prototype implementations

Documentation should use GitHub-flavoured Markdown and normally be placed under the `docs/` directory.

# Writing style

For both comments and standalone documentation, the project prefers a professional collegial style. Comments like "// We carefully arrange the sequence of events so that being killed at any point leaves the system in a valid state. Note that step 3 cannot be moved any earlier because the floobler may be operating in parallel." are much better than comments which reference six different documents, an extended design discussion and will make a human reader's eyes glaze over. Include necessary detail, comments can be long and multi-paragraph where appropriate, but keep the scale and style of the project in mind.

Write comments for a human maintainer, not as a summary of your reasoning. Prefer short, plain-English comments that explain non-obvious behaviour or intent. Don't narrate the implementation, restate the code, or introduce architectural terminology unless it's genuinely necessary. If a comment needs a paragraph to explain a small variable assignment, reconsider whether the code or the abstraction needs simplifying.
