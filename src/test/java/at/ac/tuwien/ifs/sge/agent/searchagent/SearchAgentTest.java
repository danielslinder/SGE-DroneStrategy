package at.ac.tuwien.ifs.sge.agent.searchagent;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import at.ac.tuwien.ifs.sge.game.ActionRecord;
import at.ac.tuwien.ifs.sge.game.Game;
import at.ac.tuwien.ifs.sge.game.drone.DroneAction;
import at.ac.tuwien.ifs.sge.game.drone.DroneActionType;
import at.ac.tuwien.ifs.sge.game.drone.DroneConfiguration;
import at.ac.tuwien.ifs.sge.game.drone.DroneTerminalReason;
import at.ac.tuwien.ifs.sge.game.drone.DroneTactics;
import at.ac.tuwien.ifs.sge.game.drone.DroneUnitType;
import at.ac.tuwien.ifs.sge.game.drone.GridPosition;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

class SearchAgentTest {

  @AfterEach
  void clearSearchProperties() {
    System.clearProperty(AbstractSearchAgent.MAX_DEPTH_PROPERTY);
    System.clearProperty(AbstractSearchAgent.MAX_NODES_PROPERTY);
  }

  @Test
  void breadthFirstSearchSelectsLegalDroneAction() {
    DroneTactics game = new DroneTactics();
    BreadthFirstSearchAgent<DroneTactics, DroneAction> agent =
        new BreadthFirstSearchAgent<>(2, 100);
    agent.setUp(game.getNumberOfPlayers(), game.getCurrentPlayer());

    DroneAction action = agent.computeNextAction(game, 1, TimeUnit.SECONDS);

    assertTrue(game.isValidAction(action));
  }

  @Test
  void depthFirstSearchSelectsLegalDroneAction() {
    DroneTactics game = new DroneTactics();
    DepthFirstSearchAgent<DroneTactics, DroneAction> agent = new DepthFirstSearchAgent<>(2, 100);
    agent.setUp(game.getNumberOfPlayers(), game.getCurrentPlayer());

    DroneAction action = agent.computeNextAction(game, 1, TimeUnit.SECONDS);

    assertTrue(game.isValidAction(action));
  }

  @Test
  void agentsAreDeterministicForSameStateAndBudget() {
    DroneTactics game = new DroneTactics();
    BreadthFirstSearchAgent<DroneTactics, DroneAction> first =
        new BreadthFirstSearchAgent<>(2, 100);
    BreadthFirstSearchAgent<DroneTactics, DroneAction> second =
        new BreadthFirstSearchAgent<>(2, 100);
    first.setUp(game.getNumberOfPlayers(), game.getCurrentPlayer());
    second.setUp(game.getNumberOfPlayers(), game.getCurrentPlayer());

    assertEquals(
        first.computeNextAction(game, 1, TimeUnit.SECONDS),
        second.computeNextAction(game, 1, TimeUnit.SECONDS)
    );
  }

  @Test
  void systemPropertiesConfigureDefaultLimits() {
    System.setProperty(AbstractSearchAgent.MAX_DEPTH_PROPERTY, "3");
    System.setProperty(AbstractSearchAgent.MAX_NODES_PROPERTY, "10");
    BranchingGame game = new BranchingGame(BranchingState.START);
    BreadthFirstSearchAgent<BranchingGame, String> agent = new BreadthFirstSearchAgent<>();
    agent.setUp(game.getNumberOfPlayers(), game.getCurrentPlayer());

    assertEquals("B", agent.computeNextAction(game, 1, TimeUnit.SECONDS));
  }

  @Test
  void invalidSystemPropertyLimitIsRejected() {
    System.setProperty(AbstractSearchAgent.MAX_DEPTH_PROPERTY, "0");

    assertThrows(IllegalArgumentException.class, BreadthFirstSearchAgent::new);
  }

  @Test
  void winningActionBeatsHigherHeuristicFallback() {
    HeuristicTrapGame game = new HeuristicTrapGame(HeuristicTrapState.START);
    BreadthFirstSearchAgent<HeuristicTrapGame, String> agent =
        new BreadthFirstSearchAgent<>(2, 100);
    agent.setUp(game.getNumberOfPlayers(), game.getCurrentPlayer());

    assertEquals("WIN", agent.computeNextAction(game, 1, TimeUnit.SECONDS));
  }

