package at.ac.tuwien.ifs.sge.experiment;

import at.ac.tuwien.ifs.sge.agent.AgentDecisionStats;
import at.ac.tuwien.ifs.sge.agent.GameAgent;
import at.ac.tuwien.ifs.sge.agent.InstrumentedAgent;
import at.ac.tuwien.ifs.sge.agent.greedy.GreedyObjectiveAgent;
import at.ac.tuwien.ifs.sge.agent.mcts.ActionFilteredMonteCarloTreeSearchAgent;
import at.ac.tuwien.ifs.sge.agent.mcts.FullHeuristicMonteCarloTreeSearchAgent;
import at.ac.tuwien.ifs.sge.agent.mcts.AbstractMonteCarloTreeSearchAgent;
import at.ac.tuwien.ifs.sge.agent.mcts.HeuristicMonteCarloTreeSearchAgent;
import at.ac.tuwien.ifs.sge.agent.mcts.HeuristicRolloutMonteCarloTreeSearchAgent;
import at.ac.tuwien.ifs.sge.agent.mcts.MonteCarloTreeSearchAgent;
import at.ac.tuwien.ifs.sge.agent.mcts.VanillaMonteCarloTreeSearchAgent;
import at.ac.tuwien.ifs.sge.agent.randomagent.RandomAgent;
import at.ac.tuwien.ifs.sge.agent.searchagent.BreadthFirstSearchAgent;
import at.ac.tuwien.ifs.sge.agent.searchagent.DepthFirstSearchAgent;
import at.ac.tuwien.ifs.sge.game.ActionRecord;
import at.ac.tuwien.ifs.sge.game.drone.DroneAction;
import at.ac.tuwien.ifs.sge.game.drone.DroneActionType;
import at.ac.tuwien.ifs.sge.game.drone.DroneBenchmarkPreset;
import at.ac.tuwien.ifs.sge.game.drone.DroneBoard;
import at.ac.tuwien.ifs.sge.game.drone.DronePlayer;
import at.ac.tuwien.ifs.sge.game.drone.DroneTactics;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collections;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.TimeUnit;
import java.util.function.Supplier;

public final class DroneExperimentRunner {

  public static final int DEFAULT_MAX_ACTIONS = 140;

  private DroneExperimentRunner() {
  }

  public static void main(String[] args) throws IOException {
    Options options = Options.parse(args);
    List<DroneExperimentResult> results = run(
        options.presets,
        options.agentIds,
        options.seeds,
        options.budgetMillis,
        options.maxActions);
    String output = "json".equals(options.format)
        ? toJsonLines(results)
        : toCsv(results);
    if (options.output == null) {
      System.out.print(output);
    } else {
      Files.writeString(options.output, output, StandardCharsets.UTF_8);
    }
  }

  public static List<DroneExperimentResult> run(List<String> presetIds, List<String> agentIds,
      List<Long> seeds, List<Long> budgetMillis, int maxActions) {
    List<DroneExperimentResult> results = new ArrayList<>();
    for (String presetId : presetIds) {
      String normalizedPreset = DroneBenchmarkPreset.fromId(presetId).id();
      for (long seed : seeds) {
        for (long budget : budgetMillis) {
          for (AgentPair pair : mirroredPairs(agentIds)) {
            results.add(runSingle(normalizedPreset, seed, budget, pair.attackerAgent,
                pair.defenderAgent, maxActions));
          }
        }
      }
    }
    return results;
  }

