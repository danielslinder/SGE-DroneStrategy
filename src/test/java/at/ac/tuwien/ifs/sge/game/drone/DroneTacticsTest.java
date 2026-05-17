package at.ac.tuwien.ifs.sge.game.drone;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Set;
import java.util.function.Predicate;
import org.junit.jupiter.api.Test;

class DroneTacticsTest {

  private static DroneConfiguration tinyConfiguration() {
    return new DroneConfiguration(
        6,
        4,
        6,
        4,
        4,
        1,
        10,
        4,
        2,
        new GridPosition(0, 1),
        new GridPosition(5, 1),
        List.of(new GridPosition(2, 3)),
        List.of(new GridPosition(4, 2)),
        List.of(
            new DroneConfiguration.InitialUnitPlacement(DroneUnitType.STRIKER, new GridPosition(1, 1)),
            new DroneConfiguration.InitialUnitPlacement(DroneUnitType.INTERCEPTOR, new GridPosition(4, 1))
        )
    );
  }

  @Test
  void initialStateHasLegalActions() {
    DroneTactics game = new DroneTactics(tinyConfiguration());
    Set<DroneAction> actions = game.getPossibleActions();
    assertFalse(actions.isEmpty());
    assertTrue(actions.stream().anyMatch(action -> action.type() == DroneActionType.MOVE));
  }

  @Test
  void doActionAdvancesTurn() {
    DroneTactics game = new DroneTactics(tinyConfiguration());
    int initialPlayer = game.getCurrentPlayer();
    DroneAction action = game.getPossibleActions().iterator().next();

    DroneTactics next = (DroneTactics) game.doAction(action);

    assertTrue(next.getCurrentPlayer() != initialPlayer);
  }

  @Test
  void actionGenerationIsDeterministic() {
    DroneTactics first = new DroneTactics(tinyConfiguration());
    DroneTactics second = new DroneTactics(tinyConfiguration());

    assertEquals(new ArrayList<>(first.getPossibleActions()), new ArrayList<>(second.getPossibleActions()));
  }

  @Test
  void passIsIllegalWhenOtherActionsExist() {
    DroneTactics game = new DroneTactics(tinyConfiguration());
    assertFalse(game.isValidAction(DroneAction.pass()));
  }

  @Test
  void invalidActionsAreRejected() {
    DroneTactics game = new DroneTactics(tinyConfiguration());

    assertFalse(game.isValidAction(DroneAction.move(1, new GridPosition(5, 1))));
    assertFalse(game.isValidAction(DroneAction.move(1, new GridPosition(4, 2))));
    assertFalse(game.isValidAction(DroneAction.produce(DroneUnitType.INTERCEPTOR, new GridPosition(0, 0))));
    assertFalse(game.isValidAction(DroneAction.attack(1, 2)));
    assertThrows(IllegalArgumentException.class, () -> game.doAction(DroneAction.move(1, new GridPosition(5, 1))));
  }

  @Test
  void energyResetsPerTurnWithoutCarryover() {
    DroneTactics game = new DroneTactics(tinyConfiguration());
    assertEquals(4, game.getBoard().turnEnergy());

    DroneAction attackerMove = DroneAction.move(1, new GridPosition(2, 1));
    assertTrue(game.isValidAction(attackerMove));
    game = (DroneTactics) game.doAction(attackerMove);

    assertEquals(1, game.getCurrentPlayer());
    assertEquals(5, game.getBoard().turnEnergy());

    DroneAction defenderMove = DroneAction.move(2, new GridPosition(3, 1));
    assertTrue(game.isValidAction(defenderMove));
    game = (DroneTactics) game.doAction(defenderMove);

    assertEquals(0, game.getCurrentPlayer());
    assertEquals(4, game.getBoard().turnEnergy());
  }

  @Test
  void attackerCanDestroyDefenderBase() {
    DroneConfiguration configuration = new DroneConfiguration(
        4,
        3,
        4,
        4,
        4,
        1,
        10,
        2,
        2,
        new GridPosition(0, 1),
        new GridPosition(3, 1),
        List.of(),
        List.of(),
        List.of(new DroneConfiguration.InitialUnitPlacement(DroneUnitType.STRIKER, new GridPosition(2, 1)))
    );
    DroneTactics game = new DroneTactics(configuration);

    DroneAction attackBase = DroneAction.attackStructure(1, new GridPosition(3, 1));
    assertTrue(game.isValidAction(attackBase));
    game = (DroneTactics) game.doAction(attackBase);

    assertTrue(game.isGameOver());
    assertEquals(1D, game.getUtilityValue(0));
    assertEquals(0D, game.getUtilityValue(1));
  }

