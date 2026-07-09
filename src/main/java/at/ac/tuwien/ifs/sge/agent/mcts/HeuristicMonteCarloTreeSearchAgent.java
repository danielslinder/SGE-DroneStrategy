package at.ac.tuwien.ifs.sge.agent.mcts;

import at.ac.tuwien.ifs.sge.engine.Logger;
import at.ac.tuwien.ifs.sge.game.Game;
import at.ac.tuwien.ifs.sge.game.drone.DroneActionPrioritizer;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

public class HeuristicMonteCarloTreeSearchAgent<G extends Game<A, ?>, A>
    extends AbstractMonteCarloTreeSearchAgent<G, A> {

  public static final int DEFAULT_HEURISTIC_ACTION_LIMIT = 24;
  public static final double DEFAULT_HEURISTIC_BIAS = 0.35D;
  public static final double DEFAULT_HEURISTIC_ROLLOUT_EPSILON = 0.15D;

  public static final String HEURISTIC_ACTION_LIMIT_PROPERTY = "sge.mcts.heuristicActionLimit";
  public static final String HEURISTIC_BIAS_PROPERTY = "sge.mcts.heuristicBias";
  public static final String HEURISTIC_ROLLOUT_EPSILON_PROPERTY =
      "sge.mcts.heuristicRolloutEpsilon";

  private final int heuristicActionLimit;
  private final double heuristicBias;
  private final double heuristicRolloutEpsilon;

  public HeuristicMonteCarloTreeSearchAgent() {
    this(null);
  }

  public HeuristicMonteCarloTreeSearchAgent(Logger log) {
    this(resolveSeed(), resolveMaxIterations(), resolveRolloutDepth(), resolveExploration(),
        resolvePositiveInt(HEURISTIC_ACTION_LIMIT_PROPERTY, DEFAULT_HEURISTIC_ACTION_LIMIT),
        resolveNonNegativeDouble(HEURISTIC_BIAS_PROPERTY, DEFAULT_HEURISTIC_BIAS),
        resolveProbability(HEURISTIC_ROLLOUT_EPSILON_PROPERTY, DEFAULT_HEURISTIC_ROLLOUT_EPSILON),
        log);
  }

  public HeuristicMonteCarloTreeSearchAgent(long seed, int maxIterations, int rolloutDepth,
      double exploration, int heuristicActionLimit, double heuristicBias,
      double heuristicRolloutEpsilon) {
    this(seed, maxIterations, rolloutDepth, exploration, heuristicActionLimit, heuristicBias,
        heuristicRolloutEpsilon, null);
  }

  public HeuristicMonteCarloTreeSearchAgent(long seed, int maxIterations, int rolloutDepth,
      double exploration, int heuristicActionLimit, double heuristicBias,
      double heuristicRolloutEpsilon, Logger log) {
    super(seed, maxIterations, rolloutDepth, exploration, log);
    if (heuristicActionLimit <= 0) {
      throw new IllegalArgumentException("heuristicActionLimit must be > 0");
    }
    if (heuristicBias < 0D || Double.isNaN(heuristicBias) || Double.isInfinite(heuristicBias)) {
      throw new IllegalArgumentException("heuristicBias must be finite and >= 0");
    }
    if (heuristicRolloutEpsilon < 0D || heuristicRolloutEpsilon > 1D
        || Double.isNaN(heuristicRolloutEpsilon)) {
      throw new IllegalArgumentException("heuristicRolloutEpsilon must be in [0, 1]");
    }
    this.heuristicActionLimit = heuristicActionLimit;
    this.heuristicBias = heuristicBias;
    this.heuristicRolloutEpsilon = heuristicRolloutEpsilon;
  }

  @Override
  protected List<A> orderedActions(Game<A, ?> game) {
    List<ActionScore<A>> scoredActions = new ArrayList<>();
    int order = 0;
    for (A action : DroneActionPrioritizer.orderedActions(game, playerId())) {
      Game<A, ?> child = game.doAction(action);
      scoredActions.add(new ActionScore<>(action, child.getHeuristicValue(playerId()), order));
      order++;
    }

    boolean rootPlayerTurn = game.getCurrentPlayer() == playerId();
    Comparator<ActionScore<A>> comparator = (left, right) -> {
      int compare = rootPlayerTurn
          ? Double.compare(right.heuristic(), left.heuristic())
          : Double.compare(left.heuristic(), right.heuristic());
      return compare != 0 ? compare : Integer.compare(left.order(), right.order());
    };
    scoredActions.sort(comparator);

    List<A> result = new ArrayList<>();
    int limit = Math.min(heuristicActionLimit, scoredActions.size());
    for (int i = 0; i < limit; i++) {
      result.add(scoredActions.get(i).action());
    }
    return result;
  }

  @Override
  protected A selectRolloutAction(Game<A, ?> game, List<A> actions) {
    if (actions.size() == 1 || random.nextDouble() < heuristicRolloutEpsilon) {
      return actions.get(random.nextInt(actions.size()));
    }
    return actions.get(0);
  }

  @Override
  protected double selectionBias(SearchNodeView<A> parent, SearchNodeView<A> child) {
    double directionalHeuristic = parent.game().getCurrentPlayer() == playerId()
        ? child.heuristic()
        : -child.heuristic();
    return (heuristicBias * directionalHeuristic) / (child.visits() + 1D);
  }

  @Override
  protected double cutoffReward(Game<A, ?> game) {
    return 0.5D + (0.5D * normalizedHeuristic(game));
  }

  private static long resolveSeed() {
    String configuredValue = System.getProperty(SEED_PROPERTY);
    return configuredValue == null || configuredValue.isBlank()
        ? DEFAULT_SEED
        : Long.parseLong(configuredValue);
  }

  private static int resolveMaxIterations() {
    return resolvePositiveInt(MAX_ITERATIONS_PROPERTY, DEFAULT_MAX_ITERATIONS);
  }

  private static int resolveRolloutDepth() {
    return resolvePositiveInt(ROLLOUT_DEPTH_PROPERTY, DEFAULT_ROLLOUT_DEPTH);
  }

  private static double resolveExploration() {
    return resolveNonNegativeDouble(EXPLORATION_PROPERTY, DEFAULT_EXPLORATION);
  }

  private static int resolvePositiveInt(String propertyName, int defaultValue) {
    String configuredValue = System.getProperty(propertyName);
    if (configuredValue == null || configuredValue.isBlank()) {
      return defaultValue;
    }
    int value = Integer.parseInt(configuredValue);
    if (value <= 0) {
      throw new IllegalArgumentException(propertyName + " must be > 0");
    }
    return value;
  }

  private static double resolveNonNegativeDouble(String propertyName, double defaultValue) {
    String configuredValue = System.getProperty(propertyName);
    if (configuredValue == null || configuredValue.isBlank()) {
      return defaultValue;
    }
    double value = Double.parseDouble(configuredValue);
    if (value < 0D || Double.isNaN(value) || Double.isInfinite(value)) {
      throw new IllegalArgumentException(propertyName + " must be finite and >= 0");
    }
    return value;
  }

  private static double resolveProbability(String propertyName, double defaultValue) {
    double value = resolveNonNegativeDouble(propertyName, defaultValue);
    if (value > 1D) {
      throw new IllegalArgumentException(propertyName + " must be in [0, 1]");
    }
    return value;
  }

  private static final class ActionScore<A> {
    private final A action;
    private final double heuristic;
    private final int order;

    private ActionScore(A action, double heuristic, int order) {
      this.action = action;
      this.heuristic = heuristic;
      this.order = order;
    }

    private A action() {
      return action;
    }

    private double heuristic() {
      return heuristic;
    }

    private int order() {
      return order;
    }
  }
}
