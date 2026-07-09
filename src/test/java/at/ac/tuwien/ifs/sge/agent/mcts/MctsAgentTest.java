package at.ac.tuwien.ifs.sge.agent.mcts;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import at.ac.tuwien.ifs.sge.game.ActionRecord;
import at.ac.tuwien.ifs.sge.game.Game;
import at.ac.tuwien.ifs.sge.game.drone.DroneAction;
import at.ac.tuwien.ifs.sge.game.drone.DroneConfiguration;
import at.ac.tuwien.ifs.sge.game.drone.DroneTerminalReason;
import at.ac.tuwien.ifs.sge.game.drone.DroneTactics;
import at.ac.tuwien.ifs.sge.game.drone.DroneUnitType;
import at.ac.tuwien.ifs.sge.game.drone.GridPosition;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

class MctsAgentTest {

  @AfterEach
  void clearMctsProperties() {
    System.clearProperty(AbstractMonteCarloTreeSearchAgent.SEED_PROPERTY);
    System.clearProperty(AbstractMonteCarloTreeSearchAgent.MAX_ITERATIONS_PROPERTY);
    System.clearProperty(AbstractMonteCarloTreeSearchAgent.ROLLOUT_DEPTH_PROPERTY);
    System.clearProperty(AbstractMonteCarloTreeSearchAgent.EXPLORATION_PROPERTY);
    System.clearProperty(AbstractMonteCarloTreeSearchAgent.PROGRESSIVE_WIDENING_PROPERTY);
    System.clearProperty(AbstractMonteCarloTreeSearchAgent.PROGRESSIVE_WIDENING_CONSTANT_PROPERTY);
    System.clearProperty(AbstractMonteCarloTreeSearchAgent.REUSE_TRANSPOSITIONS_PROPERTY);
    System.clearProperty(ActionFilteredMonteCarloTreeSearchAgent.ACTION_LIMIT_PROPERTY);
    System.clearProperty(HeuristicRolloutMonteCarloTreeSearchAgent.ROLLOUT_EPSILON_PROPERTY);
    System.clearProperty(HeuristicMonteCarloTreeSearchAgent.HEURISTIC_ACTION_LIMIT_PROPERTY);
    System.clearProperty(HeuristicMonteCarloTreeSearchAgent.HEURISTIC_BIAS_PROPERTY);
    System.clearProperty(HeuristicMonteCarloTreeSearchAgent.HEURISTIC_ROLLOUT_EPSILON_PROPERTY);
  }

  @Test
  void baselineMctsSelectsLegalDroneAction() {
    DroneTactics game = new DroneTactics();
    MonteCarloTreeSearchAgent<DroneTactics, DroneAction> agent =
        new MonteCarloTreeSearchAgent<>(7L, 40, 20, Math.sqrt(2D));
    agent.setUp(game.getNumberOfPlayers(), game.getCurrentPlayer());

    DroneAction action = agent.computeNextAction(game, 1, TimeUnit.SECONDS);

    assertTrue(game.isValidAction(action));
  }

  @Test
  void baselineMctsFinishesImmediateDroneBaseKill() {
    DroneTactics game = new DroneTactics(immediateBaseKillConfiguration());
    MonteCarloTreeSearchAgent<DroneTactics, DroneAction> agent =
        new MonteCarloTreeSearchAgent<>(7L, 20, 8, Math.sqrt(2D));
    agent.setUp(game.getNumberOfPlayers(), game.getCurrentPlayer());

    DroneAction action = agent.computeNextAction(game, 1, TimeUnit.SECONDS);
    game = (DroneTactics) game.doAction(action);

    assertTrue(game.isGameOver());
    assertEquals(DroneTerminalReason.ATTACKER_DESTROYED_DEFENDER_BASE,
        game.getBoard().terminalReason().orElseThrow());
  }

  @Test
  void baselineMctsReturnsImmediateWinningAction() {
    ImmediateWinGame game = new ImmediateWinGame(ImmediateWinState.START);
    MonteCarloTreeSearchAgent<ImmediateWinGame, String> agent =
        new MonteCarloTreeSearchAgent<>(11L, 10, 5, Math.sqrt(2D));
    agent.setUp(game.getNumberOfPlayers(), game.getCurrentPlayer());

    assertEquals("WIN", agent.computeNextAction(game, 1, TimeUnit.SECONDS));
  }

