package at.ac.tuwien.ifs.sge.agent.searchagent;

import at.ac.tuwien.ifs.sge.agent.AbstractGameAgent;
import at.ac.tuwien.ifs.sge.agent.GameAgent;
import at.ac.tuwien.ifs.sge.engine.Logger;
import at.ac.tuwien.ifs.sge.game.Game;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.concurrent.TimeUnit;

abstract class AbstractSearchAgent<G extends Game<A, ?>, A> extends AbstractGameAgent<G, A>
    implements GameAgent<G, A> {

  static final int DEFAULT_MAX_DEPTH = 4;
  static final int DEFAULT_MAX_NODES = 10_000;
  static final String MAX_DEPTH_PROPERTY = "sge.search.maxDepth";
  static final String MAX_NODES_PROPERTY = "sge.search.maxNodes";

  private final int maxDepth;
  private final int maxNodes;

  AbstractSearchAgent() {
    this(null);
  }

  AbstractSearchAgent(Logger log) {
    this(resolvePositiveInt(MAX_DEPTH_PROPERTY, DEFAULT_MAX_DEPTH),
        resolvePositiveInt(MAX_NODES_PROPERTY, DEFAULT_MAX_NODES), log);
  }

  AbstractSearchAgent(int maxDepth, int maxNodes) {
    this(maxDepth, maxNodes, null);
  }

  AbstractSearchAgent(int maxDepth, int maxNodes, Logger log) {
    super(log);
    if (maxDepth <= 0) {
      throw new IllegalArgumentException("maxDepth must be > 0");
    }
    if (maxNodes <= 0) {
      throw new IllegalArgumentException("maxNodes must be > 0");
    }
    this.maxDepth = maxDepth;
    this.maxNodes = maxNodes;
  }

  @Override
  public A computeNextAction(G game, long computationTime, TimeUnit timeUnit) {
    Set<A> possibleActions = game.getPossibleActions();
    if (possibleActions.isEmpty()) {
      return null;
    }

    List<A> rootActions = new ArrayList<>(possibleActions);
    A fallbackAction = rootActions.get(0);
    A bestAction = fallbackAction;
    double bestHeuristic = Double.NEGATIVE_INFINITY;
    int searchedNodes = 0;

    long deadlineNanos = deadlineNanos(computationTime, timeUnit);

    Frontier<A> frontier = newFrontier();
    Set<String> visited = new HashSet<>();
    visited.add(stateKey(game));
    List<SearchNode<A>> rootChildren = new ArrayList<>();

    for (A action : rootActions) {
      if (isDeadlineReached(deadlineNanos) || searchedNodes >= maxNodes) {
        break;
      }
      Game<A, ?> child = game.doAction(action);
      searchedNodes++;
      String childKey = stateKey(child);
      if (!visited.add(childKey)) {
        continue;
      }
      double heuristic = child.getHeuristicValue(playerId);
      if (heuristic > bestHeuristic) {
        bestHeuristic = heuristic;
        bestAction = action;
      }
      if (isWinningForAgent(child)) {
        return action;
      }
      if (!child.isGameOver() && maxDepth > 1 && child.getCurrentPlayer() == playerId) {
        rootChildren.add(new SearchNode<>(child, action, 1));
      }
    }
    addChildren(frontier, rootChildren);

    while (!frontier.isEmpty() && !isDeadlineReached(deadlineNanos) && searchedNodes < maxNodes) {
      SearchNode<A> node = frontier.remove();
      List<A> actions = new ArrayList<>(node.game.getPossibleActions());
      List<SearchNode<A>> children = new ArrayList<>();

      for (A action : actions) {
        if (isDeadlineReached(deadlineNanos) || searchedNodes >= maxNodes) {
          break;
        }
        Game<A, ?> child = node.game.doAction(action);
        searchedNodes++;
        String childKey = stateKey(child);
        if (!visited.add(childKey)) {
          continue;
        }
        double heuristic = child.getHeuristicValue(playerId);
        if (heuristic > bestHeuristic) {
          bestHeuristic = heuristic;
          bestAction = node.firstAction;
        }
        if (isWinningForAgent(child)) {
          return node.firstAction;
        }
        if (!child.isGameOver() && node.depth + 1 < maxDepth && child.getCurrentPlayer() == playerId) {
          children.add(new SearchNode<>(child, node.firstAction, node.depth + 1));
        }
      }

      addChildren(frontier, children);
    }

    return bestAction;
  }

  protected abstract Frontier<A> newFrontier();

  protected abstract void addChildren(Frontier<A> frontier, List<SearchNode<A>> children);

  private boolean isWinningForAgent(Game<A, ?> game) {
    return game.isGameOver() && game.getUtilityValue(playerId) > 0D;
  }

  private static long deadlineNanos(long computationTime, TimeUnit timeUnit) {
    long budgetNanos = timeUnit.toNanos(computationTime);
    if (budgetNanos <= 0L) {
      return System.nanoTime();
    }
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

  private static String stateKey(Game<?, ?> game) {
    Object stateHash = reflectiveStateHash(game);
    if (stateHash != null) {
      return game.getClass().getName() + ":stateHash:" + stateHash;
    }
    return game.getClass().getName()
        + ":player:" + game.getCurrentPlayer()
        + ":actions:" + game.getNumberOfActions()
        + ":text:" + game.toTextRepresentation()
        + ":board:" + String.valueOf(game.getBoard());
  }

  private static Object reflectiveStateHash(Game<?, ?> game) {
    try {
      Method method = game.getClass().getMethod("stateHash");
      Object value = method.invoke(game);
      return value instanceof Number ? value : null;
    } catch (NoSuchMethodException e) {
      return null;
    } catch (IllegalAccessException | InvocationTargetException e) {
      return null;
    }
  }

  protected interface Frontier<A> {
    void add(SearchNode<A> node);

    SearchNode<A> remove();

    boolean isEmpty();
  }

  protected static final class SearchNode<A> {
    private final Game<A, ?> game;
    private final A firstAction;
    private final int depth;

    private SearchNode(Game<A, ?> game, A firstAction, int depth) {
      this.game = game;
      this.firstAction = firstAction;
      this.depth = depth;
    }
  }
}
