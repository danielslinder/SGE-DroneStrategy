package at.ac.tuwien.ifs.sge.game.drone;

import java.util.ArrayList;
import java.util.Collections;
import java.util.EnumMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

public final class DroneConfiguration {

  public static final int DEFAULT_WIDTH = 8;
  public static final int DEFAULT_HEIGHT = 8;
  public static final int DEFAULT_MAX_ROUNDS = 60;
  public static final int DEFAULT_ATTACKER_TURN_ENERGY = 4;
  public static final int DEFAULT_DEFENDER_BASE_TURN_ENERGY = 4;
  public static final int DEFAULT_OUTPOST_ENERGY_BONUS = 1;
  public static final int DEFAULT_ATTACKER_BASE_HP = 14;
  public static final int DEFAULT_DEFENDER_BASE_HP = 8;
  public static final int DEFAULT_OUTPOST_HP = 4;
  public static final int DEFAULT_UNIT_CAP_PER_PLAYER = 0;
  public static final int DEFAULT_NO_PROGRESS_ROUND_LIMIT = 0;
  public static final int OFFICIAL_NO_PROGRESS_ROUND_LIMIT = 20;
  public static final int PLAYABLE_AGENT_UNIT_CAP_PER_PLAYER = 10;

  public static final int DEFAULT_BASIC_ACTION_COST = 1;
  public static final int DEFAULT_SABOTAGE_COST = 2;
  public static final int DEFAULT_SHIELD_COST = 2;
  public static final int DEFAULT_FORTIFY_COST = 1;
  public static final int DEFAULT_JAM_AREA_COST = 2;
  public static final int DEFAULT_OUTPOST_DISABLE_DEFENDER_TURNS = 2;
  public static final int DEFAULT_FORTIFY_OPPONENT_TURNS = 2;
  public static final int DEFAULT_JAM_AREA_OPPONENT_TURNS = 2;
  public static final int DEFAULT_JAM_RADIUS = 2;

  private final int width;
  private final int height;
  private final int maxRounds;
  private final int attackerTurnEnergy;
  private final int defenderBaseTurnEnergy;
  private final int outpostEnergyBonus;
  private final int attackerBaseHp;
  private final int defenderBaseHp;
  private final int outpostHp;
  private final int unitCapPerPlayer;
  private final int noProgressRoundLimit;
  private final int basicActionCost;
  private final int sabotageCost;
  private final int shieldCost;
  private final int fortifyCost;
  private final int jamAreaCost;
  private final int outpostDisableDefenderTurns;
  private final int fortifyOpponentTurns;
  private final int jamAreaOpponentTurns;
  private final int jamRadius;
  private final Map<DroneUnitType, UnitRules> unitRules;
  private final GridPosition attackerBasePosition;
  private final GridPosition defenderBasePosition;
  private final List<GridPosition> obstacleCells;
  private final List<GridPosition> outpostPositions;
  private final List<InitialUnitPlacement> initialUnits;

  public DroneConfiguration(int width, int height, int maxRounds, int attackerTurnEnergy,
      int defenderBaseTurnEnergy, int outpostEnergyBonus, int attackerBaseHp, int defenderBaseHp,
      int outpostHp, GridPosition attackerBasePosition, GridPosition defenderBasePosition,
      List<GridPosition> obstacleCells, List<GridPosition> outpostPositions,
      List<InitialUnitPlacement> initialUnits) {
    this(width, height, maxRounds, attackerTurnEnergy, defenderBaseTurnEnergy, outpostEnergyBonus,
        attackerBaseHp, defenderBaseHp, outpostHp,
        DEFAULT_BASIC_ACTION_COST, DEFAULT_SABOTAGE_COST, DEFAULT_SHIELD_COST, DEFAULT_FORTIFY_COST,
        DEFAULT_JAM_AREA_COST, DEFAULT_OUTPOST_DISABLE_DEFENDER_TURNS, DEFAULT_FORTIFY_OPPONENT_TURNS,
        DEFAULT_JAM_AREA_OPPONENT_TURNS, DEFAULT_JAM_RADIUS, DEFAULT_UNIT_CAP_PER_PLAYER,
        DEFAULT_NO_PROGRESS_ROUND_LIMIT,
        defaultUnitRules(),
        attackerBasePosition, defenderBasePosition, obstacleCells, outpostPositions, initialUnits);
  }