  @Test
  void baselineMctsIsDeterministicForSameSeedAndBudget() {
    DroneTactics game = new DroneTactics();
    MonteCarloTreeSearchAgent<DroneTactics, DroneAction> first =
        new MonteCarloTreeSearchAgent<>(13L, 60, 30, Math.sqrt(2D));
    MonteCarloTreeSearchAgent<DroneTactics, DroneAction> second =
        new MonteCarloTreeSearchAgent<>(13L, 60, 30, Math.sqrt(2D));
    first.setUp(game.getNumberOfPlayers(), game.getCurrentPlayer());
    second.setUp(game.getNumberOfPlayers(), game.getCurrentPlayer());

    assertEquals(
        first.computeNextAction(game, 1, TimeUnit.SECONDS),
        second.computeNextAction(game, 1, TimeUnit.SECONDS)
    );
  }

  @Test
  void opponentNodesAreHandledAdversarially() {
    AdversarialTrapGame game = new AdversarialTrapGame(AdversarialTrapState.START);
    MonteCarloTreeSearchAgent<AdversarialTrapGame, String> agent =
        new MonteCarloTreeSearchAgent<>(17L, 200, 8, Math.sqrt(2D));
    agent.setUp(game.getNumberOfPlayers(), game.getCurrentPlayer());

    assertEquals("SAFE", agent.computeNextAction(game, 1, TimeUnit.SECONDS));
  }

  @Test
  void terminalEmptyActionGamesReturnNull() {
    EmptyActionGame game = new EmptyActionGame();
    MonteCarloTreeSearchAgent<EmptyActionGame, String> agent =
        new MonteCarloTreeSearchAgent<>(19L, 10, 5, Math.sqrt(2D));
    agent.setUp(game.getNumberOfPlayers(), game.getCurrentPlayer());

    assertNull(agent.computeNextAction(game, 1, TimeUnit.SECONDS));
  }

  @Test
  void invalidMctsSystemPropertiesAreRejected() {
    System.setProperty(AbstractMonteCarloTreeSearchAgent.MAX_ITERATIONS_PROPERTY, "0");

    assertThrows(IllegalArgumentException.class, MonteCarloTreeSearchAgent::new);
  }

  @Test
  void invalidHeuristicMctsSystemPropertiesAreRejected() {
    System.setProperty(
        HeuristicMonteCarloTreeSearchAgent.HEURISTIC_ROLLOUT_EPSILON_PROPERTY, "2");

    assertThrows(IllegalArgumentException.class, HeuristicMonteCarloTreeSearchAgent::new);
  }

  @Test
  void heuristicMctsSelectsLegalDroneAction() {
    DroneTactics game = new DroneTactics();
    HeuristicMonteCarloTreeSearchAgent<DroneTactics, DroneAction> agent =
        new HeuristicMonteCarloTreeSearchAgent<>(23L, 40, 20, Math.sqrt(2D), 12, 0.35D, 0.15D);
    agent.setUp(game.getNumberOfPlayers(), game.getCurrentPlayer());

    DroneAction action = agent.computeNextAction(game, 1, TimeUnit.SECONDS);

    assertTrue(game.isValidAction(action));
  }

  @Test
  void mctsAblationVariantsSelectLegalActionsAndPopulateStats() {
    System.setProperty(AbstractMonteCarloTreeSearchAgent.MAX_ITERATIONS_PROPERTY, "20");
    System.setProperty(AbstractMonteCarloTreeSearchAgent.ROLLOUT_DEPTH_PROPERTY, "10");
    System.setProperty(AbstractMonteCarloTreeSearchAgent.PROGRESSIVE_WIDENING_PROPERTY, "true");
    System.setProperty(AbstractMonteCarloTreeSearchAgent.REUSE_TRANSPOSITIONS_PROPERTY, "true");
    System.setProperty(ActionFilteredMonteCarloTreeSearchAgent.ACTION_LIMIT_PROPERTY, "8");

    DroneTactics game = new DroneTactics();
    List<AbstractMonteCarloTreeSearchAgent<DroneTactics, DroneAction>> agents = List.of(
        new VanillaMonteCarloTreeSearchAgent<>(),
        new ActionFilteredMonteCarloTreeSearchAgent<>(),
        new HeuristicRolloutMonteCarloTreeSearchAgent<>(),
        new FullHeuristicMonteCarloTreeSearchAgent<>()
    );

    for (AbstractMonteCarloTreeSearchAgent<DroneTactics, DroneAction> agent : agents) {
      agent.setUp(game.getNumberOfPlayers(), game.getCurrentPlayer());
      DroneAction action = agent.computeNextAction(game, 1, TimeUnit.SECONDS);

      assertTrue(game.isValidAction(action), agent.getClass().getSimpleName());
      assertTrue(agent.lastDecisionStats().legalActionCount() > 0,
          agent.getClass().getSimpleName());
      assertTrue(agent.lastDecisionStats().elapsedNanos() >= 0,
          agent.getClass().getSimpleName());
    }
  }