  public static DroneExperimentResult runSingle(String presetId, long seed, long budgetMillis,
      String attackerAgentId, String defenderAgentId, int maxActions) {
    DroneTactics game = new DroneTactics(DroneBenchmarkPreset.fromId(presetId).configuration());
    GameAgent<DroneTactics, DroneAction> attacker = createAgent(attackerAgentId, seed, 0);
    GameAgent<DroneTactics, DroneAction> defender = createAgent(defenderAgentId, seed, 1);
    attacker.setUp(game.getNumberOfPlayers(), DronePlayer.ATTACKER.getPlayerId());
    defender.setUp(game.getNumberOfPlayers(), DronePlayer.DEFENDER.getPlayerId());

    List<AgentDecisionStats> attackerStats = new ArrayList<>();
    List<AgentDecisionStats> defenderStats = new ArrayList<>();
    int actions = 0;
    try {
      while (!game.isGameOver() && actions < maxActions) {
        int currentPlayer = game.getCurrentPlayer();
        GameAgent<DroneTactics, DroneAction> agent =
            currentPlayer == DronePlayer.ATTACKER.getPlayerId() ? attacker : defender;
        DroneAction action = agent.computeNextAction(game, budgetMillis, TimeUnit.MILLISECONDS);
        if (action == null) {
          break;
        }
        if (!game.isValidAction(action)) {
          throw new IllegalStateException(
              "Agent " + agentIdForPlayer(currentPlayer, attackerAgentId, defenderAgentId)
                  + " selected invalid action: " + action);
        }
        game = (DroneTactics) game.doAction(action);
        if (agent instanceof InstrumentedAgent) {
          AgentDecisionStats stats = ((InstrumentedAgent) agent).lastDecisionStats();
          if (currentPlayer == DronePlayer.ATTACKER.getPlayerId()) {
            attackerStats.add(stats);
          } else {
            defenderStats.add(stats);
          }
        }
        actions++;
      }
    } finally {
      attacker.tearDown();
      defender.tearDown();
    }

    DroneBoard board = game.getBoard();
    Map<DroneActionType, Integer> actionCounts = countActions(game.getActionRecords());
    int winner = board.winnerPlayerId().orElse(-1);
    return new DroneExperimentResult(
        DroneBenchmarkPreset.fromId(presetId).id(),
        seed,
        budgetMillis,
        normalizeAgentId(attackerAgentId),
        normalizeAgentId(defenderAgentId),
        winner,
        board.terminalReason().orElseThrow(() ->
            new IllegalStateException("Match did not terminate within " + maxActions + " actions.")),
        game.getUtilityValue(DronePlayer.ATTACKER.getPlayerId()),
        game.getUtilityValue(DronePlayer.DEFENDER.getPlayerId()),
        board.round(),
        actions,
        board.pliesSinceProgress(),
        board.attackerBaseHp(),
        board.defenderBaseHp(),
        board.activeOutposts(),
        board.aliveOutposts(),
        board.disabledOutposts(),
        board.outpostStatusSummary(),
        actionCounts,
        AgentDecisionStats.aggregate(attackerStats),
        AgentDecisionStats.aggregate(defenderStats));
  }

  public static String toCsv(List<DroneExperimentResult> results) {
    StringBuilder builder = new StringBuilder();
    builder.append(DroneExperimentResult.csvHeader()).append(System.lineSeparator());
    for (DroneExperimentResult result : results) {
      builder.append(result.toCsvRow()).append(System.lineSeparator());
    }
    return builder.toString();
  }

  public static String toJsonLines(List<DroneExperimentResult> results) {
    StringBuilder builder = new StringBuilder();
    for (DroneExperimentResult result : results) {
      builder.append(result.toJsonLine()).append(System.lineSeparator());
    }
    return builder.toString();
  }

  public static Set<String> agentIds() {
    return AGENTS.keySet();
  }

  private static Map<DroneActionType, Integer> countActions(
      List<ActionRecord<DroneAction>> records) {
    Map<DroneActionType, Integer> counts = new EnumMap<>(DroneActionType.class);
    for (DroneActionType type : DroneActionType.values()) {
      counts.put(type, 0);
    }
    for (ActionRecord<DroneAction> record : records) {
      DroneAction action = record.getAction();
      counts.put(action.type(), counts.get(action.type()) + 1);
    }
    return counts;
  }

  private static String agentIdForPlayer(int player, String attackerAgentId, String defenderAgentId) {
    return player == DronePlayer.ATTACKER.getPlayerId() ? attackerAgentId : defenderAgentId;
  }

