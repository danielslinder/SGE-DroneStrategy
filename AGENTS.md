# AGENTS.md

## Project Goal

Implement an asymmetric turn-based game scenario called **Drone Tactics** in the **Strategy Game Environment (SGE)**.

The scenario is intended for later evaluation of:
- baseline agents,
- Monte Carlo Tree Search (MCTS) agents,
- heuristic-enhanced MCTS agents.

The implementation should prioritize:
1. correctness,
2. deterministic behavior,
3. clean integration into the existing SGE architecture,
4. low implementation complexity for the first playable version,
5. later extensibility for balancing and experiments.

---

## Core Design Principles

- The game is **deterministic**
- The game is **turn-based**
- The game has **perfect information** in the initial implementation
- The game is **asymmetric**
- The game must be **console-renderable**
- The game must be **stable and playable before optimization**
- **Fog of war is explicitly postponed** for now
- The game uses a **fixed per-turn energy budget**
- The exact action resolution order may be finalized during implementation if needed

---

## High-Level Scenario

Two players act on a **rectangular grid**:

- **Attacker**
- **Defender**

The Attacker tries to **destroy the Defender Base** before the round limit is reached.

The Defender tries to:
- prevent the Attacker from destroying the Defender Base,
- survive until the maximum number of rounds is reached,
- optionally destroy the Attacker Base.

The Defender additionally owns several **Outposts** that provide economic advantages and can be destroyed or disabled by the Attacker.

Both players may **produce additional drones** during the game.

---

## Board Specification

### Grid
Use a **rectangular grid**, not a square grid.

Suggested default:
- width: `30`
- height: `18`

The short sides of the grid represent the starting sides of the two players:

- Attacker starts on the **left side**
- Defender starts on the **right side**

### Cell Types
The board contains the following cell types:

- `EMPTY`
- `OBSTACLE`
- `ATTACKER_BASE`
- `DEFENDER_BASE`
- `OUTPOST`

Each cell can contain at most:
- one structure, and
- one unit if compatible with the structure rules

For the first version, keep it simple:
- units cannot occupy obstacle cells
- bases and outposts occupy fixed cells
- units may stand next to structures, not on top of them unless explicitly needed by an action

---

## Console Rendering

The game should be easily visualizable in a terminal.

Use one-character rendering:

- `.` = empty
- `#` = obstacle
- `B` = Attacker Base
- `b` = Defender Base
- `O` = active Outpost
- `o` = disabled Outpost

Attacker units:
- `S` = Striker
- `Q` = Saboteur
- `E` = Escort

Defender units:
- `I` = Interceptor
- `G` = Guardian
- `J` = Jammer

If a unit and structure would overlap visually, prioritize the **unit symbol** and show structure details separately in a status section.

Also print:
- current round
- current player
- attacker energy
- defender energy
- base HP values
- number/status of outposts
- last action

---

## Turn Structure

### Important
For the first implementation, use the simplest stable version:

- Players act **alternatingly**
- Each player performs **exactly one action per turn**
- One round consists of:
    - one Attacker turn
    - one Defender turn

### Future Option
Simultaneous action selection may be explored later, but is **not required** in the first implementation.

---

## Energy System

### Meaning of Energy
Energy represents the **available action budget per turn**, not a stored long-term resource.

### Important Rule
Energy is **not accumulated across turns**.

At the beginning of each player's turn, set that player's available energy to a fixed value:

- Attacker: `4`
- Defender: `4 + active_outpost_bonus`

Suggested:
- each active Outpost gives `+1` energy to Defender

At the end of the player's turn:
- all unused energy is discarded

### Rationale
This avoids energy inflation and keeps decisions bounded.

---

## Win Conditions

### Attacker wins if:
- the Defender Base reaches `0 HP`

### Defender wins if:
- the Defender Base is still alive after `maxRounds`
- or the Attacker Base reaches `0 HP`

Suggested:
- `maxRounds = 60`

---

## Structures

### Attacker Base
- high durability
- suggested HP: `14`

### Defender Base
- lower durability
- suggested HP: `8`

### Outposts
- suggested HP: `4`
- owned by Defender
- grant Defender an energy bonus while active
- can be:
    - damaged and destroyed
    - disabled temporarily

---

## Unit Types

All units must have at least:
- unique id
- owner
- type
- position
- HP
- movement range

### Attacker Units

#### Striker
- symbol: `S`
- HP: `2`
- movement range: `2`
- role: structure attacker
- special property: deals increased damage to structures

#### Saboteur
- symbol: `Q`
- HP: `1`
- movement range: `3`
- role: disruption
- special property: can disable Outposts temporarily

#### Escort
- symbol: `E`
- HP: `3`
- movement range: `2`
- role: support
- special property: can shield an adjacent allied unit

### Defender Units

#### Interceptor
- symbol: `I`
- HP: `2`
- movement range: `2`
- role: standard anti-unit combat

#### Guardian
- symbol: `G`
- HP: `4`
- movement range: `1`
- role: durable defender
- special property: can fortify itself temporarily

#### Jammer
- symbol: `J`
- HP: `2`
- movement range: `1`
- role: area denial
- special property: jams an area and disables special abilities there

---