  @Test
  void defenderWinsWhenMaxRoundsExceeded() {
    DroneConfiguration configuration = new DroneConfiguration(
        4,
        3,
        1,
        0,
        0,
        0,
        10,
        10,
        2,
        new GridPosition(0, 1),
        new GridPosition(3, 1),
        List.of(),
        List.of(),
        List.of()
    );
    DroneTactics game = new DroneTactics(configuration);

    assertEquals(Set.of(DroneAction.pass()), game.getPossibleActions());
    game = (DroneTactics) game.doAction(DroneAction.pass());
    assertEquals(Set.of(DroneAction.pass()), game.getPossibleActions());
    game = (DroneTactics) game.doAction(DroneAction.pass());

    assertTrue(game.isGameOver());
    assertEquals(0D, game.getUtilityValue(0));
    assertEquals(1D, game.getUtilityValue(1));
  }

  @Test
  void smallPresetIsUsable() {
    DroneTactics game = new DroneTactics(DroneConfiguration.smallTestConfiguration());
    assertFalse(game.getPossibleActions().isEmpty());
    assertFalse(game.isGameOver());
  }

  @Test
  void configurationRejectsOverlappingPositions() {
    assertThrows(IllegalArgumentException.class, () -> new DroneConfiguration(
        6,
        4,
        6,
        4,
        4,
        1,
        10,
        4,
        2,
        new GridPosition(0, 1),
        new GridPosition(5, 1),
        List.of(new GridPosition(1, 1)),
        List.of(new GridPosition(4, 2)),
        List.of(new DroneConfiguration.InitialUnitPlacement(DroneUnitType.STRIKER, new GridPosition(1, 1)))
    ));
  }

  @Test
  void configurationRejectsInvalidRuleParameters() {
    assertThrows(IllegalArgumentException.class, () -> new DroneConfiguration(
        6,
        4,
        6,
        4,
        4,
        1,
        10,
        4,
        2,
        0,
        2,
        2,
        1,
        2,
        2,
        2,
        2,
        2,
        Map.copyOf(DroneConfiguration.defaultUnitRules()),
        new GridPosition(0, 1),
        new GridPosition(5, 1),
        List.of(),
        List.of(),
        List.of()
    ));
  }

  @Test
  void configurationRequiresRulesForAllUnitTypes() {
    Map<DroneUnitType, DroneConfiguration.UnitRules> partialRules = Map.of(
        DroneUnitType.STRIKER, new DroneConfiguration.UnitRules(2, 2, 4, 1, 2)
    );

    assertThrows(IllegalArgumentException.class, () -> new DroneConfiguration(
        6,
        4,
        6,
        4,
        4,
        1,
        10,
        4,
        2,
        1,
        2,
        2,
        1,
        2,
        2,
        2,
        2,
        2,
        partialRules,
        new GridPosition(0, 1),
        new GridPosition(5, 1),
        List.of(),
        List.of(),
        List.of()
    ));
  }

  @Test
  void textRepresentationContainsDetailedStatusBlock() {
    DroneTactics game = new DroneTactics(tinyConfiguration());
    String text = game.toTextRepresentation();

    assertTrue(text.contains("=== STATUS ==="));
    assertTrue(text.contains("Attacker Energy:"));
    assertTrue(text.contains("Defender Energy:"));
    assertTrue(text.contains("Turn Energy:"));
    assertTrue(text.contains("Outposts:"));
    assertTrue(text.contains("Attacker Units:"));
    assertTrue(text.contains("Defender Units:"));
    assertTrue(text.contains("Winner:"));
  }

  @Test
  void sabotageDisablesOutpostForTwoDefenderTurns() {
    DroneConfiguration configuration = new DroneConfiguration(
        6,
        4,
        10,
        4,
        4,
        1,
        10,
        10,
        3,
        new GridPosition(0, 1),
        new GridPosition(5, 1),
        List.of(),
        List.of(new GridPosition(2, 1)),
        List.of(
            new DroneConfiguration.InitialUnitPlacement(DroneUnitType.SABOTEUR, new GridPosition(1, 1)),
            new DroneConfiguration.InitialUnitPlacement(DroneUnitType.INTERCEPTOR, new GridPosition(4, 1))
        )
    );
    DroneTactics game = new DroneTactics(configuration);

    game = (DroneTactics) game.doAction(DroneAction.sabotageOutpost(1, new GridPosition(2, 1)));
    assertEquals(4, game.getBoard().turnEnergy());

    game = (DroneTactics) game.doAction(selectAction(game, action -> action.type() == DroneActionType.MOVE));
    game = (DroneTactics) game.doAction(selectAction(game, action -> action.type() == DroneActionType.MOVE));
    assertEquals(4, game.getBoard().turnEnergy());

    game = (DroneTactics) game.doAction(selectAction(game, action -> action.type() == DroneActionType.MOVE));
    game = (DroneTactics) game.doAction(selectAction(game, action -> action.type() == DroneActionType.MOVE));
    assertEquals(5, game.getBoard().turnEnergy());
  }

