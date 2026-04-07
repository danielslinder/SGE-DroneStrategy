package at.ac.tuwien.ifs.sge.game.drone;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import org.junit.jupiter.api.Test;

class DroneAgentReadinessTest {

  @Test
  void actionSetUsesStableComparatorOrdering() {
    DroneTactics game = new DroneTactics(DroneTestFixtures.stressFixture());
    List<DroneAction> actions = new ArrayList<>(game.getPossibleActions());
    List<DroneAction> sorted = new ArrayList<>(actions);
    sorted.sort(DroneAction.STABLE_ORDER);

    assertEquals(sorted, actions);
    assertFalse(actions.isEmpty());
  }

  @Test
  void cloneAndBoardCopyKeepStateHashAndStayIsolated() {
    DroneTactics original = new DroneTactics(DroneTestFixtures.smallFixture());
    DroneTactics cloned = new DroneTactics(original);

    assertEquals(original.stateHash(), cloned.stateHash());
    assertEquals(original.getBoard().stateHash(), cloned.getBoard().stateHash());

    DroneAction action = original.getPossibleActions().iterator().next();
    DroneTactics next = (DroneTactics) cloned.doAction(action);

    assertNotEquals(original.stateHash(), next.stateHash());
    assertEquals(original.stateHash(), cloned.stateHash());
  }

  @Test
  void playoutBenchmarkSmoke() {
    final int playouts = 50;
    final int maxSteps = 160;
    Random random = new Random(20260325L);

    long start = System.nanoTime();
    int totalSteps = 0;
    for (int i = 0; i < playouts; i++) {
      DroneTactics game = new DroneTactics(DroneTestFixtures.stressFixture());
      int steps = 0;
      while (!game.isGameOver() && steps < maxSteps) {
        List<DroneAction> actions = new ArrayList<>(game.getPossibleActions());
        assertFalse(actions.isEmpty());
        DroneAction action = actions.get(random.nextInt(actions.size()));
        game = (DroneTactics) game.doAction(action);
        steps++;
      }
      totalSteps += steps;
      assertTrue(steps > 0);
    }
    long elapsedNanos = System.nanoTime() - start;
    double elapsedMillis = elapsedNanos / 1_000_000.0;
    double stepsPerSecond = (totalSteps * 1_000.0) / elapsedMillis;

    System.out.printf("Playout benchmark: %d playouts, %d total steps, %.2f ms, %.1f steps/s%n",
        playouts, totalSteps, elapsedMillis, stepsPerSecond);
    assertTrue(totalSteps > 0);
  }
}