## Production

Both players can produce drones.

### General Rules
- production consumes the entire turn
- a produced unit appears in a free spawn cell on the player's side
- if no valid spawn cell exists, production is illegal

### Spawn Zones
Attacker spawn zone:
- leftmost 2 columns

Defender spawn zone:
- rightmost 2 columns

### Production Costs
Suggested initial values:

Attacker:
- Striker: `4`
- Saboteur: `3`
- Escort: `4`

Defender:
- Interceptor: `4`
- Guardian: `5`
- Jammer: `4`

These values may be rebalanced later.

---

## Actions

Implement the following legal actions.

### 1. MOVE(unit, destination)
Requirements:
- destination within movement range
- destination not blocked
- destination valid
- enough energy

Suggested cost:
- `1`

Movement should use Manhattan distance.

For the first implementation, pathfinding can be simplified:
- either check only destination legality
- or use a simple BFS within movement range

### 2. ATTACK(unit, targetUnit)
Requirements:
- target is adjacent (Manhattan distance 1)
- enough energy

Suggested cost:
- `1`

Suggested damage:
- `1`

### 3. ATTACK_STRUCTURE(unit, structure)
Requirements:
- structure is adjacent
- enough energy

Suggested cost:
- `1`

Suggested damage:
- normal units: `1`
- Striker: `2`

### 4. PRODUCE(unitType, spawnCell)
Requirements:
- enough energy
- spawn cell valid and free

Consumes the full turn.

### 5. SABOTAGE_OUTPOST(saboteur, outpost)
Requirements:
- acting unit is Saboteur
- adjacent to Outpost
- enough energy

Suggested cost:
- `2`

Effect:
- Outpost becomes disabled for `2` Defender turns

A disabled Outpost:
- remains on board
- provides no energy bonus
- can still be attacked/destroyed

### 6. SHIELD(escort, alliedUnit)
Requirements:
- acting unit is Escort
- allied unit adjacent
- enough energy

Suggested cost:
- `2`

Effect:
- next incoming damage to the allied unit is reduced by `1`
- duration: until triggered or until the next opponent turn ends

### 7. FORTIFY(guardian)
Requirements:
- acting unit is Guardian
- enough energy

Suggested cost:
- `1`

Effect:
- incoming damage reduced by `1`
- duration: `2` turns

### 8. JAM_AREA(jammer)
Requirements:
- acting unit is Jammer
- enough energy

Suggested cost:
- `2`

Effect:
- all cells within Manhattan radius `2` become jammed
- duration: `2` turns

In jammed cells:
- special abilities cannot be used:
    - SABOTAGE_OUTPOST
    - SHIELD
    - FORTIFY
    - JAM_AREA

Basic actions remain allowed:
- MOVE
- ATTACK
- ATTACK_STRUCTURE
- PRODUCE

---

## Damage and Destruction

### Units
When a unit reaches `0 HP`, remove it immediately.

### Structures
When a structure reaches `0 HP`, remove or mark it destroyed.

Special handling:
- if Defender Base reaches `0 HP`, Attacker wins immediately
- if Attacker Base reaches `0 HP`, Defender wins immediately
- if an Outpost reaches `0 HP`, it no longer grants energy

---

## Suggested Initial Balancing

### Bases
- Attacker Base HP: `14`
- Defender Base HP: `8`

### Outposts
- HP: `4`
- Defender energy bonus: `+1` per active Outpost

### Max Rounds
- `60`

### Initial Units
Attacker:
- 1 Striker
- 1 Saboteur
- 1 Escort

Defender:
- 2 Interceptors
- 1 Guardian
- 1 Jammer

### Initial Energy
Energy is not stored.
At the beginning of each turn:
- Attacker gets `4`
- Defender gets `4 + active_outposts`

---

## Recommended Implementation Order

### Phase 1: Minimal playable version
Implement only:
- board
- bases
- outposts
- turn logic
- MOVE
- ATTACK
- ATTACK_STRUCTURE
- PRODUCE
- win conditions
- console rendering

### Phase 2: Special abilities
Add:
- SABOTAGE_OUTPOST
- SHIELD
- FORTIFY
- JAM_AREA

### Phase 3: Agent integration
Ensure compatibility with:
- random agent
- baseline search agent
- baseline MCTS agent

### Phase 4: Balancing and evaluation support
Make configurable:
- board size
- base HP
- outpost count
- energy values
- production costs
- unit HP
- max rounds

---

## Implementation Notes

- Prefer clarity over premature optimization
- Keep all mechanics deterministic
- Keep action generation explicit and testable
- Make the scenario configurable via parameters
- Add unit tests for:
    - legal action generation
    - structure damage
    - outpost disabling
    - production legality
    - terminal conditions

---

## Explicit Non-Goals for First Version

Do not implement yet:
- fog of war
- simultaneous action resolution
- stochastic effects
- hidden information
- advanced pathfinding optimizations
- balancing based on assumptions only

These may be added later after a stable playable version exists.

---

## Deliverable Expectation

The first implementation should result in:
- a stable playable scenario in SGE,
- deterministic transitions,
- console visualization,
- support for baseline agents,
- a clean foundation for later MCTS-based evaluation and balancing.