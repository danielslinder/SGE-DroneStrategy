package at.ac.tuwien.ifs.sge.game.drone;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Queue;
import java.util.Random;
import java.util.Set;
import org.junit.jupiter.api.Test;

class DroneScenarioRegressionTest {

  @Test
  void fixtureMapsAreDeterministicAndPlayable() {
    DroneTactics smallA = new DroneTactics(DroneTestFixtures.smallFixture());
    DroneTactics smallB = new DroneTactics(DroneTestFixtures.smallFixture());
    assertEquals(new ArrayList<>(smallA.getPossibleActions()), new ArrayList<>(smallB.getPossibleActions()));
    assertFalse(smallA.getPossibleActions().isEmpty());

    DroneTactics defaults = new DroneTactics(DroneTestFixtures.defaultFixture());
    assertFalse(defaults.getPossibleActions().isEmpty());

    DroneTactics stress = new DroneTactics(DroneTestFixtures.stressFixture());
    assertFalse(stress.getPossibleActions().isEmpty());
  }

  @Test
  void defaultConfigurationRemainsFixedEightByEightPreset() {
    DroneConfiguration configuration = DroneConfiguration.defaultConfiguration();

    assertEquals(8, configuration.width());
    assertEquals(8, configuration.height());
    assertEquals(new GridPosition(0, 4), configuration.attackerBasePosition());
    assertEquals(new GridPosition(7, 4), configuration.defenderBasePosition());
    assertTrue(configuration.obstacleCells().isEmpty());
    assertEquals(List.of(
        new GridPosition(4, 2),
        new GridPosition(4, 4),
        new GridPosition(4, 6)
    ), configuration.outpostPositions());
  }

  @Test
  void randomizedConfigurationsAreDeterministicForSameSeed() {
    DroneConfiguration firstConfiguration = DroneConfiguration.randomizedConfiguration(12345L);
    DroneConfiguration secondConfiguration = DroneConfiguration.randomizedConfiguration(12345L);
    DroneTactics firstGame = new DroneTactics(firstConfiguration);
    DroneTactics secondGame = new DroneTactics(secondConfiguration);

    assertEquals(firstConfiguration.obstacleCells(), secondConfiguration.obstacleCells());
    assertEquals(firstConfiguration.outpostPositions(), secondConfiguration.outpostPositions());
    assertInitialUnitsEqual(firstConfiguration.initialUnits(), secondConfiguration.initialUnits());
    assertEquals(new ArrayList<>(firstGame.getPossibleActions()), new ArrayList<>(secondGame.getPossibleActions()));
    assertEquals(firstGame.toTextRepresentation(), secondGame.toTextRepresentation());
    assertEquals(firstGame.stateHash(), secondGame.stateHash());
  }

  @Test
  void randomizedConfigurationsUsuallyDifferForDifferentSeeds() {
    DroneConfiguration first = DroneConfiguration.randomizedConfiguration(12345L);
    DroneConfiguration second = DroneConfiguration.randomizedConfiguration(54321L);

    assertNotEquals(layoutSignature(first), layoutSignature(second));
  }

  @Test
  void randomizedOutpostsStayOnDefenderHalfAndDoNotOverlapBlockedCells() {
    DroneConfiguration configuration = DroneConfiguration.randomizedConfiguration(30, 18, 20260611L);
    Set<GridPosition> occupied = new HashSet<>();
    occupied.add(configuration.attackerBasePosition());
    occupied.add(configuration.defenderBasePosition());
    occupied.addAll(configuration.obstacleCells());

    assertEquals(3, configuration.outpostPositions().size());
    for (GridPosition outpost : configuration.outpostPositions()) {
      assertTrue(outpost.x() >= configuration.width() / 2);
      assertTrue(outpost.x() < configuration.width() - 2);
      assertTrue(occupied.add(outpost));
    }
  }

