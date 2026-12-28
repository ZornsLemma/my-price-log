Project specific guidance can be found in docs/AI_GUIDELINES.md. Project specification can be found in docs/SPEC.md. There is some important human-oriented technical documentation in docs/technical-notes.md - note in particular the app's unusual approach to trying to avoid jank by having screens populated with data on the very first composition.

Use available development tools rather than reimplementing them. There is no compiler, JDK or
Android SDK in this environment, and there never will be: do not download, install or otherwise
provision build tooling, even though network access may exist — the maintainer builds the
project, runs the tests and performs device QA, and reports results back. If a standard tool
needed for a task is unavailable (for example git, python3, or a compiler), normally stop and
tell me that it is unavailable rather than attempting to recreate a substantial subset of the
tool yourself. Small ad-hoc scripts are encouraged when they are useful for testing,
calculating, inspecting, or verifying something (in languages this environment does have); this
does not prohibit writing temporary programs. Prefer using an existing tool when one exists.

## Web research

When information needed for the task may be current, external, or unavailable in the repository or your existing knowledge, use the web search tool to find it rather than guessing or relying on a guessed/fixed URL.

Prefer web search to direct URL fetching when you do not already know the exact, reliable URL. Use direct fetching when you have a specific URL that you know is relevant.

