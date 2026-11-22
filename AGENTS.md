# Repository Guidelines

## Project Structure & Module Organization

This Java 17 Maven reactor teaches Spring Boot 4 and Spring AI 2 through 14 independently runnable chapters. `course-common/` holds shared AI configuration, validation, logging, and tools. Modules follow `chapter-NN-topic/`; each includes a `README.md`, `requests.http`, Java sources under `src/main/java/dev/learning/chapter/`, and configuration under `src/main/resources/`. Chapters 04, 12, and 14 serve plain HTML/JavaScript from `resources/static/`; no Node.js build is required. `scripts/` contains verification utilities, `docs/` contains setup and evaluation material, and `exercises/answers/` contains chapter solutions.

## Build, Test, and Development Commands

Use JDK 17+ and Maven 3.6.3+ from the repository root:

- `mvn verify`: compile and package the complete reactor and run configured Maven checks.
- `mvn -pl chapter-04-streaming -am package -DskipTests`: package one chapter and its dependencies.
- `./scripts/run.sh chapter-01-chat`: load `.env`, build the chapter, and launch its executable JAR. Set `MAVEN_CMD` to override Maven discovery.
- `docker compose up -d --wait`: start PostgreSQL/pgvector for chapters 07, 08, and 14.
- `python3 scripts/smoke.py`: verify packaged applications against a local model protocol stub.
- `python3 scripts/smoke.py --database`: include real database integration checks.

Chapter ports are 8101–8114. Start chapter 10 before chapter 11.

## Coding Style & Naming Conventions

Match existing Java formatting: two-space indentation, `UpperCamelCase` classes, `lowerCamelCase` methods and fields, and lowercase package names. Keep chapter implementations in `dev.learning.chapter` and reusable behavior in `dev.learning.common`. Preserve `chapter-NN-topic` module naming. No formatter or linter is configured in Maven. Keep chapter explanations and exercises consistent with the existing Chinese documentation.

## Testing Guidelines

Current behavioral coverage uses Python standard-library smoke scripts; there is no Java unit-test suite or enforced coverage percentage. Package JARs before smoke testing. Extend the relevant script assertions and chapter `requests.http` for changed behavior. For live RAG evaluation, ingest documents first, then run `python3 scripts/evaluate.py --base http://localhost:8107`; this consumes model credits and requires manual semantic scoring.

## Commit & Pull Request Guidelines

History uses short topic messages such as `rag`, `persistence`, and `fix Deprecated`; no formal commit prefix scheme is established. Use concise, descriptive messages. PRs should identify affected chapters, explain behavior changes, list verification commands and results, and link relevant issues. Include screenshots for static-page changes and update chapter documentation when endpoints or setup change.

## Security & Configuration

Copy `.env.example` to `.env` and configure `ZHIPU_API_KEY` locally. Keep credentials out of commits and logs. IDE launches require explicit environment variables. Keep Compose and application `DB_PASSWORD` values aligned; see `docs/setup.md` for configuration details.

## Class Diagrams

When creating or modifying class diagrams, use the project [render-class-diagrams skill](.agents/skills/render-class-diagrams/SKILL.md). Follow its bundled [class-diagram guidelines](.agents/skills/render-class-diagrams/references/class-diagram-guidelines.md) for colors, labeled relationships, layout, and viewer interactions. The skill carries its own offline templates and runtime; generated HTML and its adjacent assets directory are portable.
