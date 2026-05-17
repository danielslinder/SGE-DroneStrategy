package at.ac.tuwien.ifs.sge.agent.randomagent;

import at.ac.tuwien.ifs.sge.agent.AbstractGameAgent;
import at.ac.tuwien.ifs.sge.agent.GameAgent;
import at.ac.tuwien.ifs.sge.engine.Logger;
import at.ac.tuwien.ifs.sge.game.Game;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.concurrent.TimeUnit;

public class RandomAgent<G extends Game<A, ?>, A> extends AbstractGameAgent<G, A>
    implements GameAgent<G, A> {

  public static final long DEFAULT_SEED = 20260325L;
  public static final String SEED_PROPERTY = "sge.random.seed";

  private final long seed;

  public RandomAgent() {
    this((Logger) null);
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
    Set<A> possibleActions = game.getPossibleActions();
    if (possibleActions.isEmpty()) {
      return null;
    }

    List<A> actions = new ArrayList<>(possibleActions);
    return actions.get(random.nextInt(actions.size()));
  }

  private static long resolveSeed() {
    String configuredSeed = System.getProperty(SEED_PROPERTY);
    if (configuredSeed == null || configuredSeed.isBlank()) {
      return DEFAULT_SEED;
    }
    return Long.parseLong(configuredSeed);
  }
}
