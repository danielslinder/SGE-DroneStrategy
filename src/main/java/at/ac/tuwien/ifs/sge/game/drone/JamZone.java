package at.ac.tuwien.ifs.sge.game.drone;

final class JamZone {
  private final GridPosition center;
  private final int radius;
  private final DronePlayer owner;
  private int turnsRemaining;

  JamZone(GridPosition center, int radius, DronePlayer owner, int turnsRemaining) {
    this.center = center;
    this.radius = radius;
    this.owner = owner;
    this.turnsRemaining = turnsRemaining;
  }

  JamZone(JamZone source) {
    this.center = source.center;
    this.radius = source.radius;
    this.owner = source.owner;
    this.turnsRemaining = source.turnsRemaining;
  }

  GridPosition center() {
    return center;
  }

  int turnsRemaining() {
    return turnsRemaining;
  }

  DronePlayer owner() {
    return owner;
  }

  boolean affects(GridPosition position) {
    return center.manhattanDistance(position) <= radius;
  }

  void tickTurn() {
    turnsRemaining--;
  }

  boolean active() {
    return turnsRemaining > 0;
  }
}