  @Test
  void shieldReducesNextIncomingDamageThenExpires() {
    DroneConfiguration configuration = new DroneConfiguration(
        6,
        4,
        10,
        4,
        4,
        0,
        10,
        10,
        3,
        new GridPosition(0, 1),
        new GridPosition(5, 1),
        List.of(),
        List.of(),
        List.of(
            new DroneConfiguration.InitialUnitPlacement(DroneUnitType.ESCORT, new GridPosition(1, 1)),
            new DroneConfiguration.InitialUnitPlacement(DroneUnitType.STRIKER, new GridPosition(2, 1)),
            new DroneConfiguration.InitialUnitPlacement(DroneUnitType.INTERCEPTOR, new GridPosition(3, 1))
        )
    );
    DroneTactics game = new DroneTactics(configuration);

    game = (DroneTactics) game.doAction(DroneAction.shield(1, 2));
    game = (DroneTactics) game.doAction(DroneAction.attack(3, 2));
    assertEquals(2, game.getBoard().unitHp(2).orElseThrow());

    game = (DroneTactics) game.doAction(selectAction(game, action -> action.type() == DroneActionType.MOVE));
    game = (DroneTactics) game.doAction(DroneAction.attack(3, 2));
    assertEquals(1, game.getBoard().unitHp(2).orElseThrow());
  }

  @Test
  void fortifyReducesDamageForTwoOpponentTurns() {
    DroneConfiguration configuration = new DroneConfiguration(
        6,
        4,
        12,
        4,
        4,
        0,
        10,
        10,
        3,
        new GridPosition(0, 1),
        new GridPosition(5, 1),
        List.of(),
        List.of(),
        List.of(
            new DroneConfiguration.InitialUnitPlacement(DroneUnitType.STRIKER, new GridPosition(1, 1)),
            new DroneConfiguration.InitialUnitPlacement(DroneUnitType.GUARDIAN, new GridPosition(3, 1)),
            new DroneConfiguration.InitialUnitPlacement(DroneUnitType.INTERCEPTOR, new GridPosition(5, 3))
        )
    );
    DroneTactics game = new DroneTactics(configuration);

    game = (DroneTactics) game.doAction(DroneAction.move(1, new GridPosition(2, 1)));
    game = (DroneTactics) game.doAction(DroneAction.fortify(2));

    game = (DroneTactics) game.doAction(DroneAction.attack(1, 2));
    assertEquals(4, game.getBoard().unitHp(2).orElseThrow());

    game = (DroneTactics) game.doAction(selectAction(game, action -> action.type() == DroneActionType.MOVE
        && Integer.valueOf(3).equals(action.actorUnitId())));
    game = (DroneTactics) game.doAction(DroneAction.attack(1, 2));
    assertEquals(4, game.getBoard().unitHp(2).orElseThrow());

    game = (DroneTactics) game.doAction(selectAction(game, action -> action.type() == DroneActionType.MOVE
        && Integer.valueOf(3).equals(action.actorUnitId())));
    game = (DroneTactics) game.doAction(DroneAction.attack(1, 2));
    assertEquals(3, game.getBoard().unitHp(2).orElseThrow());
  }

  @Test
  void jamAreaBlocksSpecialAbilitiesButNotBasicActions() {
    DroneConfiguration configuration = new DroneConfiguration(
        7,
        5,
        10,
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

    Set<DroneAction> actions = game.getPossibleActions();
    assertTrue(actions.stream().noneMatch(action -> action.type() == DroneActionType.SABOTAGE_OUTPOST));
    assertTrue(actions.stream().anyMatch(action -> action.type() == DroneActionType.MOVE
        || action.type() == DroneActionType.ATTACK
        || action.type() == DroneActionType.ATTACK_STRUCTURE));
  }

  @Test
  void randomSelfPlaySmokeTestTerminates() {
    DroneTactics game = new DroneTactics();
    Random random = new Random(0);
    int steps = 0;

    while (!game.isGameOver() && steps < 200) {
      List<DroneAction> actions = new ArrayList<>(game.getPossibleActions());
      assertFalse(actions.isEmpty());
      DroneAction action = actions.get(random.nextInt(actions.size()));
      assertTrue(game.isValidAction(action));
      game = (DroneTactics) game.doAction(action);
      steps++;
    }

    assertTrue(game.isGameOver());
    assertTrue(steps <= 200);
    assertNotNull(game.toTextRepresentation());
  }

  private static DroneAction selectAction(DroneTactics game, Predicate<DroneAction> predicate) {
    for (DroneAction action : game.getPossibleActions()) {
      if (predicate.test(action)) {
        return action;
      }
    }
    return game.getPossibleActions().iterator().next();
  }
}