  @Test
  void randomizedInitialUnitsStayInSpawnZonesAndDoNotOverlapBlockedCells() {
    DroneConfiguration configuration = DroneConfiguration.randomizedConfiguration(30, 18, 20260612L);
    Set<GridPosition> occupied = new HashSet<>();
    occupied.add(configuration.attackerBasePosition());
    occupied.add(configuration.defenderBasePosition());
    occupied.addAll(configuration.obstacleCells());
    occupied.addAll(configuration.outpostPositions());

    assertEquals(7, configuration.initialUnits().size());
    for (DroneConfiguration.InitialUnitPlacement unit : configuration.initialUnits()) {
      if (unit.unitType().owner() == DronePlayer.ATTACKER) {
        assertTrue(unit.position().x() <= 1);
      } else {
        assertTrue(unit.position().x() >= configuration.width() - 2);
      }
      assertTrue(occupied.add(unit.position()));
    }
  }

  @Test
  void randomizedTerrainLeavesTraversableCrossBoardPath() {
    DroneConfiguration configuration = DroneConfiguration.randomizedConfiguration(30, 18, 20260613L);

    assertTrue(hasCrossBoardPath(configuration));
  }

  @Test
  void randomizedTerrainCreatesMountainLikeObstacleClusters() {
    DroneConfiguration configuration = DroneConfiguration.randomizedConfiguration(30, 18, 20260614L);

    assertTrue(configuration.obstacleCells().size() >= 10);
    assertTrue(largestObstacleComponent(configuration.obstacleCells()) >= 4);
    assertTrue(isolatedObstacleCount(configuration.obstacleCells()) * 2 <= configuration.obstacleCells().size());
  }

  @Test
  void sgeRandomBoardStringUsesSeededConfiguration() {
    DroneTactics first = new DroneTactics("random:8675309", 2);
    DroneTactics second = new DroneTactics("random:8675309", 2);
    DroneTactics different = new DroneTactics("random:8675310", 2);

    assertEquals(first.toTextRepresentation(), second.toTextRepresentation());
    assertNotEquals(first.toTextRepresentation(), different.toTextRepresentation());
  }

  @Test
  void allBenchmarkPresetsArePlayable() {
    for (String presetId : DroneBenchmarkPreset.ids()) {
      DroneTactics game = new DroneTactics("preset:" + presetId, 2);

      assertFalse(game.getPossibleActions().isEmpty(), presetId);
      assertEquals(DronePlayer.ATTACKER.getPlayerId(), game.getCurrentPlayer(), presetId);
    }
  }

  @Test
  void sgePresetBoardStringAndBarePresetIdAreEquivalent() {
    DroneTactics explicit = new DroneTactics("preset:asymmetry-medium", 2);
    DroneTactics bare = new DroneTactics("asymmetry-medium", 2);

    assertEquals(explicit.toTextRepresentation(), bare.toTextRepresentation());
    assertEquals(explicit.stateHash(), bare.stateHash());
  }

  @Test
  void officialCompetitionAndThesisPresetsUseStableStudentFriendlyRules() {
    DroneConfiguration competition = DroneBenchmarkPreset.fromId("competition-v1").configuration();
    DroneConfiguration thesis = DroneBenchmarkPreset.fromId("thesis-v1").configuration();

    assertEquals(10, competition.width());
    assertEquals(8, competition.height());
    assertEquals(8, competition.unitCapPerPlayer());
    assertEquals(DroneConfiguration.OFFICIAL_NO_PROGRESS_ROUND_LIMIT,
        competition.noProgressRoundLimit());
    assertFalse(competition.obstacleCells().isEmpty());

    assertEquals(10, thesis.width());
    assertEquals(8, thesis.height());
    assertEquals(10, thesis.unitCapPerPlayer());
    assertEquals(3, thesis.outpostPositions().size());
    assertEquals(DroneConfiguration.OFFICIAL_NO_PROGRESS_ROUND_LIMIT,
        thesis.noProgressRoundLimit());
  }

