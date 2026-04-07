package at.ac.tuwien.ifs.sge.game.drone;

public enum DroneUnitType {
  STRIKER(DronePlayer.ATTACKER, 'S'),
  SABOTEUR(DronePlayer.ATTACKER, 'Q'),
  ESCORT(DronePlayer.ATTACKER, 'E'),
  INTERCEPTOR(DronePlayer.DEFENDER, 'I'),
  GUARDIAN(DronePlayer.DEFENDER, 'G'),
  JAMMER(DronePlayer.DEFENDER, 'J');

  private final DronePlayer owner;
  private final char symbol;

  DroneUnitType(DronePlayer owner, char symbol) {
    this.owner = owner;
    this.symbol = symbol;
  }

  public DronePlayer owner() {
    return owner;
  }

  public char symbol() {
    return symbol;
  }
}
