package at.ac.tuwien.ifs.sge.game.drone;

import at.ac.tuwien.ifs.sge.game.ActionRecord;
import at.ac.tuwien.ifs.sge.game.Game;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Optional;
import java.util.Set;

public class DroneTactics implements Game<DroneAction, DroneBoard> {

  private final boolean canonical;
  private final List<ActionRecord<DroneAction>> actionRecords;
  private final DroneBoard board;

  public DroneTactics() {
    this(DroneConfiguration.defaultConfiguration());
  }

  public DroneTactics(String board, int numberOfPlayers) {
    this(configurationFromSgeInput(board, numberOfPlayers));
  }

  public DroneTactics(DroneConfiguration configuration) {
    this(true, Collections.emptyList(), new DroneBoard(configuration));
  }

  public DroneTactics(DroneTactics source) {
    this(source.canonical, source.actionRecords, source.board);
  }

  private DroneTactics(boolean canonical, List<ActionRecord<DroneAction>> actionRecords,
      DroneBoard board) {
    this.canonical = canonical;
    this.actionRecords = new ArrayList<>(actionRecords);
    this.board = new DroneBoard(board);
  }

  private static DroneConfiguration configurationFromSgeInput(String board, int numberOfPlayers) {
    if (numberOfPlayers != 2) {
      throw new IllegalArgumentException("Drone Tactics requires exactly 2 players.");
    }
    if (board != null && !board.isBlank()) {
      String trimmed = board.trim();
      if (trimmed.startsWith("random:")) {
        String seedValue = trimmed.substring("random:".length()).trim();
        try {
          return DroneConfiguration.randomizedConfiguration(Long.parseLong(seedValue));
        } catch (NumberFormatException e) {
          throw new IllegalArgumentException("Invalid random board seed: " + seedValue, e);
        }
      }
      throw new IllegalArgumentException("Unsupported board string: " + board);
    }
    return DroneConfiguration.defaultConfiguration();
  }

  @Override
  public boolean isGameOver() {
    return board.winnerPlayerId().isPresent();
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
    return board.currentPlayer().getPlayerId();
  }

  @Override
  public double getUtilityValue(int playerId) {
    Optional<Integer> winner = board.winnerPlayerId();
    return winner.isPresent() && winner.get() == playerId ? 1D : 0D;
  }

  @Override
  public double getHeuristicValue(int playerId) {
    return board.heuristicValue(DronePlayer.fromPlayerId(playerId));
  }

  @Override
  public Set<DroneAction> getPossibleActions() {
    return board.getPossibleActions();
  }

  @Override
  public DroneBoard getBoard() {
    return new DroneBoard(board);
  }

  @Override
  public boolean isValidAction(DroneAction action) {
    return board.isValidAction(action);
  }

  @Override
  public Game<DroneAction, DroneBoard> doAction(DroneAction action) {
    if (!board.isValidAction(action)) {
      throw new IllegalArgumentException("Invalid action: " + action);
    }
    DroneTactics next = new DroneTactics(this);
    int actor = next.getCurrentPlayer();
    next.board.applyAction(action);
    next.actionRecords.add(new ActionRecord<>(actor, action));
    return next;
  }

  @Override
  public DroneAction determineNextAction() {
    return null;
  }

  @Override
  public List<ActionRecord<DroneAction>> getActionRecords() {
    return Collections.unmodifiableList(actionRecords);
  }

  @Override
  public boolean isCanonical() {
    return canonical;
  }

  @Override
  public Game<DroneAction, DroneBoard> getGame(int player) {
    return new DroneTactics(this);
  }

  @Override
  public String toTextRepresentation() {
    return board.toTextRepresentation();
  }

  public long stateHash() {
    return board.stateHash();
  }

  @Override
  public String toString() {
    return "DroneTactics: player=" + getCurrentPlayer() + ", utility=" + getUtilityValue(
        getCurrentPlayer());
  }
}