  @Test
  void asymmetryPresetsKeepCoreBoardStableAndVaryDefenderStrength() {
    DroneConfiguration low = DroneBenchmarkPreset.fromId("asymmetry-low").configuration();
    DroneConfiguration medium = DroneBenchmarkPreset.fromId("asymmetry-medium").configuration();
    DroneConfiguration high = DroneBenchmarkPreset.fromId("asymmetry-high").configuration();

    assertEquals(medium.width(), low.width());
    assertEquals(medium.height(), high.height());
    assertEquals(medium.obstacleCells(), low.obstacleCells());
    assertEquals(medium.obstacleCells(), high.obstacleCells());
    assertEquals(2, low.outpostPositions().size());
    assertEquals(3, medium.outpostPositions().size());
    assertEquals(3, high.outpostPositions().size());
    assertTrue(low.defenderBaseHp() < medium.defenderBaseHp());
    assertTrue(medium.defenderBaseHp() < high.defenderBaseHp());
    assertTrue(medium.defenderBaseTurnEnergy() < high.defenderBaseTurnEnergy());
  }

  @Test
  void sgeRandomBoardStringAcceptsExplicitDimensions() {
    DroneTactics game = new DroneTactics("random:42:10:6", 2);

    assertEquals(10, game.getBoard().width());
    assertEquals(6, game.getBoard().height());
    assertFalse(game.getPossibleActions().isEmpty());
  }

  @Test
  void fullTurnSequenceRemainsStable() {
    DroneConfiguration configuration = new DroneConfiguration(
        7,
        4,
        12,
        4,
        4,
        1,
        10,
        8,
        3,
        new GridPosition(0, 1),
        new GridPosition(6, 1),
        List.of(),
        List.of(new GridPosition(4, 2)),
        List.of(
            new DroneConfiguration.InitialUnitPlacement(DroneUnitType.STRIKER, new GridPosition(2, 1)),
            new DroneConfiguration.InitialUnitPlacement(DroneUnitType.INTERCEPTOR, new GridPosition(5, 1))
        )
    );
    DroneTactics game = new DroneTactics(configuration);

    game = (DroneTactics) game.doAction(DroneAction.move(1, new GridPosition(3, 1)));
    game = (DroneTactics) game.doAction(DroneAction.move(2, new GridPosition(4, 1)));
    game = (DroneTactics) game.doAction(DroneAction.attack(1, 2));

    assertEquals(1, game.getBoard().unitHp(2).orElseThrow());
    assertEquals(2, game.getBoard().round());

    game = (DroneTactics) game.doAction(DroneAction.attack(2, 1));
    assertEquals(1, game.getBoard().unitHp(1).orElseThrow());
    assertEquals(3, game.getBoard().round());
    assertEquals(DronePlayer.ATTACKER.getPlayerId(), game.getCurrentPlayer());
  }

  @Test
  void parallelShieldAndFortifyInteractionRegression() {
    DroneConfiguration configuration = new DroneConfiguration(
        8,
        3,
        12,
        4,
        4,
        0,
        10,
        10,
        3,
        new GridPosition(0, 1),
        new GridPosition(7, 1),
        List.of(),
        List.of(),
        List.of(
            new DroneConfiguration.InitialUnitPlacement(DroneUnitType.STRIKER, new GridPosition(3, 1)),
            new DroneConfiguration.InitialUnitPlacement(DroneUnitType.ESCORT, new GridPosition(2, 1)),
            new DroneConfiguration.InitialUnitPlacement(DroneUnitType.GUARDIAN, new GridPosition(4, 1)),
            new DroneConfiguration.InitialUnitPlacement(DroneUnitType.INTERCEPTOR, new GridPosition(3, 2))
        )
    );
    DroneTactics game = new DroneTactics(configuration);

    game = (DroneTactics) game.doAction(DroneAction.shield(2, 1));
    game = (DroneTactics) game.doAction(DroneAction.fortify(3));
    game = (DroneTactics) game.doAction(DroneAction.attack(1, 3));
    assertEquals(4, game.getBoard().unitHp(3).orElseThrow());

    game = (DroneTactics) game.doAction(DroneAction.attack(4, 1));
    assertEquals(1, game.getBoard().unitHp(1).orElseThrow());

    game = (DroneTactics) game.doAction(DroneAction.attack(1, 3));
    assertEquals(4, game.getBoard().unitHp(3).orElseThrow());

    game = (DroneTactics) game.doAction(DroneAction.attack(4, 1));
    assertTrue(game.getBoard().unitHp(1).isEmpty());
  }

