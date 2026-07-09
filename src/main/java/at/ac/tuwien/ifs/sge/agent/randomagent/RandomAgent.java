package at.ac.tuwien.ifs.sge.agent.randomagent;

import at.ac.tuwien.ifs.sge.agent.AbstractGameAgent;
import at.ac.tuwien.ifs.sge.agent.AgentDecisionStats;
import at.ac.tuwien.ifs.sge.agent.GameAgent;
import at.ac.tuwien.ifs.sge.agent.InstrumentedAgent;
import at.ac.tuwien.ifs.sge.engine.Logger;
import at.ac.tuwien.ifs.sge.game.Game;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.concurrent.TimeUnit;

public class RandomAgent<G extends Game<A, ?>, A> extends AbstractGameAgent<G, A>
    implements GameAgent<G, A>, InstrumentedAgent {

  public static final long DEFAULT_SEED = 20260325L;
  public static final String SEED_PROPERTY = "sge.random.seed";

  private final long seed;
  private AgentDecisionStats lastDecisionStats = AgentDecisionStats.EMPTY;

  public RandomAgent() {
    this(null);
  }

  public RandomAgent(Logger log) {
    this(resolveSeed(), log);
  }

  public RandomAgent(long seed) {
    this(seed, null);
  }

  public RandomAgent(long seed, Logger log) {
    super(log);
    this.seed = seed;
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
    Set<A> possibleActions = game.getPossibleActions();
    if (possibleActions.isEmpty()) {
      lastDecisionStats = new AgentDecisionStats(System.nanoTime() - start, 0, 0, 0, 0, -1, "no-actions");
      return null;
    }

    List<A> actions = new ArrayList<>(possibleActions);
    int selected = random.nextInt(actions.size());
    lastDecisionStats = new AgentDecisionStats(System.nanoTime() - start, 1, 0, 0,
        actions.size(), selected, "selected");
    return actions.get(selected);
  }

  @Override
  public AgentDecisionStats lastDecisionStats() {
    return lastDecisionStats;
  }

  private static long resolveSeed() {
    String configuredSeed = System.getProperty(SEED_PROPERTY);
    if (configuredSeed == null || configuredSeed.isBlank()) {
      return DEFAULT_SEED;
    }
    return Long.parseLong(configuredSeed);
  }
}
