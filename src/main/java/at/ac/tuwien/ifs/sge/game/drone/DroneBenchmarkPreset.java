package at.ac.tuwien.ifs.sge.game.drone;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.EnumMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.stream.Collectors;

public enum DroneBenchmarkPreset {
  DEFAULT("default"),
  PLAYABLE("playable"),
  COMPETITION_V1("competition-v1"),
  THESIS_V1("thesis-v1"),
  ASYMMETRY_LOW("asymmetry-low"),
  ASYMMETRY_MEDIUM("asymmetry-medium"),
  ASYMMETRY_HIGH("asymmetry-high"),
  LARGE_30X18("large-30x18");

  private static final long LARGE_PRESET_SEED = 20260104L;

  private final String id;

  DroneBenchmarkPreset(String id) {
    this.id = id;
  }

  public String id() {
    return id;
  }

  public DroneConfiguration configuration() {
    switch (this) {
      case DEFAULT:
        return DroneConfiguration.defaultConfiguration();
      case PLAYABLE:
        return DroneConfiguration.playableAgentConfiguration();
      case COMPETITION_V1:
        return officialPreset(3, 4, 8, 8);
      case THESIS_V1:
        return officialPreset(3, 4, 8, 10);
      case ASYMMETRY_LOW:
        return officialPreset(2, 4, 7, 10);
      case ASYMMETRY_MEDIUM:
        return officialPreset(3, 4, 8, 10);
      case ASYMMETRY_HIGH:
        return officialPreset(3, 5, 9, 10);
      case LARGE_30X18:
        return DroneScenarioGenerator.generate(
            30,
            18,
            LARGE_PRESET_SEED,
            4,
            12,
            18,
            DroneConfiguration.DEFAULT_MAX_ROUNDS,
            DroneConfiguration.DEFAULT_ATTACKER_TURN_ENERGY,
            5,
            DroneConfiguration.DEFAULT_OUTPOST_ENERGY_BONUS,
            18,
            10,
            4,
            DroneConfiguration.OFFICIAL_NO_PROGRESS_ROUND_LIMIT,
            largePresetUnitRules());
      default:
        throw new IllegalStateException("Unhandled preset: " + this);
    }
  }

  public static DroneBenchmarkPreset fromId(String id) {
    String normalized = normalize(id);
    for (DroneBenchmarkPreset preset : values()) {
      if (preset.id.equals(normalized)) {
        return preset;
      }
    }
    throw new IllegalArgumentException(
        "Unsupported preset: " + id + ". Supported presets: " + ids());
  }

  public static List<String> ids() {
    return Arrays.stream(values()).map(DroneBenchmarkPreset::id).collect(Collectors.toList());
  }

  private static DroneConfiguration compactPreset(int outpostCount, int defenderEnergy,
      int outpostBonus, int defenderBaseHp, int outpostHp, int unitCap, int attackerBaseHp,
      int attackerEnergy, int guardianCost) {
    int width = DroneConfiguration.DEFAULT_WIDTH;
    int height = DroneConfiguration.DEFAULT_HEIGHT;
    int midY = height / 2;
    List<GridPosition> outposts = new ArrayList<>();
    if (outpostCount >= 1) {
      outposts.add(new GridPosition(width - 4, midY));
    }
    if (outpostCount >= 2) {
      outposts.add(new GridPosition(width - 4, height / 4));
    }
    if (outpostCount >= 3) {
      outposts.add(new GridPosition(width - 4, (height * 3) / 4));
    }
    outposts.sort(DroneBenchmarkPreset::comparePositions);

    return new DroneConfiguration(
        width,
        height,
        DroneConfiguration.DEFAULT_MAX_ROUNDS,
        attackerEnergy,
        defenderEnergy,
        outpostBonus,
        attackerBaseHp,
        defenderBaseHp,
        outpostHp,
        DroneConfiguration.DEFAULT_BASIC_ACTION_COST,
        DroneConfiguration.DEFAULT_SABOTAGE_COST,
        DroneConfiguration.DEFAULT_SHIELD_COST,
        DroneConfiguration.DEFAULT_FORTIFY_COST,
        DroneConfiguration.DEFAULT_JAM_AREA_COST,
        DroneConfiguration.DEFAULT_OUTPOST_DISABLE_DEFENDER_TURNS,
        DroneConfiguration.DEFAULT_FORTIFY_OPPONENT_TURNS,
        DroneConfiguration.DEFAULT_JAM_AREA_OPPONENT_TURNS,
        DroneConfiguration.DEFAULT_JAM_RADIUS,
        unitCap,
        compactPresetUnitRules(guardianCost),
        new GridPosition(0, midY),
        new GridPosition(width - 1, midY),
        Collections.emptyList(),
        outposts,
        defaultInitialUnits(width, height)
    );
  }