  public DroneConfiguration(int width, int height, int maxRounds, int attackerTurnEnergy,
      int defenderBaseTurnEnergy, int outpostEnergyBonus, int attackerBaseHp, int defenderBaseHp,
      int outpostHp, int basicActionCost, int sabotageCost, int shieldCost, int fortifyCost,
      int jamAreaCost, int outpostDisableDefenderTurns, int fortifyOpponentTurns,
      int jamAreaOpponentTurns, int jamRadius, Map<DroneUnitType, UnitRules> unitRules,
      GridPosition attackerBasePosition, GridPosition defenderBasePosition,
      List<GridPosition> obstacleCells, List<GridPosition> outpostPositions,
      List<InitialUnitPlacement> initialUnits) {
    this(width, height, maxRounds, attackerTurnEnergy, defenderBaseTurnEnergy, outpostEnergyBonus,
        attackerBaseHp, defenderBaseHp, outpostHp, basicActionCost, sabotageCost, shieldCost,
        fortifyCost, jamAreaCost, outpostDisableDefenderTurns, fortifyOpponentTurns,
        jamAreaOpponentTurns, jamRadius, DEFAULT_UNIT_CAP_PER_PLAYER,
        DEFAULT_NO_PROGRESS_ROUND_LIMIT, unitRules,
        attackerBasePosition, defenderBasePosition, obstacleCells, outpostPositions, initialUnits);
  }

  public DroneConfiguration(int width, int height, int maxRounds, int attackerTurnEnergy,
      int defenderBaseTurnEnergy, int outpostEnergyBonus, int attackerBaseHp, int defenderBaseHp,
      int outpostHp, int basicActionCost, int sabotageCost, int shieldCost, int fortifyCost,
      int jamAreaCost, int outpostDisableDefenderTurns, int fortifyOpponentTurns,
      int jamAreaOpponentTurns, int jamRadius, int unitCapPerPlayer,
      Map<DroneUnitType, UnitRules> unitRules, GridPosition attackerBasePosition,
      GridPosition defenderBasePosition, List<GridPosition> obstacleCells,
      List<GridPosition> outpostPositions, List<InitialUnitPlacement> initialUnits) {
    this(width, height, maxRounds, attackerTurnEnergy, defenderBaseTurnEnergy, outpostEnergyBonus,
        attackerBaseHp, defenderBaseHp, outpostHp, basicActionCost, sabotageCost, shieldCost,
        fortifyCost, jamAreaCost, outpostDisableDefenderTurns, fortifyOpponentTurns,
        jamAreaOpponentTurns, jamRadius, unitCapPerPlayer, DEFAULT_NO_PROGRESS_ROUND_LIMIT,
        unitRules, attackerBasePosition, defenderBasePosition, obstacleCells, outpostPositions,
        initialUnits);
  }

  public DroneConfiguration(int width, int height, int maxRounds, int attackerTurnEnergy,
      int defenderBaseTurnEnergy, int outpostEnergyBonus, int attackerBaseHp, int defenderBaseHp,
      int outpostHp, int basicActionCost, int sabotageCost, int shieldCost, int fortifyCost,
      int jamAreaCost, int outpostDisableDefenderTurns, int fortifyOpponentTurns,
      int jamAreaOpponentTurns, int jamRadius, int unitCapPerPlayer, int noProgressRoundLimit,
      Map<DroneUnitType, UnitRules> unitRules, GridPosition attackerBasePosition,
      GridPosition defenderBasePosition, List<GridPosition> obstacleCells,
      List<GridPosition> outpostPositions, List<InitialUnitPlacement> initialUnits) {
    this.width = width;
    this.height = height;
    this.maxRounds = maxRounds;
    this.attackerTurnEnergy = attackerTurnEnergy;
    this.defenderBaseTurnEnergy = defenderBaseTurnEnergy;
    this.outpostEnergyBonus = outpostEnergyBonus;
    this.attackerBaseHp = attackerBaseHp;
    this.defenderBaseHp = defenderBaseHp;
    this.outpostHp = outpostHp;
    this.unitCapPerPlayer = unitCapPerPlayer;
    this.noProgressRoundLimit = noProgressRoundLimit;
    this.basicActionCost = basicActionCost;
    this.sabotageCost = sabotageCost;
    this.shieldCost = shieldCost;
    this.fortifyCost = fortifyCost;
    this.jamAreaCost = jamAreaCost;
    this.outpostDisableDefenderTurns = outpostDisableDefenderTurns;
    this.fortifyOpponentTurns = fortifyOpponentTurns;
    this.jamAreaOpponentTurns = jamAreaOpponentTurns;
    this.jamRadius = jamRadius;
    this.unitRules = Map.copyOf(unitRules);
    this.attackerBasePosition = attackerBasePosition;
    this.defenderBasePosition = defenderBasePosition;
    this.obstacleCells = List.copyOf(obstacleCells);
    this.outpostPositions = List.copyOf(outpostPositions);
    this.initialUnits = List.copyOf(initialUnits);
    validate();
  }