  private static List<AgentPair> mirroredPairs(List<String> agentIds) {
    List<String> normalized = new ArrayList<>();
    for (String agentId : agentIds) {
      normalized.add(normalizeAgentId(agentId));
    }
    List<AgentPair> pairs = new ArrayList<>();
    for (int i = 0; i < normalized.size(); i++) {
      for (int j = i; j < normalized.size(); j++) {
        String first = normalized.get(i);
        String second = normalized.get(j);
        pairs.add(new AgentPair(first, second));
        if (!first.equals(second)) {
          pairs.add(new AgentPair(second, first));
        }
      }
    }
    return pairs;
  }

  private static GameAgent<DroneTactics, DroneAction> createAgent(String id, long seed,
      int playerOffset) {
    Supplier<GameAgent<DroneTactics, DroneAction>> supplier = AGENTS.get(normalizeAgentId(id));
    if (supplier == null) {
      throw new IllegalArgumentException("Unknown agent '" + id + "'. Known agents: " + AGENTS.keySet());
    }
    long derivedSeed = seed * 31L + playerOffset;
    Map<String, String> properties = new HashMap<>();
    properties.put(RandomAgent.SEED_PROPERTY, String.valueOf(derivedSeed));
    properties.put(AbstractMonteCarloTreeSearchAgent.SEED_PROPERTY, String.valueOf(derivedSeed));
    return withTemporaryProperties(properties, supplier);
  }

  private static GameAgent<DroneTactics, DroneAction> withTemporaryProperties(Map<String, String> values,
      Supplier<GameAgent<DroneTactics, DroneAction>> supplier) {
    Map<String, String> previous = new HashMap<>();
    for (Map.Entry<String, String> entry : values.entrySet()) {
      previous.put(entry.getKey(), System.getProperty(entry.getKey()));
      System.setProperty(entry.getKey(), entry.getValue());
    }
    try {
      return supplier.get();
    } finally {
      for (Map.Entry<String, String> entry : previous.entrySet()) {
        if (entry.getValue() == null) {
          System.clearProperty(entry.getKey());
        } else {
          System.setProperty(entry.getKey(), entry.getValue());
        }
      }
    }
  }

  private static String normalizeAgentId(String id) {
    String normalized = id.trim().toLowerCase(Locale.ROOT).replace('_', '-');
    switch (normalized) {
      case "bfs":
        return "breadth-first-search";
      case "dfs":
        return "depth-first-search";
      case "mcts":
      case "baseline-mcts":
        return "mcts";
      case "heuristic-mcts":
        return "full-heuristic-mcts";
      default:
        return normalized;
    }
  }

  private static final Map<String, Supplier<GameAgent<DroneTactics, DroneAction>>> AGENTS =
      createAgentFactories();

  private static Map<String, Supplier<GameAgent<DroneTactics, DroneAction>>> createAgentFactories() {
    Map<String, Supplier<GameAgent<DroneTactics, DroneAction>>> agents = new LinkedHashMap<>();
    agents.put("random", RandomAgent::new);
    agents.put("greedy", GreedyObjectiveAgent::new);
    agents.put("breadth-first-search", BreadthFirstSearchAgent::new);
    agents.put("depth-first-search", DepthFirstSearchAgent::new);
    agents.put("mcts", MonteCarloTreeSearchAgent::new);
    agents.put("vanilla-mcts", VanillaMonteCarloTreeSearchAgent::new);
    agents.put("action-filtered-mcts", ActionFilteredMonteCarloTreeSearchAgent::new);
    agents.put("heuristic-rollout-mcts", HeuristicRolloutMonteCarloTreeSearchAgent::new);
    agents.put("full-heuristic-mcts", FullHeuristicMonteCarloTreeSearchAgent::new);
    agents.put("legacy-heuristic-mcts", HeuristicMonteCarloTreeSearchAgent::new);
    return Collections.unmodifiableMap(agents);
  }

  private static final class AgentPair {
    private final String attackerAgent;
    private final String defenderAgent;

    private AgentPair(String attackerAgent, String defenderAgent) {
      this.attackerAgent = attackerAgent;
      this.defenderAgent = defenderAgent;
    }
  }

