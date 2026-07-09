package at.ac.tuwien.ifs.sge.game.drone;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.EnumMap;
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
  void movementCannotPassThroughObstacles() {
    DroneConfiguration configuration = new DroneConfiguration(
        5,
        3,
        10,
        4,
        0,
        0,
        10,
        10,
        2,
        new GridPosition(0, 1),
        new GridPosition(4, 1),
        List.of(new GridPosition(2, 1)),
        List.of(),
        List.of(new DroneConfiguration.InitialUnitPlacement(DroneUnitType.STRIKER, new GridPosition(1, 1)))
    );
    DroneTactics game = new DroneTactics(configuration);

    assertFalse(game.isValidAction(DroneAction.move(1, new GridPosition(3, 1))));
  }

  @Test
  void movementCanRouteAroundObstaclesWithinRange() {
    Map<DroneUnitType, DroneConfiguration.UnitRules> rules =
        new EnumMap<>(DroneConfiguration.defaultUnitRules());
    rules.put(DroneUnitType.STRIKER, new DroneConfiguration.UnitRules(2, 3, 4, 1, 2));
    DroneConfiguration configuration = new DroneConfiguration(
        5,
        4,
        10,
        4,
        0,
        0,
        10,
        10,
        2,
        DroneConfiguration.DEFAULT_BASIC_ACTION_COST,
        DroneConfiguration.DEFAULT_SABOTAGE_COST,
        DroneConfiguration.DEFAULT_SHIELD_COST,
        DroneConfiguration.DEFAULT_FORTIFY_COST,
        DroneConfiguration.DEFAULT_JAM_AREA_COST,
        DroneConfiguration.DEFAULT_OUTPOST_DISABLE_DEFENDER_TURNS,
        DroneConfiguration.DEFAULT_FORTIFY_OPPONENT_TURNS,
        DroneConfiguration.DEFAULT_JAM_AREA_OPPONENT_TURNS,
        DroneConfiguration.DEFAULT_JAM_RADIUS,
        DroneConfiguration.DEFAULT_UNIT_CAP_PER_PLAYER,
        rules,
        new GridPosition(0, 1),
        new GridPosition(4, 1),
        List.of(new GridPosition(2, 1)),
        List.of(),
        List.of(new DroneConfiguration.InitialUnitPlacement(DroneUnitType.STRIKER, new GridPosition(1, 1)))
    );
    DroneTactics game = new DroneTactics(configuration);

    assertTrue(game.isValidAction(DroneAction.move(1, new GridPosition(3, 2))));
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
    assertEquals(DroneTerminalReason.DEFENDER_TIMEOUT, game.getBoard().terminalReason().orElseThrow());
    assertTrue(game.getUtilityValue(1) > game.getUtilityValue(0));
    assertTrue(game.getUtilityValue(1) < 1D);
  }

  @Test
  void noProgressAdjudicationEndsStalledOfficialStyleGames() {
    DroneConfiguration configuration = new DroneConfiguration(
        4,
        3,
        10,
        0,
        0,
        0,
        10,
        10,
        2,
        DroneConfiguration.DEFAULT_BASIC_ACTION_COST,
        DroneConfiguration.DEFAULT_SABOTAGE_COST,
        DroneConfiguration.DEFAULT_SHIELD_COST,
        DroneConfiguration.DEFAULT_FORTIFY_COST,
        DroneConfiguration.DEFAULT_JAM_AREA_COST,
        DroneConfiguration.DEFAULT_OUTPOST_DISABLE_DEFENDER_TURNS,
        DroneConfiguration.DEFAULT_FORTIFY_OPPONENT_TURNS,
        DroneConfiguration.DEFAULT_JAM_AREA_OPPONENT_TURNS,
        DroneConfiguration.DEFAULT_JAM_RADIUS,
        DroneConfiguration.DEFAULT_UNIT_CAP_PER_PLAYER,
        1,
        DroneConfiguration.defaultUnitRules(),
        new GridPosition(0, 1),
        new GridPosition(3, 1),
        List.of(),
        List.of(),
        List.of()
    );
    DroneTactics game = new DroneTactics(configuration);

    game = (DroneTactics) game.doAction(DroneAction.pass());
    assertFalse(game.isGameOver());
    game = (DroneTactics) game.doAction(DroneAction.pass());

    assertTrue(game.isGameOver());
    assertEquals(DroneTerminalReason.NO_PROGRESS_ADJUDICATION,
        game.getBoard().terminalReason().orElseThrow());
    assertEquals(2, game.getBoard().pliesSinceProgress());
  }

  @Test
  void progressResetsNoProgressCounter() {
    DroneConfiguration configuration = new DroneConfiguration(
        4,
        3,
        10,
        4,
        0,
        0,
        10,
        10,
        2,
        DroneConfiguration.DEFAULT_BASIC_ACTION_COST,
        DroneConfiguration.DEFAULT_SABOTAGE_COST,
        DroneConfiguration.DEFAULT_SHIELD_COST,
        DroneConfiguration.DEFAULT_FORTIFY_COST,
        DroneConfiguration.DEFAULT_JAM_AREA_COST,
        DroneConfiguration.DEFAULT_OUTPOST_DISABLE_DEFENDER_TURNS,
        DroneConfiguration.DEFAULT_FORTIFY_OPPONENT_TURNS,
        DroneConfiguration.DEFAULT_JAM_AREA_OPPONENT_TURNS,
        DroneConfiguration.DEFAULT_JAM_RADIUS,
        DroneConfiguration.DEFAULT_UNIT_CAP_PER_PLAYER,
        1,
        DroneConfiguration.defaultUnitRules(),
        new GridPosition(0, 0),
        new GridPosition(3, 0),
        List.of(),
        List.of(),
        List.of(
            new DroneConfiguration.InitialUnitPlacement(DroneUnitType.STRIKER, new GridPosition(1, 1)),
            new DroneConfiguration.InitialUnitPlacement(DroneUnitType.INTERCEPTOR, new GridPosition(2, 1))
        )
    );
    DroneTactics game = new DroneTactics(configuration);

    game = (DroneTactics) game.doAction(DroneAction.attack(1, 2));
    assertEquals(0, game.getBoard().pliesSinceProgress());
    game = (DroneTactics) game.doAction(DroneAction.pass());

    assertFalse(game.isGameOver());
    assertEquals(1, game.getBoard().pliesSinceProgress());
  }

  @Test
  void baseDestructionUtilityIsHigherThanTimeoutUtility() {
    DroneConfiguration configuration = new DroneConfiguration(
        4,
        3,
        1,
        4,
        0,
        0,
        10,
        2,
        2,
        new GridPosition(0, 1),
        new GridPosition(3, 1),
        List.of(),
        List.of(),
        List.of(new DroneConfiguration.InitialUnitPlacement(DroneUnitType.STRIKER, new GridPosition(2, 1)))
    );
    DroneTactics baseKill = new DroneTactics(configuration);
    baseKill = (DroneTactics) baseKill.doAction(DroneAction.attackStructure(1, new GridPosition(3, 1)));

    DroneConfiguration timeoutConfiguration = new DroneConfiguration(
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
    DroneTactics timeout = new DroneTactics(timeoutConfiguration);
    timeout = (DroneTactics) timeout.doAction(DroneAction.pass());
    timeout = (DroneTactics) timeout.doAction(DroneAction.pass());

    assertEquals(DroneTerminalReason.ATTACKER_DESTROYED_DEFENDER_BASE,
        baseKill.getBoard().terminalReason().orElseThrow());
    assertEquals(1D, baseKill.getUtilityValue(0));
    assertEquals(DroneTerminalReason.DEFENDER_TIMEOUT, timeout.getBoard().terminalReason().orElseThrow());
    assertTrue(timeout.getUtilityValue(1) < baseKill.getUtilityValue(0));
  }

  @Test
  void smallPresetIsUsable() {
    DroneTactics game = new DroneTactics(DroneConfiguration.smallTestConfiguration());
    assertFalse(game.getPossibleActions().isEmpty());
    assertFalse(game.isGameOver());
  }

  @Test
  void playableAgentPresetUsesSharperStructurePressureAndUnitCap() {
    DroneConfiguration configuration = DroneConfiguration.playableAgentConfiguration();

    assertEquals(7, configuration.defenderBaseHp());
    assertEquals(3, configuration.outpostHp());
    assertEquals(3, configuration.unitStructureDamage(DroneUnitType.STRIKER));
    assertEquals(6, configuration.unitProductionCost(DroneUnitType.GUARDIAN));
    assertEquals(10, configuration.unitCapPerPlayer());
  }

  @Test
  void playableBoardStringUsesPlayablePreset() {
    DroneTactics game = new DroneTactics("playable", 2);

    assertEquals(7, game.getBoard().baseMaxHp(DronePlayer.DEFENDER));
    assertFalse(game.getPossibleActions().isEmpty());
  }

  @Test
  void unitCapPreventsAdditionalProduction() {
    DroneConfiguration configuration = new DroneConfiguration(
        5,
        3,
        12,
        4,
        4,
        0,
        10,
        8,
        3,
        1,
        2,
        2,
        1,
        2,
        2,
        2,
        2,
        2,
        1,
        DroneConfiguration.defaultUnitRules(),
        new GridPosition(0, 1),
        new GridPosition(4, 1),
        List.of(),
        List.of(),
        List.of(new DroneConfiguration.InitialUnitPlacement(DroneUnitType.STRIKER, new GridPosition(1, 1)))
    );
    DroneTactics game = new DroneTactics(configuration);

    assertTrue(game.getPossibleActions().stream()
        .noneMatch(action -> action.type() == DroneActionType.PRODUCE));
    assertFalse(game.isValidAction(DroneAction.produce(DroneUnitType.STRIKER, new GridPosition(0, 0))));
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
    assertTrue(text.contains("Terminal Reason:"));
    assertTrue(text.contains("Plies Since Progress:"));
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
  void disabledOutpostCannotBeSabotagedAgainUntilReactivated() {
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
    game = (DroneTactics) game.doAction(selectAction(game, action -> action.type() == DroneActionType.MOVE));

    assertFalse(game.isValidAction(DroneAction.sabotageOutpost(1, new GridPosition(2, 1))));
    assertTrue(game.getPossibleActions().stream()
        .noneMatch(action -> action.type() == DroneActionType.SABOTAGE_OUTPOST));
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
  void heuristicPrefersAdvancingTowardObjectiveOverSpawnProduction() {
    DroneConfiguration configuration = new DroneConfiguration(
        6,
        3,
        12,
        4,
        4,
        0,
        10,
        8,
        3,
        new GridPosition(0, 1),
        new GridPosition(5, 1),
        List.of(),
        List.of(),
        List.of(new DroneConfiguration.InitialUnitPlacement(DroneUnitType.STRIKER, new GridPosition(1, 1)))
    );
    DroneTactics game = new DroneTactics(configuration);

    DroneTactics advanced = (DroneTactics) game.doAction(DroneAction.move(1, new GridPosition(3, 1)));
    DroneTactics produced = (DroneTactics) game.doAction(DroneAction.produce(DroneUnitType.STRIKER,
        new GridPosition(0, 0)));

    assertTrue(advanced.getHeuristicValue(DronePlayer.ATTACKER.getPlayerId())
        > produced.getHeuristicValue(DronePlayer.ATTACKER.getPlayerId()));
  }

  @Test
  void heuristicRewardsDamagingEnemyBaseAndOutposts() {
    DroneConfiguration configuration = new DroneConfiguration(
        6,
        3,
        12,
        4,
        4,
        1,
        10,
        8,
        4,
        new GridPosition(0, 1),
        new GridPosition(5, 1),
        List.of(),
        List.of(new GridPosition(3, 1)),
        List.of(new DroneConfiguration.InitialUnitPlacement(DroneUnitType.STRIKER, new GridPosition(4, 1)))
    );
    DroneTactics game = new DroneTactics(configuration);
    double initial = game.getHeuristicValue(DronePlayer.ATTACKER.getPlayerId());

    DroneTactics afterBaseHit = (DroneTactics) game.doAction(DroneAction.attackStructure(1, new GridPosition(5, 1)));
    assertTrue(afterBaseHit.getHeuristicValue(DronePlayer.ATTACKER.getPlayerId()) > initial);

    DroneConfiguration outpostConfiguration = new DroneConfiguration(
        6,
        3,
        12,
        4,
        4,
        1,
        10,
        8,
        4,
        new GridPosition(0, 1),
        new GridPosition(5, 1),
        List.of(),
        List.of(new GridPosition(3, 1)),
        List.of(new DroneConfiguration.InitialUnitPlacement(DroneUnitType.STRIKER, new GridPosition(2, 1)))
    );
    DroneTactics outpostGame = new DroneTactics(outpostConfiguration);
    double beforeOutpostHit = outpostGame.getHeuristicValue(DronePlayer.ATTACKER.getPlayerId());
    DroneTactics afterOutpostHit =
        (DroneTactics) outpostGame.doAction(DroneAction.attackStructure(1, new GridPosition(3, 1)));

    assertTrue(afterOutpostHit.getHeuristicValue(DronePlayer.ATTACKER.getPlayerId()) > beforeOutpostHit);
  }

  @Test
  void heuristicRewardsDamagingEnemyUnits() {
    Map<DroneUnitType, DroneConfiguration.UnitRules> rules =
        new EnumMap<>(DroneConfiguration.defaultUnitRules());
    rules.put(DroneUnitType.INTERCEPTOR, new DroneConfiguration.UnitRules(1, 2, 4, 1, 1));
    DroneConfiguration configuration = new DroneConfiguration(
        6,
        3,
        12,
        4,
        4,
        0,
        10,
        8,
        3,
        1,
        2,
        2,
        1,
        2,
        2,
        2,
        2,
        2,
        rules,
        new GridPosition(0, 1),
        new GridPosition(5, 1),
        List.of(),
        List.of(),
        List.of(
            new DroneConfiguration.InitialUnitPlacement(DroneUnitType.STRIKER, new GridPosition(2, 1)),
            new DroneConfiguration.InitialUnitPlacement(DroneUnitType.INTERCEPTOR, new GridPosition(3, 1))
        )
    );
    DroneTactics game = new DroneTactics(configuration);
    double initial = game.getHeuristicValue(DronePlayer.ATTACKER.getPlayerId());

    DroneTactics afterKill = (DroneTactics) game.doAction(DroneAction.attack(1, 2));

    assertTrue(afterKill.getHeuristicValue(DronePlayer.ATTACKER.getPlayerId()) > initial);
    assertTrue(afterKill.getBoard().unitHp(2).isEmpty());
  }

  @Test
  void heuristicRewardsRemovingThreatsAdjacentToOwnBase() {
    DroneConfiguration configuration = new DroneConfiguration(
        6,
        3,
        12,
        4,
        4,
        0,
        10,
        8,
        3,
        new GridPosition(0, 1),
        new GridPosition(5, 1),
        List.of(),
        List.of(),
        List.of(
            new DroneConfiguration.InitialUnitPlacement(DroneUnitType.SABOTEUR, new GridPosition(3, 1)),
            new DroneConfiguration.InitialUnitPlacement(DroneUnitType.GUARDIAN, new GridPosition(4, 0)),
            new DroneConfiguration.InitialUnitPlacement(DroneUnitType.INTERCEPTOR, new GridPosition(5, 2))
        )
    );
    DroneTactics game = new DroneTactics(configuration);
    game = (DroneTactics) game.doAction(DroneAction.move(1, new GridPosition(4, 1)));

    DroneTactics afterKill = (DroneTactics) game.doAction(DroneAction.attack(2, 1));
    DroneTactics afterIrrelevantMove = (DroneTactics) game.doAction(DroneAction.move(3, new GridPosition(3, 2)));

    assertTrue(afterKill.getHeuristicValue(DronePlayer.DEFENDER.getPlayerId())
        > afterIrrelevantMove.getHeuristicValue(DronePlayer.DEFENDER.getPlayerId()));
  }

  @Test
  void actionPrioritizerPrefersImmediateWinningStructureAttack() {
    DroneConfiguration configuration = new DroneConfiguration(
        5,
        3,
        12,
        4,
        4,
        0,
        10,
        2,
        3,
        new GridPosition(0, 1),
        new GridPosition(4, 1),
        List.of(),
        List.of(),
        List.of(new DroneConfiguration.InitialUnitPlacement(DroneUnitType.STRIKER, new GridPosition(3, 1)))
    );
    DroneTactics game = new DroneTactics(configuration);
    List<DroneAction> actions = DroneActionPrioritizer.orderedActions(game, DronePlayer.ATTACKER.getPlayerId());

    assertEquals(DroneAction.attackStructure(1, new GridPosition(4, 1)), actions.get(0));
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