  private static DroneConfiguration immediateBaseKillConfiguration() {
    return new DroneConfiguration(
        5,
        3,
        12,
        4,
        4,
        0,
        10,
        2,
        3,
        new GridPosition(0, 1),
        new GridPosition(4, 1),
        List.of(),
        List.of(),
        List.of(new DroneConfiguration.InitialUnitPlacement(DroneUnitType.STRIKER, new GridPosition(3, 1)))
    );
  }

  @Test
  void heuristicMctsRespectsActionLimitAndTurnPerspective() {
    InspectableHeuristicAgent agent =
        new InspectableHeuristicAgent(29L, 10, 5, Math.sqrt(2D), 2, 0.35D, 0D);
    agent.setUp(2, 0);

    assertEquals(List.of("A4", "A3"), agent.inspect(new HeuristicOrderingGame(0)));
    assertEquals(List.of("A0", "A1"), agent.inspect(new HeuristicOrderingGame(1)));
  }

  private enum ImmediateWinState {
    START,
    TRAP,
    WIN
  }

  private static final class ImmediateWinGame implements Game<String, String> {
    private final ImmediateWinState state;

    private ImmediateWinGame(ImmediateWinState state) {
      this.state = state;
    }

    public long stateHash() {
      return state.ordinal();
    }

    @Override
    public boolean isGameOver() {
      return state != ImmediateWinState.START;
    }

    @Override
    public int getMinimumNumberOfPlayers() {
      return 2;
    }

    @Override
    public int getMaximumNumberOfPlayers() {
      return 2;
    }

    @Override
    public int getNumberOfPlayers() {
      return 2;
    }

    @Override
    public int getCurrentPlayer() {
      return 0;
    }

    @Override
    public double getUtilityValue(int player) {
      return state == ImmediateWinState.WIN && player == 0 ? 1D : 0D;
    }

    @Override
    public Set<String> getPossibleActions() {
      LinkedHashSet<String> actions = new LinkedHashSet<>();
      if (state == ImmediateWinState.START) {
        actions.add("TRAP");
        actions.add("WIN");
      }
      return actions;
    }

    @Override
    public String getBoard() {
      return state.name();
    }

    @Override
    public Game<String, String> doAction(String action) {
      if ("WIN".equals(action)) {
        return new ImmediateWinGame(ImmediateWinState.WIN);
      }
      if ("TRAP".equals(action)) {
        return new ImmediateWinGame(ImmediateWinState.TRAP);
      }
      throw new IllegalArgumentException("Invalid action: " + action);
    }

    @Override
    public String determineNextAction() {
      return null;
    }

    @Override
    public List<ActionRecord<String>> getActionRecords() {
      return new ArrayList<>();
    }

    @Override
    public boolean isCanonical() {
      return true;
    }

    @Override
    public Game<String, String> getGame(int player) {
      return this;
    }
  }

  private enum AdversarialTrapState {
    START,
    BAIT,
    SAFE,
    ROOT_WIN,
    ROOT_LOSS,
    ROOT_ADVANTAGE
  }

  private static final class AdversarialTrapGame implements Game<String, String> {
    private final AdversarialTrapState state;

    private AdversarialTrapGame(AdversarialTrapState state) {
      this.state = state;
    }

    public long stateHash() {
      return state.ordinal();
    }

    @Override
    public boolean isGameOver() {
      return state == AdversarialTrapState.ROOT_WIN
          || state == AdversarialTrapState.ROOT_LOSS
          || state == AdversarialTrapState.ROOT_ADVANTAGE;
    }

    @Override
    public int getMinimumNumberOfPlayers() {
      return 2;
    }

    @Override
    public int getMaximumNumberOfPlayers() {
      return 2;
    }

    @Override
    public int getNumberOfPlayers() {
      return 2;
    }

    @Override
    public int getCurrentPlayer() {
      return state == AdversarialTrapState.START ? 0 : 1;
    }

    @Override
    public double getUtilityValue(int player) {
      if (state == AdversarialTrapState.ROOT_WIN) {
        return player == 0 ? 1D : 0D;
      }
      if (state == AdversarialTrapState.ROOT_LOSS) {
        return player == 0 ? 0D : 1D;
      }
      if (state == AdversarialTrapState.ROOT_ADVANTAGE) {
        return player == 0 ? 0.7D : 0.3D;
      }
      return 0D;
    }

    @Override
    public Set<String> getPossibleActions() {
      LinkedHashSet<String> actions = new LinkedHashSet<>();
      if (state == AdversarialTrapState.START) {
        actions.add("BAIT");
        actions.add("SAFE");
      } else if (state == AdversarialTrapState.BAIT) {
        actions.add("HELP_ROOT");
        actions.add("REFUTE");
      } else if (state == AdversarialTrapState.SAFE) {
        actions.add("ACCEPT");
      }
      return actions;
    }

    @Override
    public String getBoard() {
      return state.name();
    }

