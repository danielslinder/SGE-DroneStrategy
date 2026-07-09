package at.ac.tuwien.ifs.sge.agent.greedy;

import at.ac.tuwien.ifs.sge.agent.AbstractGameAgent;
import at.ac.tuwien.ifs.sge.agent.AgentDecisionStats;
import at.ac.tuwien.ifs.sge.agent.GameAgent;
import at.ac.tuwien.ifs.sge.agent.InstrumentedAgent;
import at.ac.tuwien.ifs.sge.engine.Logger;
import at.ac.tuwien.ifs.sge.game.Game;
import at.ac.tuwien.ifs.sge.game.drone.DroneActionPrioritizer;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.concurrent.TimeUnit;

public class GreedyObjectiveAgent<G extends Game<A, ?>, A> extends AbstractGameAgent<G, A>
    implements GameAgent<G, A>, InstrumentedAgent {

  private AgentDecisionStats lastDecisionStats = AgentDecisionStats.EMPTY;

  public GreedyObjectiveAgent() {
    super();
  }

  public GreedyObjectiveAgent(Logger log) {
    super(log);
  }

  @Override
  public A computeNextAction(G game, long computationTime, TimeUnit timeUnit) {
    long start = System.nanoTime();
    List<A> actions = DroneActionPrioritizer.orderedActions(game, playerId);
    if (actions.isEmpty()) {
      lastDecisionStats = new AgentDecisionStats(System.nanoTime() - start, 0, 0, 0, 0, -1, "no-actions");
      return null;
    }

    List<ActionScore<A>> scored = new ArrayList<>();
    for (int i = 0; i < actions.size(); i++) {
      A action = actions.get(i);
      Game<A, ?> child = game.doAction(action);
      double score = child.isGameOver() && child.getUtilityValue(playerId) > 0D
          ? Double.POSITIVE_INFINITY
          : child.getHeuristicValue(playerId);
      scored.add(new ActionScore<>(action, score, i));
    }
    scored.sort(Comparator
        .comparingDouble((ActionScore<A> score) -> score.score).reversed()
        .thenComparingInt(score -> score.order));
    ActionScore<A> best = scored.get(0);
    lastDecisionStats = new AgentDecisionStats(System.nanoTime() - start, actions.size(),
        actions.size(), 0, actions.size(), best.order, "selected");
    return best.action;
  }

  @Override
  public AgentDecisionStats lastDecisionStats() {
    return lastDecisionStats;
  }

  private static final class ActionScore<A> {
    private final A action;
    private final double score;
    private final int order;

    private ActionScore(A action, double score, int order) {
      this.action = action;
      this.score = score;
      this.order = order;
    }
  }
}