  public static DroneConfiguration defaultConfiguration() {
    int midY = DEFAULT_HEIGHT / 2;
    List<InitialUnitPlacement> units = new ArrayList<>();
    units.add(new InitialUnitPlacement(DroneUnitType.STRIKER, new GridPosition(1, midY - 1)));
    units.add(new InitialUnitPlacement(DroneUnitType.SABOTEUR, new GridPosition(1, midY)));
    units.add(new InitialUnitPlacement(DroneUnitType.ESCORT, new GridPosition(1, midY + 1)));
    units.add(new InitialUnitPlacement(DroneUnitType.INTERCEPTOR, new GridPosition(DEFAULT_WIDTH - 2, midY - 2)));
    units.add(new InitialUnitPlacement(DroneUnitType.INTERCEPTOR, new GridPosition(DEFAULT_WIDTH - 2, midY + 2)));
    units.add(new InitialUnitPlacement(DroneUnitType.GUARDIAN, new GridPosition(DEFAULT_WIDTH - 2, midY - 1)));
    units.add(new InitialUnitPlacement(DroneUnitType.JAMMER, new GridPosition(DEFAULT_WIDTH - 2, midY + 1)));

    List<GridPosition> outposts = List.of(
        new GridPosition(DEFAULT_WIDTH - 4, DEFAULT_HEIGHT / 4),
        new GridPosition(DEFAULT_WIDTH - 4, midY),
        new GridPosition(DEFAULT_WIDTH - 4, (DEFAULT_HEIGHT * 3) / 4)
    );

    return new DroneConfiguration(
        DEFAULT_WIDTH,
        DEFAULT_HEIGHT,
        DEFAULT_MAX_ROUNDS,
        DEFAULT_ATTACKER_TURN_ENERGY,
        DEFAULT_DEFENDER_BASE_TURN_ENERGY,
        DEFAULT_OUTPOST_ENERGY_BONUS,
        DEFAULT_ATTACKER_BASE_HP,
        DEFAULT_DEFENDER_BASE_HP,
        DEFAULT_OUTPOST_HP,
        DEFAULT_BASIC_ACTION_COST,
        DEFAULT_SABOTAGE_COST,
        DEFAULT_SHIELD_COST,
        DEFAULT_FORTIFY_COST,
        DEFAULT_JAM_AREA_COST,
        DEFAULT_OUTPOST_DISABLE_DEFENDER_TURNS,
        DEFAULT_FORTIFY_OPPONENT_TURNS,
        DEFAULT_JAM_AREA_OPPONENT_TURNS,
        DEFAULT_JAM_RADIUS,
        DEFAULT_UNIT_CAP_PER_PLAYER,
        DEFAULT_NO_PROGRESS_ROUND_LIMIT,
        defaultUnitRules(),
        new GridPosition(0, midY),
        new GridPosition(DEFAULT_WIDTH - 1, midY),
        Collections.emptyList(),
        outposts,
        units
    );
  }

