package at.ac.tuwien.ifs.sge.game.drone;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Queue;
import java.util.Random;
import java.util.Set;

final class DroneScenarioGenerator {

  private static final int OUTPOST_COUNT = 3;
  private static final int MAX_ATTEMPTS = 100;

  private DroneScenarioGenerator() {
  }

  static DroneConfiguration generate(int width, int height, long seed) {
    return generate(width, height, seed, OUTPOST_COUNT, obstacleCount(width, height),
        DroneConfiguration.DEFAULT_UNIT_CAP_PER_PLAYER, DroneConfiguration.DEFAULT_MAX_ROUNDS,
        DroneConfiguration.DEFAULT_ATTACKER_TURN_ENERGY,
        DroneConfiguration.DEFAULT_DEFENDER_BASE_TURN_ENERGY,
        DroneConfiguration.DEFAULT_OUTPOST_ENERGY_BONUS,
        DroneConfiguration.DEFAULT_ATTACKER_BASE_HP,
        DroneConfiguration.DEFAULT_DEFENDER_BASE_HP,
        DroneConfiguration.DEFAULT_OUTPOST_HP,
        DroneConfiguration.defaultUnitRules());
  }

  static DroneConfiguration generate(int width, int height, long seed, int outpostCount,
      int obstacleCount, int unitCapPerPlayer, int maxRounds, int attackerEnergy,
      int defenderEnergy, int outpostEnergyBonus, int attackerBaseHp, int defenderBaseHp,
      int outpostHp, java.util.Map<DroneUnitType, DroneConfiguration.UnitRules> unitRules) {
    return generate(width, height, seed, outpostCount, obstacleCount, unitCapPerPlayer, maxRounds,
        attackerEnergy, defenderEnergy, outpostEnergyBonus, attackerBaseHp, defenderBaseHp,
        outpostHp, DroneConfiguration.DEFAULT_NO_PROGRESS_ROUND_LIMIT, unitRules);
  }

  static DroneConfiguration generate(int width, int height, long seed, int outpostCount,
      int obstacleCount, int unitCapPerPlayer, int maxRounds, int attackerEnergy,
      int defenderEnergy, int outpostEnergyBonus, int attackerBaseHp, int defenderBaseHp,
      int outpostHp, int noProgressRoundLimit,
      java.util.Map<DroneUnitType, DroneConfiguration.UnitRules> unitRules) {
    if (width < 4 || height < 3) {
      throw new IllegalArgumentException("Board size too small: " + width + "x" + height);
    }
    Random random = new Random(seed);
    GridPosition attackerBase = new GridPosition(0, height / 2);
    GridPosition defenderBase = new GridPosition(width - 1, height / 2);

    for (int attempt = 0; attempt < MAX_ATTEMPTS; attempt++) {
      List<GridPosition> outposts = selectOutposts(width, height, attackerBase, defenderBase, outpostCount, random);
      List<DroneConfiguration.InitialUnitPlacement> units =
          selectInitialUnits(width, height, attackerBase, defenderBase, outposts, random);
      List<GridPosition> obstacles = selectObstacles(width, height, attackerBase, defenderBase, outposts, units,
          obstacleCount, random);

      if (hasCrossBoardPath(width, height, obstacles, outposts, attackerBase, defenderBase)) {
        return new DroneConfiguration(
            width,
            height,
            maxRounds,
            attackerEnergy,
            defenderEnergy,
            outpostEnergyBonus,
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
            unitCapPerPlayer,
            noProgressRoundLimit,
            unitRules,
            attackerBase,
            defenderBase,
            obstacles,
            outposts,
            units
        );
      }
    }

    throw new IllegalArgumentException(
        "Unable to generate Drone Tactics scenario for seed=" + seed + " and size=" + width + "x" + height);
  }

  private static List<GridPosition> selectOutposts(int width, int height, GridPosition attackerBase,
      GridPosition defenderBase, int outpostCount, Random random) {
    List<GridPosition> candidates = outpostCandidates(width, height, attackerBase, defenderBase, true);
    if (candidates.size() < outpostCount) {
      candidates = outpostCandidates(width, height, attackerBase, defenderBase, false);
    }
    if (candidates.size() < outpostCount) {
      throw new IllegalArgumentException("Not enough valid outpost cells for " + width + "x" + height);
    }
    Collections.shuffle(candidates, random);
    return sortedCopy(candidates.subList(0, outpostCount));
  }

  private static List<GridPosition> outpostCandidates(int width, int height, GridPosition attackerBase,
      GridPosition defenderBase, boolean interiorRowsOnly) {
    List<GridPosition> candidates = new ArrayList<>();
    int minY = interiorRowsOnly ? 1 : 0;
    int maxY = interiorRowsOnly ? height - 2 : height - 1;
    if (minY > maxY) {
      return candidates;
    }
    for (int x = width / 2; x < width - 2; x++) {
      for (int y = minY; y <= maxY; y++) {
        GridPosition candidate = new GridPosition(x, y);
        if (!candidate.equals(attackerBase) && !candidate.equals(defenderBase)) {
          candidates.add(candidate);
        }
      }
    }
    return candidates;
  }

