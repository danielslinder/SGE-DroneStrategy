package at.ac.tuwien.ifs.sge.agent.mcts;

import at.ac.tuwien.ifs.sge.engine.Logger;
import at.ac.tuwien.ifs.sge.game.Game;
import java.util.List;

public class HeuristicRolloutMonteCarloTreeSearchAgent<G extends Game<A, ?>, A>
    extends AbstractMonteCarloTreeSearchAgent<G, A> {

  public static final double DEFAULT_ROLLOUT_EPSILON = 0.10D;
  public static final String ROLLOUT_EPSILON_PROPERTY = "sge.mcts.rolloutEpsilon";

  private final double rolloutEpsilon;

  public HeuristicRolloutMonteCarloTreeSearchAgent() {
    this(null);
  }

  public HeuristicRolloutMonteCarloTreeSearchAgent(Logger log) {
    this(resolveRolloutEpsilon(), log);
  }

  public HeuristicRolloutMonteCarloTreeSearchAgent(double rolloutEpsilon, Logger log) {
    super(log);
    if (rolloutEpsilon < 0D || rolloutEpsilon > 1D || Double.isNaN(rolloutEpsilon)) {
      throw new IllegalArgumentException("rolloutEpsilon must be in [0, 1]");
    }
    this.rolloutEpsilon = rolloutEpsilon;
  }

  @Override
  protected A selectRolloutAction(Game<A, ?> game, List<A> actions) {
    if (actions.size() == 1 || random.nextDouble() >= rolloutEpsilon) {
      return actions.get(0);
    }
    return actions.get(random.nextInt(actions.size()));
  }

  @Override
  protected double cutoffReward(Game<A, ?> game) {
    return 0.5D + (0.5D * normalizedHeuristic(game));
  }

  private static double resolveRolloutEpsilon() {
    String configured = System.getProperty(ROLLOUT_EPSILON_PROPERTY);
    return configured == null || configured.isBlank()
        ? DEFAULT_ROLLOUT_EPSILON
        : Double.parseDouble(configured);
  }
}
