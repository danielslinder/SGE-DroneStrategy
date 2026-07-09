package at.ac.tuwien.ifs.sge.agent.mcts;

import at.ac.tuwien.ifs.sge.agent.AbstractGameAgent;
import at.ac.tuwien.ifs.sge.agent.AgentDecisionStats;
import at.ac.tuwien.ifs.sge.agent.GameAgent;
import at.ac.tuwien.ifs.sge.agent.InstrumentedAgent;
import at.ac.tuwien.ifs.sge.engine.Logger;
import at.ac.tuwien.ifs.sge.game.Game;
import at.ac.tuwien.ifs.sge.game.drone.DroneActionPrioritizer;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.TimeUnit;

public abstract class AbstractMonteCarloTreeSearchAgent<G extends Game<A, ?>, A>
    extends AbstractGameAgent<G, A> implements GameAgent<G, A>, InstrumentedAgent {

  public static final long DEFAULT_SEED = 20260325L;
  public static final int DEFAULT_MAX_ITERATIONS = 1_000;
  public static final int DEFAULT_ROLLOUT_DEPTH = 160;
  public static final double DEFAULT_EXPLORATION = Math.sqrt(2D);

  public static final String SEED_PROPERTY = "sge.mcts.seed";
  public static final String MAX_ITERATIONS_PROPERTY = "sge.mcts.maxIterations";
  public static final String ROLLOUT_DEPTH_PROPERTY = "sge.mcts.rolloutDepth";
  public static final String EXPLORATION_PROPERTY = "sge.mcts.exploration";
  public static final String PROGRESSIVE_WIDENING_PROPERTY = "sge.mcts.progressiveWidening";
  public static final String PROGRESSIVE_WIDENING_CONSTANT_PROPERTY =
      "sge.mcts.progressiveWideningConstant";
  public static final String REUSE_TRANSPOSITIONS_PROPERTY = "sge.mcts.reuseTranspositions";

  private final long seed;
  private final int maxIterations;
  private final int rolloutDepth;
  private final double exploration;
  private final boolean progressiveWidening;
  private final double progressiveWideningConstant;
  private final boolean reuseTranspositions;
  private final Map<String, Double> transpositionRewardCache;
  private AgentDecisionStats lastDecisionStats = AgentDecisionStats.EMPTY;
  private int expandedThisDecision;
  private int rolloutDepthThisDecision;

  protected AbstractMonteCarloTreeSearchAgent() {
    this(null);
  }

  protected AbstractMonteCarloTreeSearchAgent(Logger log) {
    this(resolveLong(SEED_PROPERTY, DEFAULT_SEED),
        resolvePositiveInt(MAX_ITERATIONS_PROPERTY, DEFAULT_MAX_ITERATIONS),
        resolvePositiveInt(ROLLOUT_DEPTH_PROPERTY, DEFAULT_ROLLOUT_DEPTH),
        resolveNonNegativeDouble(EXPLORATION_PROPERTY, DEFAULT_EXPLORATION),
        resolveBoolean(PROGRESSIVE_WIDENING_PROPERTY, false),
        resolvePositiveDouble(PROGRESSIVE_WIDENING_CONSTANT_PROPERTY, 2D),
        resolveBoolean(REUSE_TRANSPOSITIONS_PROPERTY, false),
        log);
  }

  protected AbstractMonteCarloTreeSearchAgent(long seed, int maxIterations, int rolloutDepth,
      double exploration) {
    this(seed, maxIterations, rolloutDepth, exploration, false, 2D, false, null);
  }

  protected AbstractMonteCarloTreeSearchAgent(long seed, int maxIterations, int rolloutDepth,
      double exploration, Logger log) {
    this(seed, maxIterations, rolloutDepth, exploration, false, 2D, false, log);
  }

  protected AbstractMonteCarloTreeSearchAgent(long seed, int maxIterations, int rolloutDepth,
      double exploration, boolean progressiveWidening, double progressiveWideningConstant,
      boolean reuseTranspositions, Logger log) {
    super(log);
    if (maxIterations <= 0) {
      throw new IllegalArgumentException("maxIterations must be > 0");
    }
    if (rolloutDepth <= 0) {
      throw new IllegalArgumentException("rolloutDepth must be > 0");
    }
    if (exploration < 0D || Double.isNaN(exploration) || Double.isInfinite(exploration)) {
      throw new IllegalArgumentException("exploration must be finite and >= 0");
    }
    this.seed = seed;
    this.maxIterations = maxIterations;
    this.rolloutDepth = rolloutDepth;
    this.exploration = exploration;
    this.progressiveWidening = progressiveWidening;
    this.progressiveWideningConstant = progressiveWideningConstant;
    this.reuseTranspositions = reuseTranspositions;
    this.transpositionRewardCache = new HashMap<>();
    random.setSeed(seed);
  }

  @Override
  public void setUp(int numberOfPlayers, int playerId) {
    super.setUp(numberOfPlayers, playerId);
    random.setSeed(seed);
  }

  @Override
  public A computeNextAction(G game, long computationTime, TimeUnit timeUnit) {
    long start = System.nanoTime();
    expandedThisDecision = 0;
    rolloutDepthThisDecision = 0;
    List<A> legalRootActions = new ArrayList<>(game.getPossibleActions());
    if (legalRootActions.isEmpty()) {
      lastDecisionStats = new AgentDecisionStats(System.nanoTime() - start, 0, 0, 0, 0, -1, "no-actions");
      return null;
    }

    for (A action : legalRootActions) {
      Game<A, ?> child = game.doAction(action);
      if (child.isGameOver() && child.getUtilityValue(playerId) > 0D) {
        List<A> ordered = orderedActions(game);
        lastDecisionStats = new AgentDecisionStats(System.nanoTime() - start, 0, 0, 0,
            legalRootActions.size(), ordered.indexOf(action), "immediate-win");
        return action;
      }
    }

    long deadlineNanos = deadlineNanos(computationTime, timeUnit);
    List<A> rootSearchActions = orderedActions(game);
    A fallbackAction = rootSearchActions.isEmpty() ? legalRootActions.get(0) : rootSearchActions.get(0);
    SearchNode<A> root = new SearchNode<>(game, null, null, -1, rootSearchActions, 0D);
    int iterations = 0;

    String cutoffReason = "max-iterations";
    while (iterations < maxIterations && !isDeadlineReached(deadlineNanos)) {
      SearchNode<A> node = select(root);
      if (!node.game.isGameOver() && !node.untriedActions.isEmpty()) {
        node = expand(node);
      }
      double reward = simulate(node.game, deadlineNanos);
      backpropagate(node, reward);
      iterations++;
    }
    if (isDeadlineReached(deadlineNanos)) {
      cutoffReason = "deadline";
    }

    A bestAction = bestRootAction(root, fallbackAction);
    lastDecisionStats = new AgentDecisionStats(System.nanoTime() - start, iterations,
        expandedThisDecision, rolloutDepthThisDecision, legalRootActions.size(),
        rootSearchActions.indexOf(bestAction), cutoffReason);
    return bestAction;
  }

  @Override
  public AgentDecisionStats lastDecisionStats() {
    return lastDecisionStats;
  }

  protected List<A> orderedActions(Game<A, ?> game) {
    return DroneActionPrioritizer.orderedActions(game, playerId);
  }

  protected A selectRolloutAction(Game<A, ?> game, List<A> actions) {
    return actions.get(random.nextInt(actions.size()));
  }

  protected double selectionBias(SearchNodeView<A> parent, SearchNodeView<A> child) {
    return 0D;
  }

  protected double cutoffReward(Game<A, ?> game) {
    return 0.5D;
  }

  protected final int playerId() {
    return playerId;
  }

  protected final double normalizedHeuristic(Game<A, ?> game) {
    double heuristic = game.getHeuristicValue(playerId);
    if (Double.isNaN(heuristic)) {
      return 0D;
    }
    if (Double.isInfinite(heuristic)) {
      return heuristic > 0D ? 1D : -1D;
    }
    return heuristic / (Math.abs(heuristic) + 1D);
  }

  private SearchNode<A> select(SearchNode<A> root) {
    SearchNode<A> node = root;
    while (!node.game.isGameOver()
        && !node.children.isEmpty()
        && (node.untriedActions.isEmpty() || !canExpandWithProgressiveWidening(node))) {
      node = selectChild(node);
    }
    return node;
  }

  private SearchNode<A> expand(SearchNode<A> parent) {
    A action = parent.untriedActions.remove(0);
    Game<A, ?> childGame = parent.game.doAction(action);
    SearchNode<A> child = new SearchNode<>(childGame, parent, action, parent.children.size(),
        orderedActions(childGame), normalizedHeuristic(childGame));
    parent.children.add(child);
    expandedThisDecision++;
    return child;
  }

  private boolean canExpandWithProgressiveWidening(SearchNode<A> node) {
    if (!progressiveWidening) {
      return true;
    }
    int visitBasis = Math.max(1, node.visits);
    int allowedChildren = Math.max(1,
        (int) Math.ceil(progressiveWideningConstant * Math.sqrt(visitBasis)));
    return node.children.size() < allowedChildren;
  }

  private SearchNode<A> selectChild(SearchNode<A> parent) {
    boolean rootPlayerTurn = parent.game.getCurrentPlayer() == playerId;
    Comparator<SearchNode<A>> comparator = Comparator
        .comparingDouble((SearchNode<A> child) -> selectionScore(parent, child, rootPlayerTurn))
        .thenComparingInt(child -> -child.actionOrder);
    return parent.children.stream().max(comparator).orElseThrow(IllegalStateException::new);
  }

  private double selectionScore(SearchNode<A> parent, SearchNode<A> child,
      boolean rootPlayerTurn) {
    if (child.visits == 0) {
      return Double.POSITIVE_INFINITY;
    }
    double exploitation = child.averageReward();
    if (!rootPlayerTurn) {
      exploitation = 1D - exploitation;
    }
    double explorationValue = exploration
        * Math.sqrt(Math.log(Math.max(1, parent.visits)) / child.visits);
    return exploitation + explorationValue + selectionBias(parent, child);
  }

  private double simulate(Game<A, ?> start, long deadlineNanos) {
    Game<A, ?> game = start;
    if (reuseTranspositions) {
      Double cached = transpositionRewardCache.get(stateKey(game));
      if (cached != null) {
        return cached;
      }
    }
    Set<String> visited = new HashSet<>();
    visited.add(stateKey(game));

    int depth = 0;
    while (!game.isGameOver() && depth < rolloutDepth && !isDeadlineReached(deadlineNanos)) {
      List<A> actions = orderedActions(game);
      if (actions.isEmpty()) {
        break;
      }
      A action = selectRolloutAction(game, actions);
      game = game.doAction(action);
      if (!visited.add(stateKey(game))) {
        double reward = cutoffReward(game);
        cacheReward(start, reward);
        rolloutDepthThisDecision += depth;
        return reward;
      }
      depth++;
    }

    double reward;
    if (game.isGameOver()) {
      reward = game.getUtilityValue(playerId);
    } else {
      reward = cutoffReward(game);
    }
    cacheReward(start, reward);
    rolloutDepthThisDecision += depth;
    return reward;
  }

  private void cacheReward(Game<A, ?> game, double reward) {
    if (reuseTranspositions) {
      transpositionRewardCache.put(stateKey(game), reward);
    }
  }

  private void backpropagate(SearchNode<A> node, double reward) {
    SearchNode<A> current = node;
    while (current != null) {
      current.visits++;
      current.totalReward += reward;
      current = current.parent;
    }
  }

  private A bestRootAction(SearchNode<A> root, A fallbackAction) {
    SearchNode<A> best = null;
    for (SearchNode<A> child : root.children) {
      if (best == null
          || child.visits > best.visits
          || (child.visits == best.visits && child.averageReward() > best.averageReward())
          || (child.visits == best.visits
              && child.averageReward() == best.averageReward()
              && child.actionOrder < best.actionOrder)) {
        best = child;
      }
    }
    return best == null ? fallbackAction : best.actionFromParent;
  }

  private static long deadlineNanos(long computationTime, TimeUnit timeUnit) {
    long budgetNanos = timeUnit.toNanos(computationTime);
    if (budgetNanos <= 0L) {
      return System.nanoTime();
    }
    budgetNanos = Math.max(1L, (budgetNanos * 8L) / 10L);
    long now = System.nanoTime();
    long deadline = now + budgetNanos;
    return deadline < now ? Long.MAX_VALUE : deadline;
  }

  private static boolean isDeadlineReached(long deadlineNanos) {
    return System.nanoTime() >= deadlineNanos || Thread.currentThread().isInterrupted();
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

  private static long resolveLong(String propertyName, long defaultValue) {
    String configuredValue = System.getProperty(propertyName);
    if (configuredValue == null || configuredValue.isBlank()) {
      return defaultValue;
    }
    return Long.parseLong(configuredValue);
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

  private static double resolvePositiveDouble(String propertyName, double defaultValue) {
    double value = resolveNonNegativeDouble(propertyName, defaultValue);
    if (value <= 0D) {
      throw new IllegalArgumentException(propertyName + " must be > 0");
    }
    return value;
  }

  private static boolean resolveBoolean(String propertyName, boolean defaultValue) {
    String configuredValue = System.getProperty(propertyName);
    return configuredValue == null || configuredValue.isBlank()
        ? defaultValue
        : Boolean.parseBoolean(configuredValue);
  }

  private static String stateKey(Game<?, ?> game) {
    Object stateHash = reflectiveStateHash(game);
    if (stateHash != null) {
      return game.getClass().getName() + ":stateHash:" + stateHash;
    }
    return game.getClass().getName()
        + ":player:" + game.getCurrentPlayer()
        + ":actions:" + game.getNumberOfActions()
        + ":text:" + game.toTextRepresentation()
        + ":board:" + game.getBoard();
  }

  private static Object reflectiveStateHash(Game<?, ?> game) {
    try {
      Method method = game.getClass().getMethod("stateHash");
      Object value = method.invoke(game);
      return value instanceof Number ? value : null;
    } catch (NoSuchMethodException | IllegalAccessException | InvocationTargetException e) {
      return null;
    }
  }

  protected interface SearchNodeView<A> {
    Game<A, ?> game();

    int visits();

    double averageReward();

    double heuristic();
  }

  protected static final class SearchNode<A> implements SearchNodeView<A> {
    private final Game<A, ?> game;
    private final SearchNode<A> parent;
    private final A actionFromParent;
    private final int actionOrder;
    private final List<A> untriedActions;
    private final List<SearchNode<A>> children;
    private final double heuristic;
    private int visits;
    private double totalReward;

    private SearchNode(Game<A, ?> game, SearchNode<A> parent, A actionFromParent, int actionOrder,
        List<A> untriedActions, double heuristic) {
      this.game = game;
      this.parent = parent;
      this.actionFromParent = actionFromParent;
      this.actionOrder = actionOrder;
      this.untriedActions = new ArrayList<>(untriedActions);
      this.children = new ArrayList<>();
      this.heuristic = heuristic;
    }

    @Override
    public Game<A, ?> game() {
      return game;
    }

    @Override
    public int visits() {
      return visits;
    }

    @Override
    public double averageReward() {
      return visits == 0 ? 0D : totalReward / visits;
    }

    @Override
    public double heuristic() {
      return heuristic;
    }
  }
}