  public static DroneConfiguration playableAgentConfiguration() {
    Map<DroneUnitType, UnitRules> rules = new EnumMap<>(defaultUnitRules());
    rules.put(DroneUnitType.STRIKER, new UnitRules(2, 2, 4, 1, 3));
    rules.put(DroneUnitType.GUARDIAN, new UnitRules(4, 1, 6, 1, 1));

    int midY = DEFAULT_HEIGHT / 2;
    List<InitialUnitPlacement> units = new ArrayList<>();
    units.add(new InitialUnitPlacement(DroneUnitType.STRIKER, new GridPosition(1, midY - 1)));
    units.add(new InitialUnitPlacement(DroneUnitType.SABOTEUR, new GridPosition(1, midY)));
    units.add(new InitialUnitPlacement(DroneUnitType.ESCORT, new GridPosition(1, midY + 1)));
    units.add(new InitialUnitPlacement(DroneUnitType.INTERCEPTOR, new GridPosition(DEFAULT_WIDTH - 2, midY - 2)));
    units.add(new InitialUnitPlacement(DroneUnitType.INTERCEPTOR, new GridPosition(DEFAULT_WIDTH - 2, midY + 2)));
    units.add(new InitialUnitPlacement(DroneUnitType.GUARDIAN, new GridPosition(DEFAULT_WIDTH - 2, midY - 1)));
    units.add(new InitialUnitPlacement(DroneUnitType.JAMMER, new GridPosition(DEFAULT_WIDTH - 2, midY + 1)));

    List<GridPosition> outposts = List.of(
        new GridPosition(DEFAULT_WIDTH - 4, DEFAULT_HEIGHT / 4),
        new GridPosition(DEFAULT_WIDTH - 4, midY),
        new GridPosition(DEFAULT_WIDTH - 4, (DEFAULT_HEIGHT * 3) / 4)
    );

    return new DroneConfiguration(
        DEFAULT_WIDTH,
        DEFAULT_HEIGHT,
        DEFAULT_MAX_ROUNDS,
        DEFAULT_ATTACKER_TURN_ENERGY,
        DEFAULT_DEFENDER_BASE_TURN_ENERGY,
        DEFAULT_OUTPOST_ENERGY_BONUS,
        DEFAULT_ATTACKER_BASE_HP,
        7,
        3,
        DEFAULT_BASIC_ACTION_COST,
        DEFAULT_SABOTAGE_COST,
        DEFAULT_SHIELD_COST,
        DEFAULT_FORTIFY_COST,
        DEFAULT_JAM_AREA_COST,
        DEFAULT_OUTPOST_DISABLE_DEFENDER_TURNS,
        DEFAULT_FORTIFY_OPPONENT_TURNS,
        DEFAULT_JAM_AREA_OPPONENT_TURNS,
        DEFAULT_JAM_RADIUS,
        PLAYABLE_AGENT_UNIT_CAP_PER_PLAYER,
        DEFAULT_NO_PROGRESS_ROUND_LIMIT,
        rules,
        new GridPosition(0, midY),
        new GridPosition(DEFAULT_WIDTH - 1, midY),
        Collections.emptyList(),
        outposts,
        units
    );
  }

  public static DroneConfiguration randomizedConfiguration(long seed) {
    return randomizedConfiguration(DEFAULT_WIDTH, DEFAULT_HEIGHT, seed);
  }

  public static DroneConfiguration randomizedConfiguration(int width, int height, long seed) {
    return DroneScenarioGenerator.generate(width, height, seed);
  }

  public static DroneConfiguration smallTestConfiguration() {
    return new DroneConfiguration(
        8,
        5,
        20,
        4,
        4,
        1,
        10,
        6,
        3,
        new GridPosition(0, 2),
        new GridPosition(7, 2),
        List.of(new GridPosition(3, 1), new GridPosition(3, 3)),
        List.of(new GridPosition(5, 2)),
        List.of(
            new InitialUnitPlacement(DroneUnitType.STRIKER, new GridPosition(1, 2)),
            new InitialUnitPlacement(DroneUnitType.SABOTEUR, new GridPosition(1, 1)),
            new InitialUnitPlacement(DroneUnitType.INTERCEPTOR, new GridPosition(6, 2)),
            new InitialUnitPlacement(DroneUnitType.GUARDIAN, new GridPosition(6, 3))
        )
    );
  }

  public int width() {
    return width;
  }

  public int height() {
    return height;
  }

  public int maxRounds() {
    return maxRounds;
  }

  public int attackerTurnEnergy() {
    return attackerTurnEnergy;
  }

  public int defenderBaseTurnEnergy() {
    return defenderBaseTurnEnergy;
  }

  public int outpostEnergyBonus() {
    return outpostEnergyBonus;
  }

  public int attackerBaseHp() {
    return attackerBaseHp;
  }

  public int defenderBaseHp() {
    return defenderBaseHp;
  }

  public int outpostHp() {
    return outpostHp;
  }

