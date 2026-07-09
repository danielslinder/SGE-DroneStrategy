package at.ac.tuwien.ifs.sge.agent.mcts;

import at.ac.tuwien.ifs.sge.engine.Logger;
import at.ac.tuwien.ifs.sge.game.Game;
import java.util.ArrayList;
import java.util.List;

public class VanillaMonteCarloTreeSearchAgent<G extends Game<A, ?>, A>
    extends AbstractMonteCarloTreeSearchAgent<G, A> {

  public VanillaMonteCarloTreeSearchAgent() {
    super();
  }

  public VanillaMonteCarloTreeSearchAgent(Logger log) {
    super(log);
  }

  public VanillaMonteCarloTreeSearchAgent(long seed, int maxIterations, int rolloutDepth,
      double exploration) {
    super(seed, maxIterations, rolloutDepth, exploration);
  }

  @Override
  protected List<A> orderedActions(Game<A, ?> game) {
    return new ArrayList<>(game.getPossibleActions());
  }
}
