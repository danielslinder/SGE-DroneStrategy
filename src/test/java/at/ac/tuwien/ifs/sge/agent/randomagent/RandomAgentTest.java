package at.ac.tuwien.ifs.sge.agent.randomagent;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import at.ac.tuwien.ifs.sge.game.ActionRecord;
import at.ac.tuwien.ifs.sge.game.Game;
import at.ac.tuwien.ifs.sge.game.drone.DroneAction;
import at.ac.tuwien.ifs.sge.game.drone.DroneTactics;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Set;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

class RandomAgentTest {

  @AfterEach
  void clearSeedProperty() {
    System.clearProperty(RandomAgent.SEED_PROPERTY);
  }

  @Test
  void selectedActionIsLegalForDroneTactics() {
    DroneTactics game = new DroneTactics();
    RandomAgent<DroneTactics, DroneAction> agent = new RandomAgent<>(7L);
    agent.setUp(game.getNumberOfPlayers(), game.getCurrentPlayer());

    DroneAction action = agent.computeNextAction(game, 1, TimeUnit.SECONDS);

    assertTrue(game.isValidAction(action));
  }

  @Test
  void sameSeedAndSameStateChooseSameAction() {
    DroneTactics game = new DroneTactics();
    RandomAgent<DroneTactics, DroneAction> first = new RandomAgent<>(11L);
    RandomAgent<DroneTactics, DroneAction> second = new RandomAgent<>(11L);
    first.setUp(game.getNumberOfPlayers(), game.getCurrentPlayer());
    second.setUp(game.getNumberOfPlayers(), game.getCurrentPlayer());

    assertEquals(
        first.computeNextAction(game, 1, TimeUnit.SECONDS),
        second.computeNextAction(game, 1, TimeUnit.SECONDS)
    );
  }

  @Test
  void setupResetsDeterministicSequenceForNewMatch() {
    DroneTactics game = new DroneTactics();
    RandomAgent<DroneTactics, DroneAction> agent = new RandomAgent<>(13L);
    agent.setUp(game.getNumberOfPlayers(), game.getCurrentPlayer());
    DroneAction firstMatchAction = agent.computeNextAction(game, 1, TimeUnit.SECONDS);
    agent.computeNextAction(game, 1, TimeUnit.SECONDS);

    agent.setUp(game.getNumberOfPlayers(), game.getCurrentPlayer());

    assertEquals(firstMatchAction, agent.computeNextAction(game, 1, TimeUnit.SECONDS));
  }

  @Test
  void systemPropertySeedOverrideIsHonored() {
    System.setProperty(RandomAgent.SEED_PROPERTY, "17");
    DroneTactics game = new DroneTactics();
    RandomAgent<DroneTactics, DroneAction> propertySeeded = new RandomAgent<>();
    RandomAgent<DroneTactics, DroneAction> explicitlySeeded = new RandomAgent<>(17L);
    propertySeeded.setUp(game.getNumberOfPlayers(), game.getCurrentPlayer());
    explicitlySeeded.setUp(game.getNumberOfPlayers(), game.getCurrentPlayer());

    assertEquals(
        explicitlySeeded.computeNextAction(game, 1, TimeUnit.SECONDS),
        propertySeeded.computeNextAction(game, 1, TimeUnit.SECONDS)
    );
  }

  @Test
  void invalidSystemPropertySeedIsRejected() {
    System.setProperty(RandomAgent.SEED_PROPERTY, "not-a-number");

    assertThrows(NumberFormatException.class, RandomAgent::new);
  }

  @Test
  void terminalEmptyActionGamesReturnNull() {
    RandomAgent<EmptyActionGame, String> agent = new RandomAgent<>(19L);
    EmptyActionGame game = new EmptyActionGame();
    agent.setUp(game.getNumberOfPlayers(), game.getCurrentPlayer());

    assertNull(agent.computeNextAction(game, 1, TimeUnit.SECONDS));
  }

  @Test
  void sgeConstructorAcceptsDefaultBoardForTwoPlayers() {
    DroneTactics game = new DroneTactics(null, 2);

    assertTrue(game.getPossibleActions().size() > 0);
  }

  @Test
  void sgeConstructorRejectsUnsupportedInputs() {
    assertThrows(IllegalArgumentException.class, () -> new DroneTactics(null, 3));
    assertThrows(IllegalArgumentException.class, () -> new DroneTactics("custom board", 2));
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