  public int unitCapPerPlayer() {
    return unitCapPerPlayer;
  }

  public int noProgressRoundLimit() {
    return noProgressRoundLimit;
  }

  public int basicActionCost() {
    return basicActionCost;
  }

  public int sabotageCost() {
    return sabotageCost;
  }

  public int shieldCost() {
    return shieldCost;
  }

  public int fortifyCost() {
    return fortifyCost;
  }

  public int jamAreaCost() {
    return jamAreaCost;
  }

  public int outpostDisableDefenderTurns() {
    return outpostDisableDefenderTurns;
  }

  public int fortifyOpponentTurns() {
    return fortifyOpponentTurns;
  }

  public int jamAreaOpponentTurns() {
    return jamAreaOpponentTurns;
  }

  public int jamRadius() {
    return jamRadius;
  }

  public int unitMaxHp(DroneUnitType unitType) {
    return ruleOf(unitType).maxHp();
  }

  public int unitMovementRange(DroneUnitType unitType) {
    return ruleOf(unitType).movementRange();
  }

  public int unitProductionCost(DroneUnitType unitType) {
    return ruleOf(unitType).productionCost();
  }

  public int unitAttackDamage(DroneUnitType unitType) {
    return ruleOf(unitType).attackDamage();
  }

  public int unitStructureDamage(DroneUnitType unitType) {
    return ruleOf(unitType).structureDamage();
  }

  public Map<DroneUnitType, UnitRules> unitRules() {
    return unitRules;
  }

  public GridPosition attackerBasePosition() {
    return attackerBasePosition;
  }

  public GridPosition defenderBasePosition() {
    return defenderBasePosition;
  }

  public List<GridPosition> obstacleCells() {
    return obstacleCells;
  }

  public List<GridPosition> outpostPositions() {
    return outpostPositions;
  }

  public List<InitialUnitPlacement> initialUnits() {
    return initialUnits;
  }

  public static Map<DroneUnitType, UnitRules> defaultUnitRules() {
    Map<DroneUnitType, UnitRules> rules = new EnumMap<>(DroneUnitType.class);
    rules.put(DroneUnitType.STRIKER, new UnitRules(2, 2, 4, 1, 2));
    rules.put(DroneUnitType.SABOTEUR, new UnitRules(1, 3, 3, 1, 1));
    rules.put(DroneUnitType.ESCORT, new UnitRules(3, 2, 4, 1, 1));
    rules.put(DroneUnitType.INTERCEPTOR, new UnitRules(2, 2, 4, 1, 1));
    rules.put(DroneUnitType.GUARDIAN, new UnitRules(4, 1, 5, 1, 1));
    rules.put(DroneUnitType.JAMMER, new UnitRules(2, 1, 4, 1, 1));
    return rules;
  }

  private UnitRules ruleOf(DroneUnitType unitType) {
    UnitRules rule = unitRules.get(unitType);
    if (rule == null) {
      throw new IllegalArgumentException("Missing unit rule for " + unitType);
    }
    return rule;
  }

  public static final class InitialUnitPlacement {
    private final DroneUnitType unitType;
    private final GridPosition position;

    public InitialUnitPlacement(DroneUnitType unitType, GridPosition position) {
      this.unitType = unitType;
      this.position = position;
    }

    public DroneUnitType unitType() {
      return unitType;
    }

    public GridPosition position() {
      return position;
    }
  }

  public static final class UnitRules {
    private final int maxHp;
    private final int movementRange;
    private final int productionCost;
    private final int attackDamage;
    private final int structureDamage;

    public UnitRules(int maxHp, int movementRange, int productionCost, int attackDamage,
        int structureDamage) {
      this.maxHp = maxHp;
      this.movementRange = movementRange;
      this.productionCost = productionCost;
      this.attackDamage = attackDamage;
      this.structureDamage = structureDamage;
    }

    public int maxHp() {
      return maxHp;
    }

    public int movementRange() {
      return movementRange;
    }

    public int productionCost() {
      return productionCost;
    }

    public int attackDamage() {
      return attackDamage;
    }

    public int structureDamage() {
      return structureDamage;
    }
  }