  @Test
  void breadthFirstAndDepthFirstTraversalCanChooseDifferentWins() {
    BranchingGame game = new BranchingGame(BranchingState.START);
    BreadthFirstSearchAgent<BranchingGame, String> bfs = new BreadthFirstSearchAgent<>(3, 100);
    DepthFirstSearchAgent<BranchingGame, String> dfs = new DepthFirstSearchAgent<>(3, 100);
    bfs.setUp(game.getNumberOfPlayers(), game.getCurrentPlayer());
    dfs.setUp(game.getNumberOfPlayers(), game.getCurrentPlayer());

    assertEquals("B", bfs.computeNextAction(game, 1, TimeUnit.SECONDS));
    assertEquals("A", dfs.computeNextAction(game, 1, TimeUnit.SECONDS));
  }

  @Test
  void breadthFirstAndDepthFirstDroneMatchDoesNotOpenWithOnlyProduction() {
    DroneTactics game = new DroneTactics();
    BreadthFirstSearchAgent<DroneTactics, DroneAction> bfs = new BreadthFirstSearchAgent<>(4, 10_000);
    DepthFirstSearchAgent<DroneTactics, DroneAction> dfs = new DepthFirstSearchAgent<>(4, 10_000);
    bfs.setUp(game.getNumberOfPlayers(), 0);
    dfs.setUp(game.getNumberOfPlayers(), 1);

    boolean sawProgressAction = false;
    for (int i = 0; i < 12 && !game.isGameOver(); i++) {
      DroneAction action = game.getCurrentPlayer() == 0
          ? bfs.computeNextAction(game, 1, TimeUnit.SECONDS)
          : dfs.computeNextAction(game, 1, TimeUnit.SECONDS);
      assertTrue(game.isValidAction(action));
      if (action.type() != DroneActionType.PRODUCE) {
        sawProgressAction = true;
      }
      game = (DroneTactics) game.doAction(action);
    }

    assertTrue(sawProgressAction);
  }

  @Test
  void breadthFirstSearchFinishesImmediateDroneBaseKill() {
    DroneTactics game = new DroneTactics(immediateBaseKillConfiguration());
    BreadthFirstSearchAgent<DroneTactics, DroneAction> bfs = new BreadthFirstSearchAgent<>(2, 100);
    bfs.setUp(game.getNumberOfPlayers(), game.getCurrentPlayer());

    DroneAction action = bfs.computeNextAction(game, 1, TimeUnit.SECONDS);
    game = (DroneTactics) game.doAction(action);

    assertTrue(game.isGameOver());
    assertEquals(DroneTerminalReason.ATTACKER_DESTROYED_DEFENDER_BASE,
        game.getBoard().terminalReason().orElseThrow());
  }

