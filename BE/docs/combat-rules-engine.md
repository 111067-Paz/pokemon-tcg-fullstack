---
name: combat-rules-auditor
description: >
  Audits a Pokémon TCG Combat Rules Engine implementation against the agreed MVP/SDD for attack flow, damage, status, knockout, victory, architecture, and tests.
  Trigger: When the user asks to validate, audit, review, compare, or measure how complete the Combat Rules Engine module is.
license: Apache-2.0
metadata:
  author: gentleman-programming
  version: "1.0"
---

## When to Use

Use this skill when:

- The user wants to know how complete their Combat Rules Engine is
- The user asks for an audit of their Pokémon TCG backend combat module
- The user wants to compare implementation vs MVP/SDD
- The user wants missing classes, rules, tests, or architecture gaps identified
- The user asks for readiness, coverage, or completeness of attack/damage/status/knockout/victory logic

Do not use this skill when:

- The user only wants new implementation code without review
- The user is asking about unrelated modules such as deck builder, match setup, or WebSocket transport

---

## Critical Patterns

### 1. Validate against the agreed source of truth

Use `BE\docs\combat-rules-engine-sdd.md` as the primary baseline.

Always compare the real implementation against:

- purpose and scope
- attack sequence
- damage formula order
- status rules
- knockout rules
- victory rules
- expected class structure
- expected tests

If the implementation diverges, explain whether the divergence is:

- acceptable simplification
- incomplete MVP
- architectural problem
- rule correctness bug

### 2. Review completeness by module, not by file count

Do NOT judge completeness by how many files exist.

Audit by responsibilities:

- `attack/`
- `damage/`
- `status/`
- `knockout/`
- `victory/`
- integration with `engine/` or resolver path
- tests

### 3. Prefer rule correctness over superficial structure

A module is NOT complete just because these files exist:

- `AttackHandler`
- `DamageCalculator`
- `KnockoutService`
- `StatusEffectManager`
- `VictoryConditionChecker`

You MUST verify the actual rule order and business behavior.

### 4. Check these rule-critical points explicitly

#### Attack flow

Expected attack lifecycle:

1. energy validation
2. confusion check
3. selections
4. pre-attack requirements
5. attack modifiers or cancellation
6. damage calculation
7. post-damage effects
8. knockout check
9. victory check
10. end turn

#### Damage order

Expected order:

1. base damage
2. attacker modifiers
3. weakness
4. resistance
5. defender modifiers
6. minimum 0
7. conversion to damage counters

Flag as a correctness issue if:

- weakness/resistance order is wrong
- defender modifiers are applied too early
- direct counter placement is treated as normal damage
- bench damage incorrectly applies weakness/resistance

#### Status rules

Expected minimum:

- `CONFUSED` supported for MVP
- structure ready for `ASLEEP`, `BURNED`, `PARALYZED`, `POISONED`
- `ASLEEP`, `CONFUSED`, `PARALYZED` mutually exclusive
- `BURNED` and `POISONED` can coexist
- clear on retreat
- clear on evolution
- between-turn order:
  1. `POISONED`
  2. `BURNED`
  3. `ASLEEP`
  4. `PARALYZED`

#### Knockout rules

Verify:

- KO when `damageCounters * 10 >= HP`
- defeated Pokémon discarded
- attached cards discarded
- 1 Prize normally
- 2 Prizes for Pokémon-EX
- active replacement required
- loss if no replacement available

#### Victory rules

Verify:

- last Prize card
- opponent has no Pokémon in play
- deck-out structure exists
- sudden death structure exists

### 5. Architecture rules are mandatory

The game module should remain isolated from:

- repositories
- WebSockets
- JPA entities
- external APIs
- controllers

Flag as architecture violations if combat logic directly depends on infrastructure.

### 6. Tests are part of completeness

If the code exists but tests do not, report the module as incomplete.

At minimum review:

- damage tests
- confusion/status tests
- knockout tests
- victory tests
- attack flow integration tests if present

---

## Audit Workflow

### Step 1 — Read the baseline

Read:

- `BE\docs\combat-rules-engine-sdd.md`

### Step 2 — Inspect implementation files

Focus first on:

```text
services/game/attack/
services/game/damage/
services/game/status/
services/game/knockout/
services/game/victory/
services/game/engine/
```

### Step 3 — Build a completeness matrix

For each area, determine:

- Exists?
- Compiles conceptually?
- Responsibility is clear?
- Rules are correct?
- Tests exist?
- MVP-complete / partial / missing?

### Step 4 — Produce findings by severity

Use these categories:

- **CRITICAL** — rule correctness bug or architecture break
- **WARNING** — incomplete MVP, missing test coverage, weak contract
- **SUGGESTION** — improvement, cleanup, extensibility enhancement

### Step 5 — End with an implementation scorecard

Always summarize with:

- what is complete
- what is partial
- what is missing
- what blocks MVP acceptance
- recommended next 3 steps

---

## Output Format

Use this exact structure:

```markdown
# Combat Rules Engine Audit

## Overall Status
- MVP Status: [Complete | Partial | Not Ready]
- Architecture Status: [Healthy | Mixed | Problematic]
- Rule Correctness Status: [Healthy | Risky | Broken]
- Test Coverage Status: [Strong | Partial | Weak]

## Completeness Matrix
| Area | Status | Notes |
|---|---|---|
| Attack Chain |  |  |
| Damage |  |  |
| Status |  |  |
| Knockout |  |  |
| Victory |  |  |
| Integration |  |  |
| Tests |  |  |

## Critical Findings
- ...

## Warnings
- ...

## Suggestions
- ...

## Missing for MVP
- ...

## Recommended Next Steps
1. ...
2. ...
3. ...
```

---

## Commands

```bash
# List likely combat files
Get-ChildItem -Recurse -Path . | Select-String -Pattern "services\\\\game\\\\(attack|damage|status|knockout|victory)"

# Find core classes
Get-ChildItem -Recurse -Filter *.java | Select-String -Pattern "AttackContext|AttackResult|DamageCalculator|StatusEffectManager|KnockoutService|VictoryConditionChecker"

# Find tests
Get-ChildItem -Recurse -Filter *Test.java

# Search for weakness/resistance handling
Get-ChildItem -Recurse -Filter *.java | Select-String -Pattern "weakness|resistance|CONFUSED|POISONED|BURNED|PARALYZED|ASLEEP|Prize|knockout|victory"
```

---

## Resources

- **Primary spec**: `BE\docs\combat-rules-engine-sdd.md`
- **Original HTML source**: `C:\Users\DamianB\Documents\New project\combat-rules-engine-sdd.html`

## Key Learnings

1. Completeness must be judged by rule correctness and responsibilities, not by file count.
2. Damage order, status behavior, knockout flow, and victory conditions are the most failure-prone parts and must be checked explicitly.
3. A combat module without meaningful tests is not MVP-complete even if the main classes already exist.