  private void validate() {
    if (width < 4 || height < 3) {
      throw new IllegalArgumentException("Board size too small: " + width + "x" + height);
    }
    if (maxRounds <= 0) {
      throw new IllegalArgumentException("maxRounds must be > 0");
    }
    if (attackerTurnEnergy < 0 || defenderBaseTurnEnergy < 0 || outpostEnergyBonus < 0) {
      throw new IllegalArgumentException("Energy values must be >= 0");
    }
    if (unitCapPerPlayer < 0) {
      throw new IllegalArgumentException("unitCapPerPlayer must be >= 0");
    }
    if (noProgressRoundLimit < 0) {
      throw new IllegalArgumentException("noProgressRoundLimit must be >= 0");
    }
    if (attackerBaseHp <= 0 || defenderBaseHp <= 0 || outpostHp <= 0) {
      throw new IllegalArgumentException("HP values must be > 0");
    }
    if (basicActionCost <= 0 || sabotageCost <= 0 || shieldCost <= 0 || fortifyCost <= 0
        || jamAreaCost <= 0) {
      throw new IllegalArgumentException("Action costs must be > 0");
    }
    if (outpostDisableDefenderTurns <= 0 || fortifyOpponentTurns <= 0 || jamAreaOpponentTurns <= 0) {
      throw new IllegalArgumentException("Duration turns must be > 0");
    }
    if (jamRadius < 0) {
      throw new IllegalArgumentException("jamRadius must be >= 0");
    }

    if (unitRules.size() != DroneUnitType.values().length) {
      throw new IllegalArgumentException("Unit rules must define every unit type");
    }
    for (DroneUnitType unitType : DroneUnitType.values()) {
      UnitRules rule = ruleOf(unitType);
      if (rule.maxHp <= 0 || rule.movementRange < 0 || rule.productionCost < 0 || rule.attackDamage < 0
          || rule.structureDamage < 0) {
        throw new IllegalArgumentException("Invalid rules for " + unitType);
      }
    }

    ensureInside(attackerBasePosition, "attacker base");
    ensureInside(defenderBasePosition, "defender base");
    if (attackerBasePosition.equals(defenderBasePosition)) {
      throw new IllegalArgumentException("Bases cannot overlap");
    }

    Set<GridPosition> obstacleSet = new HashSet<>();
    for (GridPosition obstacle : obstacleCells) {
      ensureInside(obstacle, "obstacle");
      if (!obstacleSet.add(obstacle)) {
        throw new IllegalArgumentException("Duplicate obstacle at " + obstacle);
      }
      if (obstacle.equals(attackerBasePosition) || obstacle.equals(defenderBasePosition)) {
        throw new IllegalArgumentException("Obstacle overlaps with base at " + obstacle);
      }
    }

    Set<GridPosition> outpostSet = new HashSet<>();
    for (GridPosition outpost : outpostPositions) {
      ensureInside(outpost, "outpost");
      if (!outpostSet.add(outpost)) {
        throw new IllegalArgumentException("Duplicate outpost at " + outpost);
      }
      if (obstacleSet.contains(outpost)) {
        throw new IllegalArgumentException("Outpost overlaps obstacle at " + outpost);
      }
      if (outpost.equals(attackerBasePosition) || outpost.equals(defenderBasePosition)) {
        throw new IllegalArgumentException("Outpost overlaps base at " + outpost);
      }
    }

    Set<GridPosition> unitSet = new HashSet<>();
    for (InitialUnitPlacement unit : initialUnits) {
      ensureInside(unit.position, "initial unit");
      if (!unitSet.add(unit.position)) {
        throw new IllegalArgumentException("Multiple units on initial cell " + unit.position);
      }
      if (obstacleSet.contains(unit.position)) {
        throw new IllegalArgumentException("Initial unit overlaps obstacle at " + unit.position);
      }
      if (unit.position.equals(attackerBasePosition) || unit.position.equals(defenderBasePosition)) {
        throw new IllegalArgumentException("Initial unit overlaps base at " + unit.position);
      }
      if (outpostSet.contains(unit.position)) {
        throw new IllegalArgumentException("Initial unit overlaps outpost at " + unit.position);
      }
    }
  }

  private void ensureInside(GridPosition position, String kind) {
    if (position == null) {
      throw new IllegalArgumentException("Null position for " + kind);
    }
    if (position.x() < 0 || position.x() >= width || position.y() < 0 || position.y() >= height) {
      throw new IllegalArgumentException("Out-of-bounds " + kind + " position: " + position);
    }
  }
}
