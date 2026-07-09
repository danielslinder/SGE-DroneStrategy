package at.ac.tuwien.ifs.sge.game.drone;

import at.ac.tuwien.ifs.sge.game.Game;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

public final class DroneActionPrioritizer {

  private DroneActionPrioritizer() {
  }

  public static <A> List<A> orderedActions(Game<A, ?> game, int perspectivePlayerId) {
    if (!(game instanceof DroneTactics)) {
      return new ArrayList<>(game.getPossibleActions());
    }

    DroneTactics tactics = (DroneTactics) game;
    DroneBoard board = tactics.getBoard();
    DronePlayer actor = DronePlayer.fromPlayerId(game.getCurrentPlayer());
    List<ActionScore<A>> scoredActions = new ArrayList<>();
    int order = 0;

    for (A action : game.getPossibleActions()) {
      if (!(action instanceof DroneAction)) {
        return new ArrayList<>(game.getPossibleActions());
      }
      DroneAction droneAction = (DroneAction) action;
      Game<A, ?> child = game.doAction(action);
      double score = tacticalScore(board, droneAction, actor);
      score += terminalScore(child, actor);
      score += normalized(child.getHeuristicValue(actor.getPlayerId())) * 10_000D;
      score += normalized(child.getHeuristicValue(perspectivePlayerId)) * 10D;
      scoredActions.add(new ActionScore<>(action, score, order));
      order++;
    }

    scoredActions.sort(Comparator
        .comparingDouble((ActionScore<A> action) -> action.score()).reversed()
        .thenComparingInt(ActionScore::order));

    List<A> result = new ArrayList<>();
    for (ActionScore<A> scoredAction : scoredActions) {
      result.add(scoredAction.action());
    }
    return result;
  }

  static double tacticalScore(DroneBoard board, DroneAction action, DronePlayer actor) {
    switch (action.type()) {
      case ATTACK_STRUCTURE:
        return attackStructureScore(board, action, actor);
      case MOVE:
        return moveScore(board, action, actor);
      case ATTACK:
        return attackScore(board, action, actor);
      case SABOTAGE_OUTPOST:
        return sabotageScore(board, action);
      case PRODUCE:
        return produceScore(action, actor);
      case SHIELD:
        return shieldScore(board, action, actor);
      case FORTIFY:
        return fortifyScore(board, action, actor);
      case JAM_AREA:
        return jamScore(board, action, actor);
      case PASS:
      default:
        return -5_000D;
    }
  }

  private static double attackStructureScore(DroneBoard board, DroneAction action,
      DronePlayer actor) {
    DroneUnit attacker = board.unitForScoring(action.actorUnitId());
    if (attacker == null || action.targetStructureCell() == null) {
      return 0D;
    }

    GridPosition target = action.targetStructureCell();
    int damage = board.configuration().unitStructureDamage(attacker.unitType());
    int hp = board.structureHpForScoring(target);
    boolean targetsEnemyBase = target.equals(board.basePosition(actor.opponent()));
    OutpostState outpost = board.outpostForScoring(target);

    if (targetsEnemyBase) {
      if (damage >= hp) {
        return 900_000D;
      }
      return 8_000D + (damage * 1_500D) + ((board.baseMaxHp(actor.opponent()) - hp) * 600D);
    }
    if (outpost != null && outpost.isAlive()) {
      double score = damage >= hp ? 6_500D : 3_500D;
      if (outpost.isActive()) {
        score += 1_000D;
      }
      return score + (damage * 500D);
    }
    return 1_000D;
  }

  private static double moveScore(DroneBoard board, DroneAction action, DronePlayer actor) {
    DroneUnit unit = board.unitForScoring(action.actorUnitId());
    if (unit == null || action.destination() == null) {
      return 0D;
    }

    GridPosition enemyBase = board.basePosition(actor.opponent());
    int oldBaseDistance = unit.position().manhattanDistance(enemyBase);
    int newBaseDistance = action.destination().manhattanDistance(enemyBase);
    double score = (oldBaseDistance - newBaseDistance) * 700D;
    if (newBaseDistance == 1) {
      score += 6_000D;
    } else if (newBaseDistance <= 2) {
      score += 2_500D;
    }

    if (actor == DronePlayer.ATTACKER) {
      int oldOutpostDistance = nearestAliveOutpostDistance(board, unit.position());
      int newOutpostDistance = nearestAliveOutpostDistance(board, action.destination());
      score += (oldOutpostDistance - newOutpostDistance) * outpostMoveWeight(unit.unitType());
    }

    if (isSpawnZone(board, actor, unit.position()) && !isSpawnZone(board, actor, action.destination())) {
      score += 1_200D;
    }
    if (isSpawnZone(board, actor, action.destination())) {
      score -= 1_000D;
    }
    return score;
  }

