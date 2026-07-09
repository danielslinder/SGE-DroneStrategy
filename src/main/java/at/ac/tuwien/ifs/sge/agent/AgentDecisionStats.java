package at.ac.tuwien.ifs.sge.agent;

public final class AgentDecisionStats {
  public static final AgentDecisionStats EMPTY = new AgentDecisionStats(
      0L, 0, 0, 0, 0, -1, "none");

  private final long elapsedNanos;
  private final int iterationsOrNodes;
  private final int expandedStates;
  private final int rolloutDepth;
  private final int legalActionCount;
  private final int selectedActionRank;
  private final String cutoffReason;

  public AgentDecisionStats(long elapsedNanos, int iterationsOrNodes, int expandedStates,
      int rolloutDepth, int legalActionCount, int selectedActionRank, String cutoffReason) {
    this.elapsedNanos = elapsedNanos;
    this.iterationsOrNodes = iterationsOrNodes;
    this.expandedStates = expandedStates;
    this.rolloutDepth = rolloutDepth;
    this.legalActionCount = legalActionCount;
    this.selectedActionRank = selectedActionRank;
    this.cutoffReason = cutoffReason;
  }

  public long elapsedNanos() {
    return elapsedNanos;
  }

  public int iterationsOrNodes() {
    return iterationsOrNodes;
  }

  public int expandedStates() {
    return expandedStates;
  }

  public int rolloutDepth() {
    return rolloutDepth;
  }

  public int legalActionCount() {
    return legalActionCount;
  }

  public int selectedActionRank() {
    return selectedActionRank;
  }

  public String cutoffReason() {
    return cutoffReason;
  }

  public static AgentDecisionStats aggregate(Iterable<AgentDecisionStats> stats) {
    long elapsed = 0L;
    int iterations = 0;
    int expanded = 0;
    int rolloutDepth = 0;
    int legalActions = 0;
    int selectedRanks = 0;
    int count = 0;
    String cutoff = "none";
    for (AgentDecisionStats stat : stats) {
      elapsed += stat.elapsedNanos();
      iterations += stat.iterationsOrNodes();
      expanded += stat.expandedStates();
      rolloutDepth += stat.rolloutDepth();
      legalActions += stat.legalActionCount();
      if (stat.selectedActionRank() >= 0) {
        selectedRanks += stat.selectedActionRank();
      }
      cutoff = stat.cutoffReason();
      count++;
    }
    if (count == 0) {
      return EMPTY;
    }
    return new AgentDecisionStats(elapsed, iterations, expanded, rolloutDepth, legalActions,
        selectedRanks, cutoff);
  }

  @Override
  public String toString() {
    return "AgentDecisionStats{"
        + "elapsedNanos=" + elapsedNanos
        + ", iterationsOrNodes=" + iterationsOrNodes
        + ", expandedStates=" + expandedStates
        + ", rolloutDepth=" + rolloutDepth
        + ", legalActionCount=" + legalActionCount
        + ", selectedActionRank=" + selectedActionRank
        + ", cutoffReason='" + cutoffReason + '\''
        + '}';
  }
}
