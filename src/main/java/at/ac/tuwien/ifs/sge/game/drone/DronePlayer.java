package at.ac.tuwien.ifs.sge.game.drone;

public enum DronePlayer {
  ATTACKER(0),
  DEFENDER(1);

  private final int playerId;

  DronePlayer(int playerId) {
    this.playerId = playerId;
  }

  public int getPlayerId() {
    return playerId;
  }

  public DronePlayer opponent() {
    return this == ATTACKER ? DEFENDER : ATTACKER;
  }

  public static DronePlayer fromPlayerId(int playerId) {
    if (playerId == ATTACKER.playerId) {
      return ATTACKER;
    }
    if (playerId == DEFENDER.playerId) {
      return DEFENDER;
    }
    throw new IllegalArgumentException("Unsupported playerId: " + playerId);
  }
}