    @Override
    public Game<String, String> doAction(String action) {
      switch (action) {
        case "BAIT":
          return new AdversarialTrapGame(AdversarialTrapState.BAIT);
        case "SAFE":
          return new AdversarialTrapGame(AdversarialTrapState.SAFE);
        case "HELP_ROOT":
          return new AdversarialTrapGame(AdversarialTrapState.ROOT_WIN);
        case "REFUTE":
          return new AdversarialTrapGame(AdversarialTrapState.ROOT_LOSS);
        case "ACCEPT":
          return new AdversarialTrapGame(AdversarialTrapState.ROOT_ADVANTAGE);
        default:
          throw new IllegalArgumentException("Invalid action: " + action);
      }
    }

    @Override
    public String determineNextAction() {
      return null;
    }

    @Override
    public List<ActionRecord<String>> getActionRecords() {
      return new ArrayList<>();
    }

    @Override
    public boolean isCanonical() {
      return true;
    }

    @Override
    public Game<String, String> getGame(int player) {
      return this;
    }
  }

  private static final class HeuristicOrderingGame implements Game<String, String> {
    private final int currentPlayer;
    private final String board;

    private HeuristicOrderingGame(int currentPlayer) {
      this(currentPlayer, "ROOT");
    }

    private HeuristicOrderingGame(int currentPlayer, String board) {
      this.currentPlayer = currentPlayer;
      this.board = board;
    }

    @Override
    public boolean isGameOver() {
      return !"ROOT".equals(board);
    }

    @Override
    public int getMinimumNumberOfPlayers() {
      return 2;
    }

    @Override
    public int getMaximumNumberOfPlayers() {
      return 2;
    }

    @Override
    public int getNumberOfPlayers() {
      return 2;
    }

    @Override
    public int getCurrentPlayer() {
      return currentPlayer;
    }

    @Override
    public double getUtilityValue(int player) {
      return 0D;
    }

    @Override
    public double getHeuristicValue(int player) {
      if (player != 0 || "ROOT".equals(board)) {
        return 0D;
      }
      return Double.parseDouble(board.substring(1)) * 10D;
    }

    @Override
    public Set<String> getPossibleActions() {
      if (!"ROOT".equals(board)) {
        return Collections.emptySet();
      }
      LinkedHashSet<String> actions = new LinkedHashSet<>();
      actions.add("A0");
      actions.add("A1");
      actions.add("A2");
      actions.add("A3");
      actions.add("A4");
      return actions;
    }

    @Override
    public String getBoard() {
      return board;
    }

    @Override
    public Game<String, String> doAction(String action) {
      return new HeuristicOrderingGame(currentPlayer == 0 ? 1 : 0, action);
    }

    @Override
    public String determineNextAction() {
      return null;
    }

    @Override
    public List<ActionRecord<String>> getActionRecords() {
      return new ArrayList<>();
    }

    @Override
    public boolean isCanonical() {
      return true;
    }

    @Override
    public Game<String, String> getGame(int player) {
      return this;
    }
  }

  private static final class InspectableHeuristicAgent
      extends HeuristicMonteCarloTreeSearchAgent<HeuristicOrderingGame, String> {

    private InspectableHeuristicAgent(long seed, int maxIterations, int rolloutDepth,
        double exploration, int heuristicActionLimit, double heuristicBias,
        double heuristicRolloutEpsilon) {
      super(seed, maxIterations, rolloutDepth, exploration, heuristicActionLimit, heuristicBias,
          heuristicRolloutEpsilon);
    }

    private List<String> inspect(HeuristicOrderingGame game) {
      return orderedActions(game);
    }
  }

  private static final class EmptyActionGame implements Game<String, Object> {

    @Override
    public boolean isGameOver() {
      return true;
    }

    @Override
    public int getMinimumNumberOfPlayers() {
      return 2;
    }

    @Override
    public int getMaximumNumberOfPlayers() {
      return 2;
    }

    @Override
    public int getNumberOfPlayers() {
      return 2;
    }

    @Override
    public int getCurrentPlayer() {
      return 0;
    }

    @Override
    public double getUtilityValue(int player) {
      return 0D;
    }

    @Override
    public Set<String> getPossibleActions() {
      return Collections.emptySet();
    }

    @Override
    public Object getBoard() {
      return new Object();
    }

    @Override
    public Game<String, Object> doAction(String action) {
      throw new IllegalStateException("Game is over.");
    }

    @Override
    public String determineNextAction() {
      return null;
    }

    @Override
    public List<ActionRecord<String>> getActionRecords() {
      return new ArrayList<>();
    }

    @Override
    public boolean isCanonical() {
      return true;
    }

    @Override
    public Game<String, Object> getGame(int player) {
      return this;
    }
  }
}
