package at.ac.tuwien.ifs.sge.game.drone;

import java.util.Objects;
import java.util.Comparator;

public final class DroneAction {

  private static final DroneAction PASS = new DroneAction(DroneActionType.PASS, null, null, null,
      null, null);
  public static final Comparator<DroneAction> STABLE_ORDER = (left, right) -> {
    int compare = Integer.compare(left.type.ordinal(), right.type.ordinal());
    if (compare != 0) {
      return compare;
    }
    compare = compareNullableInt(left.actorUnitId, right.actorUnitId);
    if (compare != 0) {
      return compare;
    }
    compare = comparePosition(left.destination, right.destination);
    if (compare != 0) {
      return compare;
    }
    compare = compareNullableInt(left.targetUnitId, right.targetUnitId);
    if (compare != 0) {
      return compare;
    }
    compare = comparePosition(left.targetStructureCell, right.targetStructureCell);
    if (compare != 0) {
      return compare;
    }
    return compareNullableEnum(left.producedUnitType, right.producedUnitType);
  };

  private final DroneActionType type;
  private final Integer actorUnitId;
  private final GridPosition destination;
  private final Integer targetUnitId;
  private final GridPosition targetStructureCell;
  private final DroneUnitType producedUnitType;

  private DroneAction(DroneActionType type, Integer actorUnitId, GridPosition destination,
      Integer targetUnitId, GridPosition targetStructureCell, DroneUnitType producedUnitType) {
    this.type = type;
    this.actorUnitId = actorUnitId;
    this.destination = destination;
    this.targetUnitId = targetUnitId;
    this.targetStructureCell = targetStructureCell;
    this.producedUnitType = producedUnitType;
  }

  public static DroneAction move(int unitId, GridPosition destination) {
    return new DroneAction(DroneActionType.MOVE, unitId, destination, null, null, null);
  }

  public static DroneAction attack(int unitId, int targetUnitId) {
    return new DroneAction(DroneActionType.ATTACK, unitId, null, targetUnitId, null, null);
  }

  public static DroneAction attackStructure(int unitId, GridPosition targetCell) {
    return new DroneAction(DroneActionType.ATTACK_STRUCTURE, unitId, null, null, targetCell, null);
  }

  public static DroneAction produce(DroneUnitType unitType, GridPosition spawnCell) {
    return new DroneAction(DroneActionType.PRODUCE, null, spawnCell, null, null, unitType);
  }

  public static DroneAction sabotageOutpost(int saboteurUnitId, GridPosition outpostCell) {
    return new DroneAction(DroneActionType.SABOTAGE_OUTPOST, saboteurUnitId, null, null, outpostCell,
        null);
  }

  public static DroneAction shield(int escortUnitId, int alliedUnitId) {
    return new DroneAction(DroneActionType.SHIELD, escortUnitId, null, alliedUnitId, null, null);
  }

  public static DroneAction fortify(int guardianUnitId) {
    return new DroneAction(DroneActionType.FORTIFY, guardianUnitId, null, null, null, null);
  }

  public static DroneAction jamArea(int jammerUnitId) {
    return new DroneAction(DroneActionType.JAM_AREA, jammerUnitId, null, null, null, null);
  }

  public static DroneAction pass() {
    return PASS;
  }

  public DroneActionType type() {
    return type;
  }

  public Integer actorUnitId() {
    return actorUnitId;
  }

  public GridPosition destination() {
    return destination;
  }

  public Integer targetUnitId() {
    return targetUnitId;
  }

  public GridPosition targetStructureCell() {
    return targetStructureCell;
  }

  public DroneUnitType producedUnitType() {
    return producedUnitType;
  }

  @Override
  public boolean equals(Object o) {
    if (this == o) {
      return true;
    }
    if (o == null || getClass() != o.getClass()) {
      return false;
    }
    DroneAction that = (DroneAction) o;
    return type == that.type && Objects.equals(actorUnitId, that.actorUnitId)
        && Objects.equals(destination, that.destination) && Objects.equals(
        targetUnitId, that.targetUnitId) && Objects.equals(targetStructureCell,
        that.targetStructureCell) && producedUnitType == that.producedUnitType;
  }

  @Override
  public int hashCode() {
    return Objects.hash(type, actorUnitId, destination, targetUnitId, targetStructureCell,
        producedUnitType);
  }

  @Override
  public String toString() {
    switch (type) {
      case MOVE:
        return "MOVE(" + actorUnitId + "->" + destination + ")";
      case ATTACK:
        return "ATTACK(" + actorUnitId + "->" + targetUnitId + ")";
      case ATTACK_STRUCTURE:
        return "ATTACK_STRUCTURE(" + actorUnitId + "->" + targetStructureCell + ")";
      case PRODUCE:
        return "PRODUCE(" + producedUnitType + "@" + destination + ")";
      case SABOTAGE_OUTPOST:
        return "SABOTAGE_OUTPOST(" + actorUnitId + "->" + targetStructureCell + ")";
      case SHIELD:
        return "SHIELD(" + actorUnitId + "->" + targetUnitId + ")";
      case FORTIFY:
        return "FORTIFY(" + actorUnitId + ")";
      case JAM_AREA:
        return "JAM_AREA(" + actorUnitId + ")";
      case PASS:
      default:
        return "PASS";
    }
  }

  private static int compareNullableInt(Integer left, Integer right) {
    if (left == null && right == null) {
      return 0;
    }
    if (left == null) {
      return -1;
    }
    if (right == null) {
      return 1;
    }
    return Integer.compare(left, right);
  }

  private static int comparePosition(GridPosition left, GridPosition right) {
    if (left == null && right == null) {
      return 0;
    }
    if (left == null) {
      return -1;
    }
    if (right == null) {
      return 1;
    }
    int compare = Integer.compare(left.x(), right.x());
    if (compare != 0) {
      return compare;
    }
    return Integer.compare(left.y(), right.y());
  }

  private static <E extends Enum<E>> int compareNullableEnum(E left, E right) {
    if (left == null && right == null) {
      return 0;
    }
    if (left == null) {
      return -1;
    }
    if (right == null) {
      return 1;
    }
    return Integer.compare(left.ordinal(), right.ordinal());
  }
}
