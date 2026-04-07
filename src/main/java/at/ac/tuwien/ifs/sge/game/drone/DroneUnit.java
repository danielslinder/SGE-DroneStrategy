package at.ac.tuwien.ifs.sge.game.drone;

final class DroneUnit {
  private final int id;
  private final DronePlayer owner;
  private final DroneUnitType unitType;
  private GridPosition position;
  private int hp;

  DroneUnit(int id, DroneUnitType unitType, GridPosition position, int hp) {
    this.id = id;
    this.unitType = unitType;
    this.owner = unitType.owner();
    this.position = position;
    this.hp = hp;
  }

  DroneUnit(DroneUnit source) {
    this.id = source.id;
    this.owner = source.owner;
    this.unitType = source.unitType;
    this.position = source.position;
    this.hp = source.hp;
  }

  int id() {
    return id;
  }

  DronePlayer owner() {
    return owner;
  }

  DroneUnitType unitType() {
    return unitType;
  }

  GridPosition position() {
    return position;
  }

  void setPosition(GridPosition position) {
    this.position = position;
  }

  int hp() {
    return hp;
  }

  void damage(int amount) {
    hp = Math.max(0, hp - amount);
  }
}
