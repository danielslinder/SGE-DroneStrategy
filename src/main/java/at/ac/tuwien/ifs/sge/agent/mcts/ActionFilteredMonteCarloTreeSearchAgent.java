package at.ac.tuwien.ifs.sge.agent.mcts;

import at.ac.tuwien.ifs.sge.engine.Logger;
import at.ac.tuwien.ifs.sge.game.Game;
import java.util.ArrayList;
import java.util.List;

public class ActionFilteredMonteCarloTreeSearchAgent<G extends Game<A, ?>, A>
    extends AbstractMonteCarloTreeSearchAgent<G, A> {

  public static final int DEFAULT_ACTION_LIMIT = 24;
  public static final String ACTION_LIMIT_PROPERTY = "sge.mcts.actionFilterLimit";

  private final int actionLimit;

  public ActionFilteredMonteCarloTreeSearchAgent() {
    this(null);
  }

  public ActionFilteredMonteCarloTreeSearchAgent(Logger log) {
    this(resolveActionLimit(), log);
  }

  public ActionFilteredMonteCarloTreeSearchAgent(int actionLimit, Logger log) {
    super(log);
    if (actionLimit <= 0) {
      throw new IllegalArgumentException("actionLimit must be > 0");
    }
    this.actionLimit = actionLimit;
  }

  @Override
  protected List<A> orderedActions(Game<A, ?> game) {
    List<A> ordered = super.orderedActions(game);
    return new ArrayList<>(ordered.subList(0, Math.min(actionLimit, ordered.size())));
  }

  private static int resolveActionLimit() {
    String configured = System.getProperty(ACTION_LIMIT_PROPERTY);
    if (configured == null || configured.isBlank()) {
      return DEFAULT_ACTION_LIMIT;
    }
    return Integer.parseInt(configured);
  }
}