  private static double attackScore(DroneBoard board, DroneAction action, DronePlayer actor) {
    DroneUnit attacker = board.unitForScoring(action.actorUnitId());
    DroneUnit target = board.unitForScoring(action.targetUnitId());
    if (attacker == null || target == null) {
      return 0D;
    }
    int damage = board.configuration().unitAttackDamage(attacker.unitType());
    double score = damage >= target.hp() ? 4_000D : 1_800D;
    if (target.position().manhattanDistance(board.basePosition(actor)) <= 2) {
      score += 1_500D;
    }
    if (target.position().manhattanDistance(board.basePosition(actor.opponent())) <= 2) {
      score += 800D;
    }
    return score;
  }

  private static double sabotageScore(DroneBoard board, DroneAction action) {
    OutpostState outpost = board.outpostForScoring(action.targetStructureCell());
    if (outpost == null || !outpost.isActive()) {
      return 0D;
    }
    return 4_500D + (outpost.hp() * 250D);
  }

  private static double produceScore(DroneAction action, DronePlayer actor) {
    if (action.producedUnitType() == null) {
      return 0D;
    }
    switch (action.producedUnitType()) {
      case STRIKER:
        return actor == DronePlayer.ATTACKER ? 1_200D : 0D;
      case SABOTEUR:
        return actor == DronePlayer.ATTACKER ? 700D : 0D;
      case ESCORT:
        return actor == DronePlayer.ATTACKER ? 350D : 0D;
      case INTERCEPTOR:
        return actor == DronePlayer.DEFENDER ? 950D : 0D;
      case GUARDIAN:
        return actor == DronePlayer.DEFENDER ? 650D : 0D;
      case JAMMER:
        return actor == DronePlayer.DEFENDER ? 450D : 0D;
      default:
        return 0D;
    }
  }

  private static double shieldScore(DroneBoard board, DroneAction action, DronePlayer actor) {
    DroneUnit target = board.unitForScoring(action.targetUnitId());
    if (target == null) {
      return 0D;
    }
    int nearestEnemy = board.nearestUnitDistance(actor.opponent(), target.position());
    return nearestEnemy <= 2 ? 1_000D : 150D;
  }

  private static double fortifyScore(DroneBoard board, DroneAction action, DronePlayer actor) {
    DroneUnit unit = board.unitForScoring(action.actorUnitId());
    if (unit == null) {
      return 0D;
    }
    int nearestEnemy = board.nearestUnitDistance(actor.opponent(), unit.position());
    return nearestEnemy <= 2 ? 900D : 120D;
  }

  private static double jamScore(DroneBoard board, DroneAction action, DronePlayer actor) {
    DroneUnit unit = board.unitForScoring(action.actorUnitId());
    if (unit == null) {
      return 0D;
    }
    int enemies = board.unitsWithinDistance(actor.opponent(), unit.position(), board.configuration().jamRadius());
    return enemies > 0 ? 800D + (enemies * 300D) : 100D;
  }

  private static double terminalScore(Game<?, ?> child, DronePlayer actor) {
    if (!child.isGameOver()) {
      return 0D;
    }
    double actorUtility = child.getUtilityValue(actor.getPlayerId());
    return actorUtility >= 1D ? 1_000_000D : actorUtility * 80_000D;
  }

  private static int nearestAliveOutpostDistance(DroneBoard board, GridPosition position) {
    int nearest = board.width() + board.height();
    for (GridPosition outpostPosition : board.configuration().outpostPositions()) {
      OutpostState outpost = board.outpostForScoring(outpostPosition);
      if (outpost != null && outpost.isAlive()) {
        nearest = Math.min(nearest, position.manhattanDistance(outpost.position()));
      }
    }
    return nearest;
  }

  private static double outpostMoveWeight(DroneUnitType unitType) {
    return unitType == DroneUnitType.SABOTEUR ? 500D : 150D;
  }

  private static boolean isSpawnZone(DroneBoard board, DronePlayer player, GridPosition position) {
    return player == DronePlayer.ATTACKER
        ? position.x() <= 1
        : position.x() >= board.width() - 2;
  }

  private static double normalized(double value) {
    if (Double.isNaN(value)) {
      return 0D;
    }
    if (Double.isInfinite(value)) {
      return value > 0D ? 1D : -1D;
    }
    return value / (Math.abs(value) + 1D);
  }

  private static final class ActionScore<A> {
    private final A action;
    private final double score;
    private final int order;

    private ActionScore(A action, double score, int order) {
      this.action = action;
      this.score = score;
      this.order = order;
    }

    private A action() {
      return action;
    }

    private double score() {
      return score;
    }

    private int order() {
      return order;
    }
  }
}
