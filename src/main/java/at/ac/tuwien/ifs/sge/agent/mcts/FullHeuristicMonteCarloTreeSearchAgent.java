package at.ac.tuwien.ifs.sge.agent.mcts;

import at.ac.tuwien.ifs.sge.engine.Logger;
import at.ac.tuwien.ifs.sge.game.Game;

public class FullHeuristicMonteCarloTreeSearchAgent<G extends Game<A, ?>, A>
    extends HeuristicMonteCarloTreeSearchAgent<G, A> {

  public FullHeuristicMonteCarloTreeSearchAgent() {
    super();
  }

  public FullHeuristicMonteCarloTreeSearchAgent(Logger log) {
    super(log);
  }

  public FullHeuristicMonteCarloTreeSearchAgent(long seed, int maxIterations, int rolloutDepth,
      double exploration, int heuristicActionLimit, double heuristicBias,
      double heuristicRolloutEpsilon) {
    super(seed, maxIterations, rolloutDepth, exploration, heuristicActionLimit, heuristicBias,
        heuristicRolloutEpsilon);
  }
}