  private static List<DroneConfiguration.InitialUnitPlacement> selectInitialUnits(int width, int height,
      GridPosition attackerBase, GridPosition defenderBase, List<GridPosition> outposts, Random random) {
    List<GridPosition> attackerCells = spawnCandidates(width, height, DronePlayer.ATTACKER, attackerBase,
        defenderBase, outposts);
    List<GridPosition> defenderCells = spawnCandidates(width, height, DronePlayer.DEFENDER, attackerBase,
        defenderBase, outposts);
    Collections.shuffle(attackerCells, random);
    Collections.shuffle(defenderCells, random);

    DroneUnitType[] attackerUnits = {
        DroneUnitType.STRIKER,
        DroneUnitType.SABOTEUR,
        DroneUnitType.ESCORT
    };
    DroneUnitType[] defenderUnits = {
        DroneUnitType.INTERCEPTOR,
        DroneUnitType.INTERCEPTOR,
        DroneUnitType.GUARDIAN,
        DroneUnitType.JAMMER
    };
    if (attackerCells.size() < attackerUnits.length || defenderCells.size() < defenderUnits.length) {
      throw new IllegalArgumentException("Not enough valid spawn cells for " + width + "x" + height);
    }

    List<DroneConfiguration.InitialUnitPlacement> units = new ArrayList<>();
    for (int i = 0; i < attackerUnits.length; i++) {
      units.add(new DroneConfiguration.InitialUnitPlacement(attackerUnits[i], attackerCells.get(i)));
    }
    for (int i = 0; i < defenderUnits.length; i++) {
      units.add(new DroneConfiguration.InitialUnitPlacement(defenderUnits[i], defenderCells.get(i)));
    }
    return units;
  }

  private static List<GridPosition> spawnCandidates(int width, int height, DronePlayer player,
      GridPosition attackerBase, GridPosition defenderBase, List<GridPosition> outposts) {
    List<GridPosition> candidates = new ArrayList<>();
    int minX = player == DronePlayer.ATTACKER ? 0 : width - 2;
    int maxX = player == DronePlayer.ATTACKER ? 1 : width - 1;
    Set<GridPosition> reserved = new HashSet<>(outposts);
    reserved.add(attackerBase);
    reserved.add(defenderBase);
    for (int x = minX; x <= maxX; x++) {
      for (int y = 0; y < height; y++) {
        GridPosition candidate = new GridPosition(x, y);
        if (!reserved.contains(candidate)) {
          candidates.add(candidate);
        }
      }
    }
    return candidates;
  }

  private static List<GridPosition> selectObstacles(int width, int height, GridPosition attackerBase,
      GridPosition defenderBase, List<GridPosition> outposts,
      List<DroneConfiguration.InitialUnitPlacement> units, int requestedObstacleCount, Random random) {
    Set<GridPosition> reserved = new HashSet<>(outposts);
    reserved.add(attackerBase);
    reserved.add(defenderBase);
    for (DroneConfiguration.InitialUnitPlacement unit : units) {
      reserved.add(unit.position());
    }

    List<GridPosition> candidates = new ArrayList<>();
    for (int x = 2; x < width - 2; x++) {
      for (int y = 0; y < height; y++) {
        GridPosition candidate = new GridPosition(x, y);
        if (!reserved.contains(candidate)) {
          candidates.add(candidate);
        }
      }
    }
    int obstacleCount = Math.min(requestedObstacleCount, candidates.size());
    return sortedCopy(generateMountainObstacles(candidates, obstacleCount, random));
  }

  private static Set<GridPosition> generateMountainObstacles(List<GridPosition> candidates, int obstacleCount,
      Random random) {
    Set<GridPosition> candidateSet = new HashSet<>(candidates);
    Set<GridPosition> obstacles = new LinkedHashSet<>();
    int featureCount = Math.max(1, Math.min(4, obstacleCount / 5 + 1));
    int attempts = 0;

    while (obstacles.size() < obstacleCount && attempts < obstacleCount * 20) {
      attempts++;
      GridPosition seed = candidates.get(random.nextInt(candidates.size()));
      if (obstacles.contains(seed)) {
        continue;
      }
      int remaining = obstacleCount - obstacles.size();
      int targetSize = Math.min(remaining, Math.max(3, obstacleCount / featureCount + random.nextInt(3)));
      if (random.nextBoolean()) {
        growBlob(seed, targetSize, candidateSet, obstacles, random);
      } else {
        growRidge(seed, targetSize, candidateSet, obstacles, random);
      }
    }

    List<GridPosition> shuffledCandidates = new ArrayList<>(candidates);
    Collections.shuffle(shuffledCandidates, random);
    for (GridPosition candidate : shuffledCandidates) {
      if (obstacles.size() >= obstacleCount) {
        break;
      }
      obstacles.add(candidate);
    }
    return obstacles;
  }

