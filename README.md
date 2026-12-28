# My Price Log

An Android app to track and compare prices offline. Please see the [user manual](https://zornslemma.github.io/my-price-log-docs/) for an overview of the app and how to use it.

## AI use in development

Up to and including version 0.3.4, the code was hand-written, although based in part on discussions with free web-based LLMs like ChatGPT, Grok and the various models available on duck.ai. Most of the work for version 0.4 was done in the same way. Towards the end of v0.4 development and following experience developing [Dayfile](https://github.com/ZornsLemma/dayfile) using LLM coding agents, I cautiously switched to using coding agents with opencode for this project as well. Free ChatGPT on the web continued to serve as a source of second opinions and advice, but didn't have direct access to the application's code.

All the AI-assisted work for version 0.4 was done using free access to ERNIE 5.5 Flash Preview on openrouter. The model card describes it as:

> ERNIE 5.5 Flash Preview is the latest foundation model in the ERNIE family, with comprehensive improvements in coding, agentic capabilities, knowledge work, and deep research. It has 280 billion total parameters, activates 14 billion parameters per token, and supports a context window of 1 million tokens. Its new architecture combines strong model capabilities with efficient inference, delivering generation speeds of more than 200 tokens per second.

On the whole, I was very favourably impressed by its capabilities. It feels roughly on the same level as GLM 5.3 Flash, which is the large model I have most experience with, and since GLM 5.3 Flash would have been paid compute I was very pleased to have free access to ERNIE. The code changes I asked it to make were relatively small (but not trivial) and I have been more diligent than I was during Dayfile development (where the entire codebase was LLM-written) to try to review the code step by step and avoid the comments and documentation turning into sprawling messes.