  @Test
  void jamAndShieldExpiryRegression() {
    DroneConfiguration configuration = new DroneConfiguration(
        7,
        5,
        12,
        4,
        4,
        1,
        10,
        10,
        3,
        new GridPosition(0, 2),
        new GridPosition(6, 2),
        List.of(),
        List.of(new GridPosition(3, 3)),
        List.of(
            new DroneConfiguration.InitialUnitPlacement(DroneUnitType.SABOTEUR, new GridPosition(2, 2)),
            new DroneConfiguration.InitialUnitPlacement(DroneUnitType.JAMMER, new GridPosition(4, 2))
        )
    );
    DroneTactics game = new DroneTactics(configuration);

    game = (DroneTactics) game.doAction(DroneAction.move(1, new GridPosition(3, 2)));
    game = (DroneTactics) game.doAction(DroneAction.jamArea(2));
    assertTrue(game.getPossibleActions().stream()
        .noneMatch(action -> action.type() == DroneActionType.SABOTAGE_OUTPOST));

    game = (DroneTactics) game.doAction(DroneAction.move(1, new GridPosition(2, 2)));
    game = (DroneTactics) game.doAction(DroneAction.move(2, new GridPosition(5, 2)));
    game = (DroneTactics) game.doAction(DroneAction.move(1, new GridPosition(3, 2)));
    game = (DroneTactics) game.doAction(DroneAction.move(2, new GridPosition(4, 2)));

    assertTrue(game.getPossibleActions().stream()
        .anyMatch(action -> action.type() == DroneActionType.SABOTAGE_OUTPOST));
  }

  @Test
  void outpostCanBeDestroyedWhileDisabledRegression() {
    DroneConfiguration configuration = new DroneConfiguration(
        7,
        4,
        12,
        4,
        4,
        1,
        10,
        10,
        3,
        new GridPosition(0, 1),
        new GridPosition(6, 1),
        List.of(),
        List.of(new GridPosition(3, 2)),
        List.of(
            new DroneConfiguration.InitialUnitPlacement(DroneUnitType.SABOTEUR, new GridPosition(2, 2)),
            new DroneConfiguration.InitialUnitPlacement(DroneUnitType.STRIKER, new GridPosition(3, 1)),
            new DroneConfiguration.InitialUnitPlacement(DroneUnitType.INTERCEPTOR, new GridPosition(5, 1))
        )
    );
    DroneTactics game = new DroneTactics(configuration);

    game = (DroneTactics) game.doAction(DroneAction.sabotageOutpost(1, new GridPosition(3, 2)));
    assertEquals(4, game.getBoard().turnEnergy());

    game = (DroneTactics) game.doAction(DroneAction.move(3, new GridPosition(4, 1)));
    game = (DroneTactics) game.doAction(DroneAction.attackStructure(2, new GridPosition(3, 2)));
    game = (DroneTactics) game.doAction(DroneAction.move(3, new GridPosition(4, 2)));
    game = (DroneTactics) game.doAction(DroneAction.attackStructure(2, new GridPosition(3, 2)));

    String text = game.toTextRepresentation();
    assertTrue(text.contains("state=destroyed"));

    game = (DroneTactics) game.doAction(DroneAction.move(3, new GridPosition(4, 1)));
    assertEquals(4, game.getBoard().turnEnergy());
  }

  @Test
  void stressFixtureRandomRegressionSequence() {
    DroneTactics game = new DroneTactics(DroneTestFixtures.stressFixture());
    Random random = new Random(1337);
    int steps = 0;

    while (!game.isGameOver() && steps < 80) {
      List<DroneAction> actions = new ArrayList<>(game.getPossibleActions());
      game = (DroneTactics) game.doAction(actions.get(random.nextInt(actions.size())));
      steps++;
    }

    assertTrue(steps > 0);
    assertTrue(steps <= 80);
  }