  private static final class Options {
    private final List<String> presets;
    private final List<String> agentIds;
    private final List<Long> seeds;
    private final List<Long> budgetMillis;
    private final int maxActions;
    private final String format;
    private final Path output;

    private Options(List<String> presets, List<String> agentIds, List<Long> seeds,
        List<Long> budgetMillis, int maxActions, String format, Path output) {
      this.presets = presets;
      this.agentIds = agentIds;
      this.seeds = seeds;
      this.budgetMillis = budgetMillis;
      this.maxActions = maxActions;
      this.format = format;
      this.output = output;
    }

    private static Options parse(String[] args) {
      Map<String, String> values = parseArgs(args);
      List<String> presets = splitStrings(values.getOrDefault("--presets", "playable"));
      List<String> agents = splitStrings(values.getOrDefault(
          "--agents", "greedy,full-heuristic-mcts"));
      List<Long> seeds = parseLongList(values.getOrDefault("--seeds", "1"));
      List<Long> budgets = parseLongList(values.getOrDefault("--budgets", "100"));
      int maxActions = Integer.parseInt(values.getOrDefault(
          "--max-actions", String.valueOf(DEFAULT_MAX_ACTIONS)));
      String format = values.getOrDefault("--format", "csv").toLowerCase(Locale.ROOT);
      if (!"csv".equals(format) && !"json".equals(format)) {
        throw new IllegalArgumentException("--format must be csv or json");
      }
      Path output = values.containsKey("--output") ? Path.of(values.get("--output")) : null;
      return new Options(presets, agents, seeds, budgets, maxActions, format, output);
    }

    private static Map<String, String> parseArgs(String[] args) {
      Map<String, String> values = new HashMap<>();
      for (int i = 0; i < args.length; i++) {
        String arg = args[i];
        if ("--help".equals(arg) || "-h".equals(arg)) {
          printHelpAndExit();
        }
        if (!arg.startsWith("--")) {
          throw new IllegalArgumentException("Unexpected argument: " + arg);
        }
        String value;
        int equals = arg.indexOf('=');
        if (equals >= 0) {
          value = arg.substring(equals + 1);
          arg = arg.substring(0, equals);
        } else {
          if (i + 1 >= args.length) {
            throw new IllegalArgumentException("Missing value for " + arg);
          }
          value = args[++i];
        }
        values.put(arg, value);
      }
      return values;
    }

    private static List<String> splitStrings(String value) {
      String[] parts = value.split(",");
      List<String> result = new ArrayList<>();
      for (String part : parts) {
        if (!part.isBlank()) {
          result.add(part.trim());
        }
      }
      if (result.isEmpty()) {
        throw new IllegalArgumentException("Expected at least one value in " + value);
      }
      return result;
    }

    private static List<Long> parseLongList(String value) {
      String trimmed = value.trim();
      int rangeIndex = trimmed.indexOf("..");
      if (rangeIndex > 0) {
        long start = Long.parseLong(trimmed.substring(0, rangeIndex));
        long end = Long.parseLong(trimmed.substring(rangeIndex + 2));
        if (end < start) {
          throw new IllegalArgumentException("Invalid descending range: " + value);
        }
        List<Long> result = new ArrayList<>();
        for (long current = start; current <= end; current++) {
          result.add(current);
        }
        return result;
      }
      String[] parts = trimmed.split(",");
      List<Long> result = new ArrayList<>();
      for (String part : parts) {
        if (!part.isBlank()) {
          result.add(Long.parseLong(part.trim()));
        }
      }
      if (result.isEmpty()) {
        throw new IllegalArgumentException("Expected at least one number in " + value);
      }
      return result;
    }

    private static void printHelpAndExit() {
      System.out.println("Usage: runDroneExperiments --presets playable "
          + "--agents greedy,full-heuristic-mcts --seeds 1..30 --budgets 50,100 "
          + "--max-actions 140 --format csv --output results.csv");
      System.out.println("Known presets: " + DroneBenchmarkPreset.ids());
      System.out.println("Known agents: " + agentIds());
      System.exit(0);
    }
  }
}