  @Test
  void depthFirstDroneAgentDefendsAgainstAdjacentBaseThreat() {
    DroneConfiguration configuration = new DroneConfiguration(
        5,
        3,
        12,
        4,
        4,
        0,
        10,
        8,
        3,
        new GridPosition(0, 1),
        new GridPosition(4, 1),
        List.of(),
        List.of(),
        List.of(
            new DroneConfiguration.InitialUnitPlacement(DroneUnitType.STRIKER, new GridPosition(2, 1)),
            new DroneConfiguration.InitialUnitPlacement(DroneUnitType.INTERCEPTOR, new GridPosition(3, 2))
        )
    );
    DroneTactics game = new DroneTactics(configuration);
    game = (DroneTactics) game.doAction(DroneAction.move(1, new GridPosition(3, 1)));
    DepthFirstSearchAgent<DroneTactics, DroneAction> dfs = new DepthFirstSearchAgent<>(4, 10_000);
    dfs.setUp(game.getNumberOfPlayers(), game.getCurrentPlayer());

    DroneAction action = dfs.computeNextAction(game, 1, TimeUnit.SECONDS);

    assertTrue(action.type() == DroneActionType.ATTACK
        || (action.type() == DroneActionType.MOVE
        && action.destination().manhattanDistance(new GridPosition(3, 1)) == 1));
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
  void terminalEmptyActionGamesReturnNull() {
    BreadthFirstSearchAgent<EmptyActionGame, String> agent = new BreadthFirstSearchAgent<>(2, 100);
    EmptyActionGame game = new EmptyActionGame();
    agent.setUp(game.getNumberOfPlayers(), game.getCurrentPlayer());

    assertNull(agent.computeNextAction(game, 1, TimeUnit.SECONDS));
  }

  private enum BranchingState {
    START,
    A1,
    A2,
    A_WIN,
    B1,
    B_WIN
  }

  private static final class BranchingGame implements Game<String, String> {
    private final BranchingState state;
    private final List<ActionRecord<String>> records;

    private BranchingGame(BranchingState state) {
      this(state, new ArrayList<>());
    }

    private BranchingGame(BranchingState state, List<ActionRecord<String>> records) {
      this.state = state;
      this.records = records;
    }

    public long stateHash() {
      return state.ordinal();
    }

    @Override
    public boolean isGameOver() {
      return state == BranchingState.A_WIN || state == BranchingState.B_WIN;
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
      return isGameOver() && player == 0 ? 1D : 0D;
    }

    @Override
    public Set<String> getPossibleActions() {
      LinkedHashSet<String> actions = new LinkedHashSet<>();
      switch (state) {
        case START:
          actions.add("A");
          actions.add("B");
          break;
        case A1:
          actions.add("CONTINUE_A");
          break;
        case A2:
          actions.add("WIN_A");
          break;
        case B1:
          actions.add("WIN_B");
          break;
        default:
          break;
      }
      return actions;
    }

    @Override
    public String getBoard() {
      return state.name();
    }

    @Override
    public Game<String, String> doAction(String action) {
      BranchingState next;
      switch (action) {
        case "A":
          next = BranchingState.A1;
          break;
        case "B":
          next = BranchingState.B1;
          break;
        case "CONTINUE_A":
          next = BranchingState.A2;
          break;
        case "WIN_A":
          next = BranchingState.A_WIN;
          break;
        case "WIN_B":
          next = BranchingState.B_WIN;
          break;
        default:
          throw new IllegalArgumentException("Invalid action: " + action);
      }
      List<ActionRecord<String>> nextRecords = new ArrayList<>(records);
      nextRecords.add(new ActionRecord<>(0, action));
      return new BranchingGame(next, nextRecords);
    }

    @Override
    public String determineNextAction() {
      return null;
    }

    @Override
    public List<ActionRecord<String>> getActionRecords() {
      return records;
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

  private enum HeuristicTrapState {
    START,
    TRAP,
    WIN
  }

  private static final class HeuristicTrapGame implements Game<String, String> {
    private final HeuristicTrapState state;

    private HeuristicTrapGame(HeuristicTrapState state) {
      this.state = state;
    }

    public long stateHash() {
      return state.ordinal();
    }

    @Override
    public boolean isGameOver() {
      return state == HeuristicTrapState.WIN;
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
      return state == HeuristicTrapState.WIN && player == 0 ? 1D : 0D;
    }

    @Override
    public double getHeuristicValue(int player) {
      return state == HeuristicTrapState.TRAP ? 100D : 0D;
    }

    @Override
    public Set<String> getPossibleActions() {
      LinkedHashSet<String> actions = new LinkedHashSet<>();
      if (state == HeuristicTrapState.START) {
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
      if ("TRAP".equals(action)) {
        return new HeuristicTrapGame(HeuristicTrapState.TRAP);
      }
      if ("WIN".equals(action)) {
        return new HeuristicTrapGame(HeuristicTrapState.WIN);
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

  private static final class EmptyActionGame implements Game<String, String> {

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
      return new LinkedHashSet<>();
    }

    @Override
    public String getBoard() {
      return "empty";
    }

    @Override
    public Game<String, String> doAction(String action) {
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
    public Game<String, String> getGame(int player) {
      return this;
    }
  }
}