  private static void growBlob(GridPosition seed, int targetSize, Set<GridPosition> candidates,
      Set<GridPosition> obstacles, Random random) {
    List<GridPosition> frontier = new ArrayList<>();
    int targetTotal = obstacles.size() + targetSize;
    obstacles.add(seed);
    frontier.add(seed);

    while (!frontier.isEmpty() && obstacles.size() < targetTotal) {
      GridPosition origin = frontier.get(random.nextInt(frontier.size()));
      List<GridPosition> neighbors = shuffledNeighbors(origin, random);
      boolean expanded = false;
      for (GridPosition neighbor : neighbors) {
        if (candidates.contains(neighbor) && obstacles.add(neighbor)) {
          frontier.add(neighbor);
          expanded = true;
          break;
        }
      }
      if (!expanded) {
        frontier.remove(origin);
      }
    }
  }

  private static void growRidge(GridPosition seed, int targetSize, Set<GridPosition> candidates,
      Set<GridPosition> obstacles, Random random) {
    int[][] directions = {
        {1, 0},
        {0, 1},
        {1, 1},
        {1, -1}
    };
    int[] direction = directions[random.nextInt(directions.length)];
    GridPosition current = seed;

    for (int i = 0; i < targetSize; i++) {
      if (candidates.contains(current)) {
        obstacles.add(current);
      }
      if (random.nextInt(4) == 0) {
        current = new GridPosition(current.x() + direction[0], current.y() + randomStep(random));
      } else if (random.nextInt(4) == 0) {
        current = new GridPosition(current.x() + randomStep(random), current.y() + direction[1]);
      } else {
        current = new GridPosition(current.x() + direction[0], current.y() + direction[1]);
      }
      if (!candidates.contains(current)) {
        current = seed;
      }
    }
  }

  private static int randomStep(Random random) {
    return random.nextBoolean() ? 1 : -1;
  }

  private static List<GridPosition> shuffledNeighbors(GridPosition origin, Random random) {
    List<GridPosition> neighbors = new ArrayList<>();
    neighbors.add(new GridPosition(origin.x() + 1, origin.y()));
    neighbors.add(new GridPosition(origin.x() - 1, origin.y()));
    neighbors.add(new GridPosition(origin.x(), origin.y() + 1));
    neighbors.add(new GridPosition(origin.x(), origin.y() - 1));
    Collections.shuffle(neighbors, random);
    return neighbors;
  }

  private static int obstacleCount(int width, int height) {
    if (width == DroneConfiguration.DEFAULT_WIDTH && height == DroneConfiguration.DEFAULT_HEIGHT) {
      return 8;
    }
    return Math.max(1, (width * height) / 10);
  }

  private static boolean hasCrossBoardPath(int width, int height, List<GridPosition> obstacles,
      List<GridPosition> outposts, GridPosition attackerBase, GridPosition defenderBase) {
    Set<GridPosition> blocked = new HashSet<>(obstacles);
    blocked.addAll(outposts);
    blocked.add(attackerBase);
    blocked.add(defenderBase);
    boolean[][] visited = new boolean[height][width];
    Queue<GridPosition> queue = new ArrayDeque<>();

    for (int y = 0; y < height; y++) {
      enqueueIfOpen(new GridPosition(1, y), width, height, blocked, visited, queue);
    }

    while (!queue.isEmpty()) {
      GridPosition current = queue.remove();
      if (current.x() == width - 2) {
        return true;
      }
      enqueueIfOpen(new GridPosition(current.x() + 1, current.y()), width, height, blocked, visited, queue);
      enqueueIfOpen(new GridPosition(current.x() - 1, current.y()), width, height, blocked, visited, queue);
      enqueueIfOpen(new GridPosition(current.x(), current.y() + 1), width, height, blocked, visited, queue);
      enqueueIfOpen(new GridPosition(current.x(), current.y() - 1), width, height, blocked, visited, queue);
    }
    return false;
  }

  private static void enqueueIfOpen(GridPosition position, int width, int height, Set<GridPosition> blocked,
      boolean[][] visited, Queue<GridPosition> queue) {
    if (position.x() < 0 || position.x() >= width || position.y() < 0 || position.y() >= height
        || blocked.contains(position) || visited[position.y()][position.x()]) {
      return;
    }
    visited[position.y()][position.x()] = true;
    queue.add(position);
  }

  private static List<GridPosition> sortedCopy(Collection<GridPosition> positions) {
    List<GridPosition> sorted = new ArrayList<>(positions);
    sorted.sort((left, right) -> left.x() != right.x() ? Integer.compare(left.x(), right.x())
        : Integer.compare(left.y(), right.y()));
    return sorted;
  }
}
