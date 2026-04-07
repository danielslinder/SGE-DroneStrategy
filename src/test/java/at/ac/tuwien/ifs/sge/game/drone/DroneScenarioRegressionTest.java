package at.ac.tuwien.ifs.sge.game.drone;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;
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
}