  private static DroneConfiguration officialPreset(int outpostCount, int defenderEnergy,
      int defenderBaseHp, int unitCap) {
    int width = 10;
    int height = 8;
    int midY = height / 2;
    List<GridPosition> allOutposts = List.of(
        new GridPosition(6, 2),
        new GridPosition(6, 4),
        new GridPosition(6, 6)
    );
    List<GridPosition> outposts = new ArrayList<>(allOutposts.subList(0, outpostCount));

    return new DroneConfiguration(
        width,
        height,
        DroneConfiguration.DEFAULT_MAX_ROUNDS,
        DroneConfiguration.DEFAULT_ATTACKER_TURN_ENERGY,
        defenderEnergy,
        DroneConfiguration.DEFAULT_OUTPOST_ENERGY_BONUS,
        DroneConfiguration.DEFAULT_ATTACKER_BASE_HP,
        defenderBaseHp,
        3,
        DroneConfiguration.DEFAULT_BASIC_ACTION_COST,
        DroneConfiguration.DEFAULT_SABOTAGE_COST,
        DroneConfiguration.DEFAULT_SHIELD_COST,
        DroneConfiguration.DEFAULT_FORTIFY_COST,
        DroneConfiguration.DEFAULT_JAM_AREA_COST,
        DroneConfiguration.DEFAULT_OUTPOST_DISABLE_DEFENDER_TURNS,
        DroneConfiguration.DEFAULT_FORTIFY_OPPONENT_TURNS,
        DroneConfiguration.DEFAULT_JAM_AREA_OPPONENT_TURNS,
        DroneConfiguration.DEFAULT_JAM_RADIUS,
        unitCap,
        DroneConfiguration.OFFICIAL_NO_PROGRESS_ROUND_LIMIT,
        officialUnitRules(),
        new GridPosition(0, midY),
        new GridPosition(width - 1, midY),
        officialObstacles(),
        outposts,
        officialInitialUnits(width, height)
    );
  }

  private static List<GridPosition> officialObstacles() {
    return List.of(
        new GridPosition(3, 1),
        new GridPosition(3, 6),
        new GridPosition(4, 3),
        new GridPosition(4, 5),
        new GridPosition(5, 1),
        new GridPosition(5, 6)
    );
  }

  private static List<DroneConfiguration.InitialUnitPlacement> officialInitialUnits(int width, int height) {
    int midY = height / 2;
    List<DroneConfiguration.InitialUnitPlacement> units = new ArrayList<>();
    units.add(new DroneConfiguration.InitialUnitPlacement(DroneUnitType.STRIKER, new GridPosition(1, midY - 1)));
    units.add(new DroneConfiguration.InitialUnitPlacement(DroneUnitType.SABOTEUR, new GridPosition(1, midY)));
    units.add(new DroneConfiguration.InitialUnitPlacement(DroneUnitType.ESCORT, new GridPosition(1, midY + 1)));
    units.add(new DroneConfiguration.InitialUnitPlacement(DroneUnitType.INTERCEPTOR, new GridPosition(width - 2, midY - 2)));
    units.add(new DroneConfiguration.InitialUnitPlacement(DroneUnitType.GUARDIAN, new GridPosition(width - 2, midY - 1)));
    units.add(new DroneConfiguration.InitialUnitPlacement(DroneUnitType.JAMMER, new GridPosition(width - 2, midY + 1)));
    units.add(new DroneConfiguration.InitialUnitPlacement(DroneUnitType.INTERCEPTOR, new GridPosition(width - 2, midY + 2)));
    return units;
  }