  private static void assertInitialUnitsEqual(List<DroneConfiguration.InitialUnitPlacement> first,
      List<DroneConfiguration.InitialUnitPlacement> second) {
    assertEquals(first.size(), second.size());
    for (int i = 0; i < first.size(); i++) {
      assertEquals(first.get(i).unitType(), second.get(i).unitType());
      assertEquals(first.get(i).position(), second.get(i).position());
    }
  }

  private static String layoutSignature(DroneConfiguration configuration) {
    StringBuilder builder = new StringBuilder();
    builder.append(configuration.obstacleCells()).append('|');
    builder.append(configuration.outpostPositions()).append('|');
    for (DroneConfiguration.InitialUnitPlacement unit : configuration.initialUnits()) {
      builder.append(unit.unitType()).append('@').append(unit.position()).append(';');
    }
    return builder.toString();
  }

  private static boolean hasCrossBoardPath(DroneConfiguration configuration) {
    Set<GridPosition> blocked = new HashSet<>(configuration.obstacleCells());
    blocked.addAll(configuration.outpostPositions());
    blocked.add(configuration.attackerBasePosition());
    blocked.add(configuration.defenderBasePosition());
    boolean[][] visited = new boolean[configuration.height()][configuration.width()];
    Queue<GridPosition> queue = new ArrayDeque<>();

    for (int y = 0; y < configuration.height(); y++) {
      enqueueIfOpen(new GridPosition(1, y), configuration, blocked, visited, queue);
    }

    while (!queue.isEmpty()) {
      GridPosition current = queue.remove();
      if (current.x() == configuration.width() - 2) {
        return true;
      }
      enqueueIfOpen(new GridPosition(current.x() + 1, current.y()), configuration, blocked, visited, queue);
      enqueueIfOpen(new GridPosition(current.x() - 1, current.y()), configuration, blocked, visited, queue);
      enqueueIfOpen(new GridPosition(current.x(), current.y() + 1), configuration, blocked, visited, queue);
      enqueueIfOpen(new GridPosition(current.x(), current.y() - 1), configuration, blocked, visited, queue);
    }
    return false;
  }

  private static void enqueueIfOpen(GridPosition position, DroneConfiguration configuration,
      Set<GridPosition> blocked, boolean[][] visited, Queue<GridPosition> queue) {
    if (position.x() < 0 || position.x() >= configuration.width()
        || position.y() < 0 || position.y() >= configuration.height()
        || blocked.contains(position) || visited[position.y()][position.x()]) {
      return;
    }
    visited[position.y()][position.x()] = true;
    queue.add(position);
  }

  private static int largestObstacleComponent(List<GridPosition> obstacles) {
    Set<GridPosition> unvisited = new HashSet<>(obstacles);
    int largest = 0;
    while (!unvisited.isEmpty()) {
      GridPosition start = unvisited.iterator().next();
      Queue<GridPosition> queue = new ArrayDeque<>();
      queue.add(start);
      unvisited.remove(start);
      int size = 0;

      while (!queue.isEmpty()) {
        GridPosition current = queue.remove();
        size++;
        for (GridPosition neighbor : orthogonalNeighbors(current)) {
          if (unvisited.remove(neighbor)) {
            queue.add(neighbor);
          }
        }
      }
      largest = Math.max(largest, size);
    }
    return largest;
  }

  private static int isolatedObstacleCount(List<GridPosition> obstacles) {
    Set<GridPosition> obstacleSet = new HashSet<>(obstacles);
    int isolated = 0;
    for (GridPosition obstacle : obstacles) {
      boolean hasNeighbor = false;
      for (GridPosition neighbor : orthogonalNeighbors(obstacle)) {
        if (obstacleSet.contains(neighbor)) {
          hasNeighbor = true;
          break;
        }
      }
      if (!hasNeighbor) {
        isolated++;
      }
    }
    return isolated;
  }

  private static List<GridPosition> orthogonalNeighbors(GridPosition position) {
    return List.of(
        new GridPosition(position.x() + 1, position.y()),
        new GridPosition(position.x() - 1, position.y()),
        new GridPosition(position.x(), position.y() + 1),
        new GridPosition(position.x(), position.y() - 1)
    );
  }
}
