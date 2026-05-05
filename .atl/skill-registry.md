# Agent Skill Registry

Generated on: Tue May 05 2026

## Project Skills

| Name | Description | Trigger |
|------|-------------|---------|
| angular-developer | Generates Angular code and provides architectural guidance. | Trigger when creating projects, components, or services, or for best practices on reactivity (signals, linkedSignal, resource), forms, dependency injection, routing, SSR, accessibility (ARIA), animations, styling (component styles, Tailwind CSS), testing, or CLI tooling. |
| java-docs | Ensure that Java types are documented with Javadoc comments and follow best practices for documentation. |  |
| java-junit | Get best practices for JUnit 5 unit testing, including data-driven tests |  |
| java-springboot | Get best practices for developing applications with Spring Boot. |  |

## User Skills

| Name | Description | Trigger |
|------|-------------|---------|
| branch-pr | PR creation workflow for Agent Teams Lite following the issue-first enforcement system. | Trigger: When creating a pull request, opening a PR, or preparing changes for review. |
| find-skills | Helps users discover and install agent skills when they ask questions like "how do I do X", "find a skill for X", "is there a skill that can...", or express interest in extending capabilities. | This skill should be used when the user is looking for functionality that might exist as an installable skill. |
| go-testing | Go testing patterns for Gentleman.Dots, including Bubbletea TUI testing. | Trigger: When writing Go tests, using teatest, or adding test coverage. |
| issue-creation | Issue creation workflow for Agent Teams Lite following the issue-first enforcement system. | Trigger: When creating a GitHub issue, reporting a bug, or requesting a feature. |
| judgment-day | Parallel adversarial review protocol that launches two independent blind judge sub-agents simultaneously to review the same target, synthesizes their findings, applies fixes, and re-judges until both pass or escalates after 2 iterations. | Trigger: When user says "judgment day", "judgment-day", "review adversarial", "dual review", "doble review", "juzgar", "que lo juzguen". |
| skill-creator | Creates new AI agent skills following the Agent Skills spec. | Trigger: When user asks to create a new skill, add agent instructions, or document patterns for AI. |

## Project Conventions

- AGENTS.md (root): Full project instructions including product requirements, architecture rules, design patterns, testing rules, etc.

- BE/AGENTS.md: Backend-specific rules, module responsibilities, layering, API rules, testing.

- FE/AGENTS.md: Presumably frontend-specific rules (if applicable).

