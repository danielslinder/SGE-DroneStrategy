package at.ac.tuwien.ifs.sge.experiment;

import at.ac.tuwien.ifs.sge.agent.AgentDecisionStats;
import at.ac.tuwien.ifs.sge.game.drone.DroneActionType;
import at.ac.tuwien.ifs.sge.game.drone.DronePlayer;
import at.ac.tuwien.ifs.sge.game.drone.DroneTerminalReason;
import java.util.EnumMap;
import java.util.Map;

public final class DroneExperimentResult {

  private final String preset;
  private final long seed;
  private final long budgetMillis;
  private final String attackerAgent;
  private final String defenderAgent;
  private final int winner;
  private final DroneTerminalReason terminalReason;
  private final double attackerUtility;
  private final double defenderUtility;
  private final int rounds;
  private final int actions;
  private final int pliesSinceProgress;
  private final int attackerBaseHp;
  private final int defenderBaseHp;
  private final int activeOutposts;
  private final int aliveOutposts;
  private final int disabledOutposts;
  private final String outpostStatus;
  private final Map<DroneActionType, Integer> actionCounts;
  private final AgentDecisionStats attackerStats;
  private final AgentDecisionStats defenderStats;

  public DroneExperimentResult(String preset, long seed, long budgetMillis, String attackerAgent,
      String defenderAgent, int winner, DroneTerminalReason terminalReason, double attackerUtility,
      double defenderUtility, int rounds, int actions, int pliesSinceProgress, int attackerBaseHp,
      int defenderBaseHp, int activeOutposts, int aliveOutposts, int disabledOutposts,
      String outpostStatus, Map<DroneActionType, Integer> actionCounts,
      AgentDecisionStats attackerStats, AgentDecisionStats defenderStats) {
    this.preset = preset;
    this.seed = seed;
    this.budgetMillis = budgetMillis;
    this.attackerAgent = attackerAgent;
    this.defenderAgent = defenderAgent;
    this.winner = winner;
    this.terminalReason = terminalReason;
    this.attackerUtility = attackerUtility;
    this.defenderUtility = defenderUtility;
    this.rounds = rounds;
    this.actions = actions;
    this.pliesSinceProgress = pliesSinceProgress;
    this.attackerBaseHp = attackerBaseHp;
    this.defenderBaseHp = defenderBaseHp;
    this.activeOutposts = activeOutposts;
    this.aliveOutposts = aliveOutposts;
    this.disabledOutposts = disabledOutposts;
    this.outpostStatus = outpostStatus;
    this.actionCounts = new EnumMap<>(DroneActionType.class);
    this.actionCounts.putAll(actionCounts);
    this.attackerStats = attackerStats;
    this.defenderStats = defenderStats;
  }

  public String preset() {
    return preset;
  }

  public long seed() {
    return seed;
  }

  public long budgetMillis() {
    return budgetMillis;
  }

  public String attackerAgent() {
    return attackerAgent;
  }

  public String defenderAgent() {
    return defenderAgent;
  }

  public int winner() {
    return winner;
  }

  public DroneTerminalReason terminalReason() {
    return terminalReason;
  }

  public int rounds() {
    return rounds;
  }

  public int actions() {
    return actions;
  }

  public int pliesSinceProgress() {
    return pliesSinceProgress;
  }

  public AgentDecisionStats attackerStats() {
    return attackerStats;
  }

  public AgentDecisionStats defenderStats() {
    return defenderStats;
  }

  public static String csvHeader() {
    StringBuilder builder = new StringBuilder();
    appendHeader(builder,
        "preset", "seed", "budgetMs", "attackerAgent", "defenderAgent", "winner",
        "terminalReason", "attackerUtility", "defenderUtility", "rounds", "actions",
        "pliesSinceProgress", "attackerBaseHp", "defenderBaseHp", "activeOutposts",
        "aliveOutposts", "disabledOutposts", "outpostStatus");
    for (DroneActionType type : DroneActionType.values()) {
      appendHeader(builder, actionCountColumn(type));
    }
    appendStatsHeader(builder, "attacker");
    appendStatsHeader(builder, "defender");
    return builder.toString();
  }

  public String toCsvRow() {
    StringBuilder builder = new StringBuilder();
    appendCsv(builder, preset);
    appendCsv(builder, seed);
    appendCsv(builder, budgetMillis);
    appendCsv(builder, attackerAgent);
    appendCsv(builder, defenderAgent);
    appendCsv(builder, winner);
    appendCsv(builder, terminalReason.name());
    appendCsv(builder, attackerUtility);
    appendCsv(builder, defenderUtility);
    appendCsv(builder, rounds);
    appendCsv(builder, actions);
    appendCsv(builder, pliesSinceProgress);
    appendCsv(builder, attackerBaseHp);
    appendCsv(builder, defenderBaseHp);
    appendCsv(builder, activeOutposts);
    appendCsv(builder, aliveOutposts);
    appendCsv(builder, disabledOutposts);
    appendCsv(builder, outpostStatus);
    for (DroneActionType type : DroneActionType.values()) {
      appendCsv(builder, actionCounts.getOrDefault(type, 0));
    }
    appendStats(builder, attackerStats);
    appendStats(builder, defenderStats);
    return builder.toString();
  }

