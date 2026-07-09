package at.ac.tuwien.ifs.sge.agent.mcts;

import at.ac.tuwien.ifs.sge.engine.Logger;
import at.ac.tuwien.ifs.sge.game.Game;

public class MonteCarloTreeSearchAgent<G extends Game<A, ?>, A>
    extends AbstractMonteCarloTreeSearchAgent<G, A> {

  public MonteCarloTreeSearchAgent() {
    super();
  }

  public MonteCarloTreeSearchAgent(Logger log) {
    super(log);
  }

  public MonteCarloTreeSearchAgent(long seed, int maxIterations, int rolloutDepth,
      double exploration) {
    super(seed, maxIterations, rolloutDepth, exploration);
  }
}
