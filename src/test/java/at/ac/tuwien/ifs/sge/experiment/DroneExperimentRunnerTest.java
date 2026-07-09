package at.ac.tuwien.ifs.sge.experiment;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import at.ac.tuwien.ifs.sge.agent.AgentDecisionStats;
import at.ac.tuwien.ifs.sge.game.drone.DroneActionType;
import at.ac.tuwien.ifs.sge.game.drone.DroneTerminalReason;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

class DroneExperimentRunnerTest {

  @Test
  void sameConfigurationAndSeedProduceIdenticalGameOutcome() {
    DroneExperimentResult first = DroneExperimentRunner.runSingle(
        "playable", 7L, 1L, "greedy", "greedy", 130);
    DroneExperimentResult second = DroneExperimentRunner.runSingle(
        "playable", 7L, 1L, "greedy", "greedy", 130);

    assertEquals(first.winner(), second.winner());
    assertEquals(first.terminalReason(), second.terminalReason());
    assertEquals(first.rounds(), second.rounds());
    assertEquals(first.actions(), second.actions());
    for (DroneActionType type : DroneActionType.values()) {
      assertEquals(first.actionCount(type), second.actionCount(type), type.name());
    }
    assertTrue(List.of(DroneTerminalReason.values()).contains(first.terminalReason()));
    assertTrue(first.actions() > 0);
  }

  @Test
  void smokeMatrixProducesMirroredRowsAndSerializableSchemas() {
    List<DroneExperimentResult> results = DroneExperimentRunner.run(
        List.of("playable"),
        List.of("random", "greedy"),
        List.of(1L),
        List.of(1L),
        130);

    assertEquals(4, results.size());
    assertTrue(results.stream().anyMatch(result ->
        result.attackerAgent().equals("random") && result.defenderAgent().equals("greedy")));
    assertTrue(results.stream().anyMatch(result ->
        result.attackerAgent().equals("greedy") && result.defenderAgent().equals("random")));

    String csv = DroneExperimentRunner.toCsv(results);
    String json = DroneExperimentRunner.toJsonLines(results);

    assertTrue(csv.startsWith("preset,seed,budgetMs"));
    assertTrue(csv.contains("terminalReason"));
    assertTrue(csv.contains("pliesSinceProgress"));
    assertTrue(json.contains("\"terminalReason\""));
    assertTrue(json.contains("\"pliesSinceProgress\""));
    assertTrue(json.contains("\"attackerStats\""));
  }

  @Test
  void noProgressAdjudicationSerializesInRows() {
    Map<DroneActionType, Integer> actionCounts = new EnumMap<>(DroneActionType.class);
    DroneExperimentResult result = new DroneExperimentResult(
        "competition-v1",
        1L,
        50L,
        "random",
        "random",
        1,
        DroneTerminalReason.NO_PROGRESS_ADJUDICATION,
        0.45D,
        0.55D,
        11,
        20,
        40,
        14,
        8,
        3,
        3,
        0,
        "O1@(6,2):hp=3:state=active",
        actionCounts,
        AgentDecisionStats.EMPTY,
        AgentDecisionStats.EMPTY);

    assertTrue(result.toCsvRow().contains("NO_PROGRESS_ADJUDICATION"));
    assertTrue(result.toJsonLine().contains("\"pliesSinceProgress\":40"));
  }

  @Test
  void resultRowsIncludeActionCountsAndAgentStats() {
    DroneExperimentResult result = DroneExperimentRunner.runSingle(
        "playable", 3L, 1L, "greedy", "greedy", 130);

    int countedActions = 0;
    for (DroneActionType type : DroneActionType.values()) {
      countedActions += result.actionCount(type);
    }

    assertEquals(result.actions(), countedActions);
    assertTrue(result.attackerStats().legalActionCount() > 0);
    assertTrue(result.defenderStats().legalActionCount() > 0);
    assertFalse(result.attackerStats().cutoffReason().isBlank());
  }
}