  public String toJsonLine() {
    StringBuilder builder = new StringBuilder();
    builder.append('{');
    appendJson(builder, "preset", preset);
    appendJson(builder, "seed", seed);
    appendJson(builder, "budgetMs", budgetMillis);
    appendJson(builder, "attackerAgent", attackerAgent);
    appendJson(builder, "defenderAgent", defenderAgent);
    appendJson(builder, "winner", winner);
    appendJson(builder, "terminalReason", terminalReason.name());
    appendJson(builder, "attackerUtility", attackerUtility);
    appendJson(builder, "defenderUtility", defenderUtility);
    appendJson(builder, "rounds", rounds);
    appendJson(builder, "actions", actions);
    appendJson(builder, "pliesSinceProgress", pliesSinceProgress);
    appendJson(builder, "attackerBaseHp", attackerBaseHp);
    appendJson(builder, "defenderBaseHp", defenderBaseHp);
    appendJson(builder, "activeOutposts", activeOutposts);
    appendJson(builder, "aliveOutposts", aliveOutposts);
    appendJson(builder, "disabledOutposts", disabledOutposts);
    appendJson(builder, "outpostStatus", outpostStatus);
    comma(builder).append("\"actionCounts\":{");
    boolean first = true;
    for (DroneActionType type : DroneActionType.values()) {
      if (!first) {
        builder.append(',');
      }
      first = false;
      builder.append('"').append(type.name()).append("\":")
          .append(actionCounts.getOrDefault(type, 0));
    }
    builder.append('}');
    appendStatsJson(builder, "attackerStats", attackerStats);
    appendStatsJson(builder, "defenderStats", defenderStats);
    builder.append('}');
    return builder.toString();
  }

  public int actionCount(DroneActionType type) {
    return actionCounts.getOrDefault(type, 0);
  }

  private static void appendHeader(StringBuilder builder, String... columns) {
    for (String column : columns) {
      if (builder.length() > 0) {
        builder.append(',');
      }
      builder.append(column);
    }
  }

  private static void appendStatsHeader(StringBuilder builder, String side) {
    appendHeader(builder,
        side + "ElapsedNanos",
        side + "IterationsOrNodes",
        side + "ExpandedStates",
        side + "RolloutDepth",
        side + "LegalActionCount",
        side + "SelectedActionRankSum",
        side + "CutoffReason");
  }

  private static String actionCountColumn(DroneActionType type) {
    return Character.toLowerCase(type.name().charAt(0))
        + type.name().substring(1).toLowerCase().replace("_", "")
        + "Actions";
  }

  private static void appendStats(StringBuilder builder, AgentDecisionStats stats) {
    appendCsv(builder, stats.elapsedNanos());
    appendCsv(builder, stats.iterationsOrNodes());
    appendCsv(builder, stats.expandedStates());
    appendCsv(builder, stats.rolloutDepth());
    appendCsv(builder, stats.legalActionCount());
    appendCsv(builder, stats.selectedActionRank());
    appendCsv(builder, stats.cutoffReason());
  }

  private static void appendCsv(StringBuilder builder, Object value) {
    if (builder.length() > 0) {
      builder.append(',');
    }
    if (value instanceof Number || value instanceof Boolean) {
      builder.append(value);
      return;
    }
    String text = String.valueOf(value);
    boolean quote = text.indexOf(',') >= 0 || text.indexOf('"') >= 0
        || text.indexOf('\n') >= 0 || text.indexOf('\r') >= 0;
    if (!quote) {
      builder.append(text);
      return;
    }
    builder.append('"');
    for (int i = 0; i < text.length(); i++) {
      char ch = text.charAt(i);
      if (ch == '"') {
        builder.append("\"\"");
      } else {
        builder.append(ch);
      }
    }
    builder.append('"');
  }

  private static StringBuilder comma(StringBuilder builder) {
    if (builder.length() > 1) {
      builder.append(',');
    }
    return builder;
  }

  private static void appendJson(StringBuilder builder, String name, Object value) {
    comma(builder).append('"').append(name).append("\":");
    if (value instanceof Number || value instanceof Boolean) {
      builder.append(value);
    } else {
      builder.append('"').append(escapeJson(String.valueOf(value))).append('"');
    }
  }

  private static void appendStatsJson(StringBuilder builder, String name, AgentDecisionStats stats) {
    comma(builder).append('"').append(name).append("\":{");
    appendNestedJson(builder, "elapsedNanos", stats.elapsedNanos(), false);
    appendNestedJson(builder, "iterationsOrNodes", stats.iterationsOrNodes(), true);
    appendNestedJson(builder, "expandedStates", stats.expandedStates(), true);
    appendNestedJson(builder, "rolloutDepth", stats.rolloutDepth(), true);
    appendNestedJson(builder, "legalActionCount", stats.legalActionCount(), true);
    appendNestedJson(builder, "selectedActionRankSum", stats.selectedActionRank(), true);
    appendNestedJson(builder, "cutoffReason", stats.cutoffReason(), true);
    builder.append('}');
  }

  private static void appendNestedJson(StringBuilder builder, String name, Object value,
      boolean comma) {
    if (comma) {
      builder.append(',');
    }
    builder.append('"').append(name).append("\":");
    if (value instanceof Number || value instanceof Boolean) {
      builder.append(value);
    } else {
      builder.append('"').append(escapeJson(String.valueOf(value))).append('"');
    }
  }

  private static String escapeJson(String value) {
    StringBuilder builder = new StringBuilder();
    for (int i = 0; i < value.length(); i++) {
      char ch = value.charAt(i);
      switch (ch) {
        case '\\':
          builder.append("\\\\");
          break;
        case '"':
          builder.append("\\\"");
          break;
        case '\n':
          builder.append("\\n");
          break;
        case '\r':
          builder.append("\\r");
          break;
        case '\t':
          builder.append("\\t");
          break;
        default:
          builder.append(ch);
      }
    }
    return builder.toString();
  }

  public boolean attackerWon() {
    return winner == DronePlayer.ATTACKER.getPlayerId();
  }

  public boolean defenderWon() {
    return winner == DronePlayer.DEFENDER.getPlayerId();
  }
}
