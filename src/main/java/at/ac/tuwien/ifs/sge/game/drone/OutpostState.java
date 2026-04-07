package at.ac.tuwien.ifs.sge.game.drone;

final class OutpostState {
  private final int id;
  private final GridPosition position;
  private int hp;
  private int disabledTurnsRemaining;

  OutpostState(int id, GridPosition position, int hp) {
    this.id = id;
    this.position = position;
    this.hp = hp;
    this.disabledTurnsRemaining = 0;
  }

  OutpostState(OutpostState source) {
    this.id = source.id;
    this.position = source.position;
    this.hp = source.hp;
    this.disabledTurnsRemaining = source.disabledTurnsRemaining;
  }

  int id() {
    return id;
  }

  GridPosition position() {
    return position;
  }

  int hp() {
    return hp;
  }

  void damage(int amount) {
    hp = Math.max(0, hp - amount);
    if (!isAlive()) {
      disabledTurnsRemaining = 0;
    }
  }

  boolean isAlive() {
    return hp > 0;
  }

  boolean isActive() {
    return isAlive() && disabledTurnsRemaining <= 0;
  }

  boolean isDisabled() {
    return isAlive() && disabledTurnsRemaining > 0;
  }

  int disabledTurnsRemaining() {
    return disabledTurnsRemaining;
  }

  void disableForDefenderTurns(int turns) {
    if (!isAlive()) {
      return;
    }
    disabledTurnsRemaining = Math.max(disabledTurnsRemaining, turns);
  }

  void tickDefenderTurn() {
    if (disabledTurnsRemaining > 0) {
      disabledTurnsRemaining--;
    }
  }
}