  private static List<DroneConfiguration.InitialUnitPlacement> defaultInitialUnits(int width, int height) {
    int midY = height / 2;
    List<DroneConfiguration.InitialUnitPlacement> units = new ArrayList<>();
    units.add(new DroneConfiguration.InitialUnitPlacement(DroneUnitType.STRIKER, new GridPosition(1, midY - 1)));
    units.add(new DroneConfiguration.InitialUnitPlacement(DroneUnitType.SABOTEUR, new GridPosition(1, midY)));
    units.add(new DroneConfiguration.InitialUnitPlacement(DroneUnitType.ESCORT, new GridPosition(1, midY + 1)));
    units.add(new DroneConfiguration.InitialUnitPlacement(DroneUnitType.INTERCEPTOR, new GridPosition(width - 2, midY - 2)));
    units.add(new DroneConfiguration.InitialUnitPlacement(DroneUnitType.INTERCEPTOR, new GridPosition(width - 2, midY + 2)));
    units.add(new DroneConfiguration.InitialUnitPlacement(DroneUnitType.GUARDIAN, new GridPosition(width - 2, midY - 1)));
    units.add(new DroneConfiguration.InitialUnitPlacement(DroneUnitType.JAMMER, new GridPosition(width - 2, midY + 1)));
    return units;
  }

  private static Map<DroneUnitType, DroneConfiguration.UnitRules> compactPresetUnitRules(int guardianCost) {
    Map<DroneUnitType, DroneConfiguration.UnitRules> rules =
        new EnumMap<>(DroneConfiguration.defaultUnitRules());
    rules.put(DroneUnitType.STRIKER, new DroneConfiguration.UnitRules(2, 2, 4, 1, 3));
    rules.put(DroneUnitType.GUARDIAN, new DroneConfiguration.UnitRules(4, 1, guardianCost, 1, 1));
    return rules;
  }

  private static Map<DroneUnitType, DroneConfiguration.UnitRules> largePresetUnitRules() {
    Map<DroneUnitType, DroneConfiguration.UnitRules> rules =
        new EnumMap<>(DroneConfiguration.defaultUnitRules());
    rules.put(DroneUnitType.STRIKER, new DroneConfiguration.UnitRules(2, 3, 4, 1, 3));
    rules.put(DroneUnitType.SABOTEUR, new DroneConfiguration.UnitRules(1, 4, 3, 1, 1));
    rules.put(DroneUnitType.INTERCEPTOR, new DroneConfiguration.UnitRules(2, 3, 4, 1, 1));
    rules.put(DroneUnitType.GUARDIAN, new DroneConfiguration.UnitRules(4, 2, 6, 1, 1));
    rules.put(DroneUnitType.JAMMER, new DroneConfiguration.UnitRules(2, 2, 4, 1, 1));
    return rules;
  }

  private static Map<DroneUnitType, DroneConfiguration.UnitRules> officialUnitRules() {
    Map<DroneUnitType, DroneConfiguration.UnitRules> rules =
        new EnumMap<>(DroneConfiguration.defaultUnitRules());
    rules.put(DroneUnitType.STRIKER, new DroneConfiguration.UnitRules(2, 2, 4, 1, 3));
    rules.put(DroneUnitType.GUARDIAN, new DroneConfiguration.UnitRules(4, 1, 6, 1, 1));
    return rules;
  }

  private static int comparePositions(GridPosition left, GridPosition right) {
    int compare = Integer.compare(left.x(), right.x());
    return compare != 0 ? compare : Integer.compare(left.y(), right.y());
  }

  private static String normalize(String id) {
    return id.trim().toLowerCase(Locale.ROOT).replace('_', '-');
  }
}
