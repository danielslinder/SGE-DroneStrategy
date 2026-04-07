package at.ac.tuwien.ifs.sge.game.drone;

public enum DroneStructureType {
  ATTACKER_BASE('B'),
  DEFENDER_BASE('b'),
  OUTPOST('O');

  private final char symbol;

  DroneStructureType(char symbol) {
    this.symbol = symbol;
  }

  public char symbol() {
    return symbol;
  }
}
