package at.ac.tuwien.ifs.sge.game.drone;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.TreeSet;

public final class DroneBoard {

  private final DroneConfiguration configuration;
  private final Set<GridPosition> obstacleCells;
  private final Map<Integer, OutpostState> outposts;
  private final Map<Integer, DroneUnit> units;
  private final Map<Integer, Integer> shieldedUnits;
  private final Map<Integer, Integer> fortifiedUnits;
  private final List<JamZone> jamZones;
  private int nextUnitId;
  private int attackerBaseHp;
  private int defenderBaseHp;
  private int round;
  private DronePlayer currentPlayer;
  private int turnEnergy;
  private String lastAction;

  public DroneBoard(DroneConfiguration configuration) {
    this.configuration = Objects.requireNonNull(configuration);
    this.obstacleCells = Set.copyOf(configuration.obstacleCells());
    this.outposts = new LinkedHashMap<>();
    this.units = new LinkedHashMap<>();
    this.shieldedUnits = new LinkedHashMap<>();
    this.fortifiedUnits = new LinkedHashMap<>();
    this.jamZones = new ArrayList<>();
    this.nextUnitId = 1;
    this.attackerBaseHp = configuration.attackerBaseHp();
    this.defenderBaseHp = configuration.defenderBaseHp();
    this.round = 1;
    this.currentPlayer = DronePlayer.ATTACKER;
    this.turnEnergy = configuration.attackerTurnEnergy();
    this.lastAction = "N/A";

    int outpostId = 1;
    for (GridPosition position : configuration.outpostPositions()) {
      validateInside(position);
      outposts.put(outpostId, new OutpostState(outpostId, position, configuration.outpostHp()));
      outpostId++;
    }

    for (DroneConfiguration.InitialUnitPlacement placement : configuration.initialUnits()) {
      spawnInitialUnit(placement.unitType(), placement.position());
    }
  }

  public DroneBoard(DroneBoard source) {
    this.configuration = source.configuration;
    this.obstacleCells = source.obstacleCells;
    this.outposts = new LinkedHashMap<>();
    for (Map.Entry<Integer, OutpostState> entry : source.outposts.entrySet()) {
      this.outposts.put(entry.getKey(), new OutpostState(entry.getValue()));
    }
    this.units = new LinkedHashMap<>();
    for (Map.Entry<Integer, DroneUnit> entry : source.units.entrySet()) {
      this.units.put(entry.getKey(), new DroneUnit(entry.getValue()));
    }
    this.shieldedUnits = new LinkedHashMap<>(source.shieldedUnits);
    this.fortifiedUnits = new LinkedHashMap<>(source.fortifiedUnits);
    this.jamZones = new ArrayList<>();
    for (JamZone zone : source.jamZones) {
      this.jamZones.add(new JamZone(zone));
    }
    this.nextUnitId = source.nextUnitId;
    this.attackerBaseHp = source.attackerBaseHp;
    this.defenderBaseHp = source.defenderBaseHp;
    this.round = source.round;
    this.currentPlayer = source.currentPlayer;
    this.turnEnergy = source.turnEnergy;
    this.lastAction = source.lastAction;
  }

  private void spawnInitialUnit(DroneUnitType unitType, GridPosition position) {
    validateInside(position);
    if (isBlockedCell(position)) {
      throw new IllegalArgumentException("Invalid initial unit position: " + position);
    }
    units.put(nextUnitId, new DroneUnit(nextUnitId, unitType, position, configuration.unitMaxHp(unitType)));
    nextUnitId++;
  }

  private void validateInside(GridPosition position) {
    if (!isInside(position)) {
      throw new IllegalArgumentException("Out-of-bounds position: " + position);
    }
  }

  public int width() {
    return configuration.width();
  }

  public int height() {
    return configuration.height();
  }

  public int maxRounds() {
    return configuration.maxRounds();
  }

  public int round() {
    return round;
  }

  public DronePlayer currentPlayer() {
    return currentPlayer;
  }

  public int turnEnergy() {
    return turnEnergy;
  }

  public int attackerBaseHp() {
    return attackerBaseHp;
  }

  public int defenderBaseHp() {
    return defenderBaseHp;
  }

  public String lastAction() {
    return lastAction;
  }

  public int activeOutposts() {
    return (int) outposts.values().stream().filter(OutpostState::isActive).count();
  }

  public Collection<DroneUnitType> unitsFor(DronePlayer player) {
    List<DroneUnitType> result = new ArrayList<>();
    for (DroneUnit unit : units.values()) {
      if (unit.owner() == player) {
        result.add(unit.unitType());
      }
    }
    return Collections.unmodifiableList(result);
  }

  public double heuristicValue(DronePlayer player) {
    Optional<Integer> winner = winnerPlayerId();
    if (winner.isPresent()) {
      return winner.get() == player.getPlayerId() ? 100_000D : -100_000D;
    }
    return sideScore(player) - sideScore(player.opponent());
  }

  private double sideScore(DronePlayer player) {
    double score = 0D;
    score += ownBaseHp(player) * baseWeight(player);
    score += cappedUnitHpScore(player);
    score -= spawnCrowdingPenalty(player);
    score -= baseThreatPenalty(player);
    score += progressScore(player);
    if (player == DronePlayer.DEFENDER) {
      score += defenderOutpostScore();
    }
    return score;
  }

  private int ownBaseHp(DronePlayer player) {
    return player == DronePlayer.ATTACKER ? attackerBaseHp : defenderBaseHp;
  }

  private int baseWeight(DronePlayer player) {
    return player == DronePlayer.ATTACKER ? 35 : 60;
  }

  private double cappedUnitHpScore(DronePlayer player) {
    int hp = 0;
    for (DroneUnit unit : units.values()) {
      if (unit.owner() == player) {
        hp += unit.hp();
      }
    }
    int efficientHp = Math.min(hp, 18);
    int extraHp = Math.max(0, hp - efficientHp);
    return (efficientHp * 8D) + (extraHp * 2D);
  }

  private double spawnCrowdingPenalty(DronePlayer player) {
    double penalty = 0D;
    for (DroneUnit unit : units.values()) {
      if (unit.owner() == player && isSpawnZone(player, unit.position())) {
        penalty += unit.hp() * 10D;
      }
    }
    return penalty;
  }

  private double baseThreatPenalty(DronePlayer player) {
    GridPosition base = player == DronePlayer.ATTACKER
        ? configuration.attackerBasePosition()
        : configuration.defenderBasePosition();
    double threatWeight = player == DronePlayer.DEFENDER ? 180D : 120D;
    double penalty = 0D;
    for (DroneUnit unit : units.values()) {
      if (unit.owner() != player) {
        int distance = unit.position().manhattanDistance(base);
        if (distance <= 2) {
          penalty += (3 - distance) * threatWeight;
        }
      }
    }
    return penalty;
  }

  private double progressScore(DronePlayer player) {
    double score = 0D;
    for (DroneUnit unit : units.values()) {
      if (unit.owner() != player || isSpawnZone(player, unit.position())) {
        continue;
      }
      if (player == DronePlayer.ATTACKER) {
        score += attackerProgress(unit);
      } else {
        score += defenderProgress(unit);
      }
    }
    return score;
  }

  private double attackerProgress(DroneUnit unit) {
    int maxDistance = width() + height();
    int baseDistance = defenderBaseHp > 0
        ? unit.position().manhattanDistance(configuration.defenderBasePosition())
        : maxDistance;
    int baseProgress = Math.max(0, maxDistance - baseDistance);
    int outpostProgress = Math.max(0, maxDistance - nearestAliveOutpostDistance(unit.position()));
    return (baseProgress * attackerRoleWeight(unit.unitType()) * 4D)
        + (outpostProgress * attackerOutpostWeight(unit.unitType()));
  }

  private int nearestAliveOutpostDistance(GridPosition position) {
    int nearest = width() + height();
    for (OutpostState outpost : outposts.values()) {
      if (outpost.isAlive()) {
        nearest = Math.min(nearest, position.manhattanDistance(outpost.position()));
      }
    }
    return nearest;
  }

  private double attackerRoleWeight(DroneUnitType unitType) {
    switch (unitType) {
      case STRIKER:
        return 5D;
      case SABOTEUR:
        return 2D;
      case ESCORT:
        return 1D;
      default:
        return 1D;
    }
  }

  private double attackerOutpostWeight(DroneUnitType unitType) {
    return unitType == DroneUnitType.SABOTEUR ? 3D : 1D;
  }

  private double defenderProgress(DroneUnit unit) {
    int defenseDistance = nearestEnemyDistance(unit.position(), DronePlayer.ATTACKER);
    int defensePressure = defenseDistance == Integer.MAX_VALUE ? 0 : Math.max(0, width() + height() - defenseDistance);
    int baseDefense = Math.max(0,
        width() + height() - unit.position().manhattanDistance(configuration.defenderBasePosition()));
    double unitWeight = unit.unitType() == DroneUnitType.GUARDIAN ? 2D : 3D;
    return (defensePressure * unitWeight) + (baseDefense * 2D);
  }

  private int nearestEnemyDistance(GridPosition position, DronePlayer enemy) {
    int nearest = Integer.MAX_VALUE;
    for (DroneUnit unit : units.values()) {
      if (unit.owner() == enemy) {
        nearest = Math.min(nearest, position.manhattanDistance(unit.position()));
      }
    }
    return nearest;
  }

  private double defenderOutpostScore() {
    double score = 0D;
    for (OutpostState outpost : outposts.values()) {
      if (!outpost.isAlive()) {
        continue;
      }
      score += outpost.hp() * 8D;
      if (outpost.isActive()) {
        score += 10D;
      }
    }
    return score;
  }

  public Optional<Integer> winnerPlayerId() {
    if (defenderBaseHp <= 0) {
      return Optional.of(DronePlayer.ATTACKER.getPlayerId());
    }
    if (attackerBaseHp <= 0) {
      return Optional.of(DronePlayer.DEFENDER.getPlayerId());
    }
    if (round > configuration.maxRounds()) {
      return Optional.of(DronePlayer.DEFENDER.getPlayerId());
    }
    return Optional.empty();
  }

  public Set<DroneAction> getPossibleActions() {
    if (winnerPlayerId().isPresent()) {
      return Collections.emptySet();
    }

    Set<DroneAction> actions = buildNonPassActions();
    if (actions.isEmpty()) {
      actions.add(DroneAction.pass());
    }
    return Collections.unmodifiableSet(actions);
  }

  private Set<DroneAction> buildNonPassActions() {
    Set<DroneAction> actions = new TreeSet<>(DroneAction.STABLE_ORDER);
    for (DroneUnit unit : units.values()) {
      if (unit.owner() != currentPlayer) {
        continue;
      }
      GridPosition position = unit.position();

      if (configuration.basicActionCost() <= turnEnergy) {
        addMoveActions(unit, actions);
        addAttackActions(unit, actions);
        addAttackStructureActions(unit, actions);
      }
      addSpecialAbilityActions(unit, actions);
    }

    for (DroneUnitType unitType : DroneUnitType.values()) {
      if (unitType.owner() != currentPlayer || configuration.unitProductionCost(unitType) > turnEnergy) {
        continue;
      }
      for (GridPosition spawnCell : spawnCells(currentPlayer)) {
        if (!isBlockedCell(spawnCell)) {
          actions.add(DroneAction.produce(unitType, spawnCell));
        }
      }
    }
    return actions;
  }

  private void addMoveActions(DroneUnit unit, Set<DroneAction> actions) {
    GridPosition position = unit.position();
    for (int x = 0; x < width(); x++) {
      for (int y = 0; y < height(); y++) {
        GridPosition destination = new GridPosition(x, y);
        if (position.manhattanDistance(destination) <= configuration.unitMovementRange(unit.unitType())
            && !destination.equals(position)
            && !isBlockedCell(destination)) {
          actions.add(DroneAction.move(unit.id(), destination));
        }
      }
    }
  }

  private void addAttackActions(DroneUnit attacker, Set<DroneAction> actions) {
    for (DroneUnit candidate : units.values()) {
      if (candidate.owner() == currentPlayer) {
        continue;
      }
      if (attacker.position().manhattanDistance(candidate.position()) == 1) {
        actions.add(DroneAction.attack(attacker.id(), candidate.id()));
      }
    }
  }

  private void addAttackStructureActions(DroneUnit attacker, Set<DroneAction> actions) {
    for (GridPosition structure : enemyStructureCells(currentPlayer)) {
      if (attacker.position().manhattanDistance(structure) == 1) {
        actions.add(DroneAction.attackStructure(attacker.id(), structure));
      }
    }
  }

  private void addSpecialAbilityActions(DroneUnit unit, Set<DroneAction> actions) {
    GridPosition position = unit.position();
    if (isJammed(position)) {
      return;
    }
    switch (unit.unitType()) {
      case SABOTEUR:
        if (turnEnergy < configuration.sabotageCost()) {
          return;
        }
        for (OutpostState outpost : outposts.values()) {
          if (outpost.isActive()
              && position.manhattanDistance(outpost.position()) == 1
              && !isJammed(outpost.position())) {
            actions.add(DroneAction.sabotageOutpost(unit.id(), outpost.position()));
          }
        }
        return;
      case ESCORT:
        if (turnEnergy < configuration.shieldCost()) {
          return;
        }
        for (DroneUnit ally : units.values()) {
          if (ally.owner() == currentPlayer
              && ally.id() != unit.id()
              && position.manhattanDistance(ally.position()) == 1
              && !isJammed(ally.position())) {
            actions.add(DroneAction.shield(unit.id(), ally.id()));
          }
        }
        return;
      case GUARDIAN:
        if (turnEnergy >= configuration.fortifyCost()) {
          actions.add(DroneAction.fortify(unit.id()));
        }
        return;
      case JAMMER:
        if (turnEnergy >= configuration.jamAreaCost()) {
          actions.add(DroneAction.jamArea(unit.id()));
        }
        return;
      default:
    }
  }

  public boolean isValidAction(DroneAction action) {
    if (action == null || winnerPlayerId().isPresent()) {
      return false;
    }
    switch (action.type()) {
      case PASS:
        return buildNonPassActions().isEmpty();
      case MOVE:
        return isValidMove(action);
      case ATTACK:
        return isValidAttack(action);
      case ATTACK_STRUCTURE:
        return isValidAttackStructure(action);
      case PRODUCE:
        return isValidProduce(action);
      case SABOTAGE_OUTPOST:
        return isValidSabotage(action);
      case SHIELD:
        return isValidShield(action);
      case FORTIFY:
        return isValidFortify(action);
      case JAM_AREA:
        return isValidJamArea(action);
      default:
        return false;
    }
  }

  private boolean isValidMove(DroneAction action) {
    if (action.actorUnitId() == null || action.destination() == null || turnEnergy < configuration.basicActionCost()) {
      return false;
    }
    DroneUnit unit = units.get(action.actorUnitId());
    if (unit == null || unit.owner() != currentPlayer || !isInside(action.destination())) {
      return false;
    }
    return !action.destination().equals(unit.position())
        && unit.position().manhattanDistance(action.destination()) <= configuration.unitMovementRange(unit.unitType())
        && !isBlockedCell(action.destination());
  }

  private boolean isValidAttack(DroneAction action) {
    if (action.actorUnitId() == null || action.targetUnitId() == null || turnEnergy < configuration.basicActionCost()) {
      return false;
    }
    DroneUnit attacker = units.get(action.actorUnitId());
    DroneUnit defender = units.get(action.targetUnitId());
    return attacker != null && defender != null && attacker.owner() == currentPlayer
        && defender.owner() != currentPlayer
        && attacker.position().manhattanDistance(defender.position()) == 1;
  }

  private boolean isValidAttackStructure(DroneAction action) {
    if (action.actorUnitId() == null || action.targetStructureCell() == null || turnEnergy < configuration.basicActionCost()) {
      return false;
    }
    DroneUnit attacker = units.get(action.actorUnitId());
    if (attacker == null || attacker.owner() != currentPlayer || !isInside(action.targetStructureCell())) {
      return false;
    }
    return attacker.position().manhattanDistance(action.targetStructureCell()) == 1
        && enemyStructureCells(currentPlayer).contains(action.targetStructureCell());
  }

  private boolean isValidProduce(DroneAction action) {
    if (action.producedUnitType() == null || action.destination() == null) {
      return false;
    }
    if (action.producedUnitType().owner() != currentPlayer
        || configuration.unitProductionCost(action.producedUnitType()) > turnEnergy) {
      return false;
    }
    if (!isInside(action.destination()) || !spawnCells(currentPlayer).contains(action.destination())) {
      return false;
    }
    return !isBlockedCell(action.destination());
  }

  private boolean isValidSabotage(DroneAction action) {
    if (action.actorUnitId() == null || action.targetStructureCell() == null
        || turnEnergy < configuration.sabotageCost()) {
      return false;
    }
    DroneUnit saboteur = units.get(action.actorUnitId());
    if (saboteur == null || saboteur.owner() != currentPlayer || saboteur.unitType() != DroneUnitType.SABOTEUR) {
      return false;
    }
    OutpostState outpost = outpostAt(action.targetStructureCell()).orElse(null);
    if (outpost == null || !outpost.isActive()) {
      return false;
    }
    return saboteur.position().manhattanDistance(outpost.position()) == 1
        && !isJammed(saboteur.position())
        && !isJammed(outpost.position());
  }

  private boolean isValidShield(DroneAction action) {
    if (action.actorUnitId() == null || action.targetUnitId() == null || turnEnergy < configuration.shieldCost()) {
      return false;
    }
    DroneUnit escort = units.get(action.actorUnitId());
    DroneUnit ally = units.get(action.targetUnitId());
    if (escort == null || ally == null || escort.owner() != currentPlayer || ally.owner() != currentPlayer) {
      return false;
    }
    if (escort.unitType() != DroneUnitType.ESCORT || escort.id() == ally.id()) {
      return false;
    }
    return escort.position().manhattanDistance(ally.position()) == 1
        && !isJammed(escort.position())
        && !isJammed(ally.position());
  }

  private boolean isValidFortify(DroneAction action) {
    if (action.actorUnitId() == null || turnEnergy < configuration.fortifyCost()) {
      return false;
    }
    DroneUnit guardian = units.get(action.actorUnitId());
    return guardian != null
        && guardian.owner() == currentPlayer
        && guardian.unitType() == DroneUnitType.GUARDIAN
        && !isJammed(guardian.position());
  }

  private boolean isValidJamArea(DroneAction action) {
    if (action.actorUnitId() == null || turnEnergy < configuration.jamAreaCost()) {
      return false;
    }
    DroneUnit jammer = units.get(action.actorUnitId());
    return jammer != null
        && jammer.owner() == currentPlayer
        && jammer.unitType() == DroneUnitType.JAMMER
        && !isJammed(jammer.position());
  }

  public void applyAction(DroneAction action) {
    if (!isValidAction(action)) {
      throw new IllegalArgumentException("Invalid action: " + action);
    }
    switch (action.type()) {
      case PASS:
        break;
      case MOVE:
        units.get(action.actorUnitId()).setPosition(action.destination());
        break;
      case ATTACK:
        DroneUnit attacker = units.get(action.actorUnitId());
        applyUnitDamage(units.get(action.targetUnitId()),
            configuration.unitAttackDamage(attacker.unitType()));
        break;
      case ATTACK_STRUCTURE:
        dealStructureDamage(units.get(action.actorUnitId()), action.targetStructureCell());
        break;
      case PRODUCE:
        units.put(nextUnitId, new DroneUnit(nextUnitId, action.producedUnitType(),
            action.destination(), configuration.unitMaxHp(action.producedUnitType())));
        nextUnitId++;
        break;
      case SABOTAGE_OUTPOST:
        outpostAt(action.targetStructureCell()).ifPresent(
            outpost -> outpost.disableForDefenderTurns(configuration.outpostDisableDefenderTurns()));
        break;
      case SHIELD:
        shieldedUnits.put(action.targetUnitId(), 1);
        break;
      case FORTIFY:
        fortifiedUnits.put(action.actorUnitId(), configuration.fortifyOpponentTurns());
        break;
      case JAM_AREA:
        jamZones.add(new JamZone(units.get(action.actorUnitId()).position(),
            configuration.jamRadius(), currentPlayer, configuration.jamAreaOpponentTurns()));
        break;
      default:
        throw new IllegalStateException("Unhandled action type: " + action.type());
    }
    lastAction = action.toString();
    endTurn();
  }

  private void applyUnitDamage(DroneUnit target, int rawDamage) {
    if (target == null) {
      return;
    }
    int reducedDamage = rawDamage;
    if (fortifiedUnits.containsKey(target.id())) {
      reducedDamage = Math.max(0, reducedDamage - 1);
    }
    if (shieldedUnits.containsKey(target.id())) {
      reducedDamage = Math.max(0, reducedDamage - 1);
      shieldedUnits.remove(target.id());
    }
    if (reducedDamage > 0) {
      target.damage(reducedDamage);
    }
    if (target.hp() <= 0) {
      int removedId = target.id();
      units.remove(removedId);
      shieldedUnits.remove(removedId);
      fortifiedUnits.remove(removedId);
    }
  }

  private void dealStructureDamage(DroneUnit attacker, GridPosition targetCell) {
    int damage = configuration.unitStructureDamage(attacker.unitType());
    if (targetCell.equals(configuration.defenderBasePosition()) && currentPlayer == DronePlayer.ATTACKER) {
      defenderBaseHp = Math.max(0, defenderBaseHp - damage);
      return;
    }
    if (targetCell.equals(configuration.attackerBasePosition()) && currentPlayer == DronePlayer.DEFENDER) {
      attackerBaseHp = Math.max(0, attackerBaseHp - damage);
      return;
    }
    for (OutpostState outpost : outposts.values()) {
      if (outpost.position().equals(targetCell) && outpost.isAlive()) {
        outpost.damage(damage);
        return;
      }
    }
    throw new IllegalStateException("No attackable structure at " + targetCell);
  }

  private void endTurn() {
    DronePlayer previous = currentPlayer;

    tickStatusesAfterPlayerAction(previous);

    currentPlayer = currentPlayer.opponent();
    if (previous == DronePlayer.DEFENDER) {
      round++;
      for (OutpostState outpost : outposts.values()) {
        outpost.tickDefenderTurn();
      }
    }
    turnEnergy = currentPlayer == DronePlayer.ATTACKER
        ? configuration.attackerTurnEnergy()
        : configuration.defenderBaseTurnEnergy() + (activeOutposts() * configuration.outpostEnergyBonus());
  }

  private void tickStatusesAfterPlayerAction(DronePlayer actingPlayer) {
    tickShieldDurations(actingPlayer);
    tickFortifyDurations(actingPlayer);
    tickJamZones(actingPlayer);
  }

  private void tickShieldDurations(DronePlayer actingPlayer) {
    Iterator<Map.Entry<Integer, Integer>> iterator = shieldedUnits.entrySet().iterator();
    while (iterator.hasNext()) {
      Map.Entry<Integer, Integer> entry = iterator.next();
      DroneUnit unit = units.get(entry.getKey());
      if (unit == null) {
        iterator.remove();
        continue;
      }
      if (unit.owner() != actingPlayer) {
        int next = entry.getValue() - 1;
        if (next <= 0) {
          iterator.remove();
        } else {
          entry.setValue(next);
        }
      }
    }
  }

  private void tickFortifyDurations(DronePlayer actingPlayer) {
    Iterator<Map.Entry<Integer, Integer>> iterator = fortifiedUnits.entrySet().iterator();
    while (iterator.hasNext()) {
      Map.Entry<Integer, Integer> entry = iterator.next();
      DroneUnit unit = units.get(entry.getKey());
      if (unit == null) {
        iterator.remove();
        continue;
      }
      if (unit.owner() != actingPlayer) {
        int next = entry.getValue() - 1;
        if (next <= 0) {
          iterator.remove();
        } else {
          entry.setValue(next);
        }
      }
    }
  }

  private void tickJamZones(DronePlayer actingPlayer) {
    Iterator<JamZone> iterator = jamZones.iterator();
    while (iterator.hasNext()) {
      JamZone zone = iterator.next();
      if (zone.owner() != actingPlayer) {
        zone.tickTurn();
      }
      if (!zone.active()) {
        iterator.remove();
      }
    }
  }

  private boolean isInside(GridPosition position) {
    return 0 <= position.x() && position.x() < width() && 0 <= position.y() && position.y() < height();
  }

  private boolean isBlockedCell(GridPosition position) {
    return obstacleCells.contains(position) || isStructureCell(position) || unitAt(position).isPresent();
  }

  private Optional<DroneUnit> unitAt(GridPosition position) {
    for (DroneUnit unit : units.values()) {
      if (unit.position().equals(position)) {
        return Optional.of(unit);
      }
    }
    return Optional.empty();
  }

  private Optional<OutpostState> outpostAt(GridPosition position) {
    for (OutpostState outpost : outposts.values()) {
      if (outpost.position().equals(position)) {
        return Optional.of(outpost);
      }
    }
    return Optional.empty();
  }

  private boolean isStructureCell(GridPosition position) {
    if (position.equals(configuration.attackerBasePosition()) && attackerBaseHp > 0) {
      return true;
    }
    if (position.equals(configuration.defenderBasePosition()) && defenderBaseHp > 0) {
      return true;
    }
    for (OutpostState outpost : outposts.values()) {
      if (outpost.isAlive() && outpost.position().equals(position)) {
        return true;
      }
    }
    return false;
  }

  private boolean isJammed(GridPosition position) {
    for (JamZone zone : jamZones) {
      if (zone.active() && zone.affects(position)) {
        return true;
      }
    }
    return false;
  }

  private Set<GridPosition> enemyStructureCells(DronePlayer player) {
    Set<GridPosition> structures = new TreeSet<>(
        (left, right) -> left.x() != right.x() ? Integer.compare(left.x(), right.x())
            : Integer.compare(left.y(), right.y()));
    if (player == DronePlayer.ATTACKER && defenderBaseHp > 0) {
      structures.add(configuration.defenderBasePosition());
      for (OutpostState outpost : outposts.values()) {
        if (outpost.isAlive()) {
          structures.add(outpost.position());
        }
      }
    }
    if (player == DronePlayer.DEFENDER && attackerBaseHp > 0) {
      structures.add(configuration.attackerBasePosition());
    }
    return structures;
  }

  private Set<GridPosition> spawnCells(DronePlayer player) {
    Set<GridPosition> cells = new TreeSet<>(
        (left, right) -> left.x() != right.x() ? Integer.compare(left.x(), right.x())
            : Integer.compare(left.y(), right.y()));
    int minX = player == DronePlayer.ATTACKER ? 0 : width() - 2;
    int maxX = player == DronePlayer.ATTACKER ? 1 : width() - 1;
    for (int x = minX; x <= maxX; x++) {
      for (int y = 0; y < height(); y++) {
        cells.add(new GridPosition(x, y));
      }
    }
    return cells;
  }

  private boolean isSpawnZone(DronePlayer player, GridPosition position) {
    return player == DronePlayer.ATTACKER
        ? position.x() <= 1
        : position.x() >= width() - 2;
  }

  public String toTextRepresentation() {
    char[][] grid = new char[height()][width()];
    for (int y = 0; y < height(); y++) {
      for (int x = 0; x < width(); x++) {
        grid[y][x] = '.';
      }
    }

    for (GridPosition obstacle : obstacleCells) {
      grid[obstacle.y()][obstacle.x()] = '#';
    }
    if (attackerBaseHp > 0) {
      grid[configuration.attackerBasePosition().y()][configuration.attackerBasePosition().x()] = 'B';
    }
    if (defenderBaseHp > 0) {
      grid[configuration.defenderBasePosition().y()][configuration.defenderBasePosition().x()] = 'b';
    }
    for (OutpostState outpost : outposts.values()) {
      if (!outpost.isAlive()) {
        continue;
      }
      grid[outpost.position().y()][outpost.position().x()] = outpost.isActive() ? 'O' : 'o';
    }
    for (DroneUnit unit : units.values()) {
      grid[unit.position().y()][unit.position().x()] = unit.unitType().symbol();
    }

    StringBuilder builder = new StringBuilder();
    for (int y = 0; y < height(); y++) {
      builder.append(grid[y]).append('\n');
    }
    builder.append('\n');
    builder.append("=== STATUS ===").append('\n');
    builder.append("Round: ").append(round).append('/').append(configuration.maxRounds()).append('\n');
    builder.append("Current Player: ").append(currentPlayer).append('\n');
    builder.append("Attacker Energy: ").append(configuration.attackerTurnEnergy()).append('\n');
    builder.append("Defender Energy: ")
        .append(configuration.defenderBaseTurnEnergy() + (activeOutposts() * configuration.outpostEnergyBonus()))
        .append('\n');
    builder.append("Turn Energy: ").append(turnEnergy).append('\n');
    builder.append("Attacker Base HP: ").append(attackerBaseHp).append('\n');
    builder.append("Defender Base HP: ").append(defenderBaseHp).append('\n');
    builder.append("Attacker Units: ").append(unitCount(DronePlayer.ATTACKER)).append('\n');
    builder.append("Defender Units: ").append(unitCount(DronePlayer.DEFENDER)).append('\n');
    builder.append("Outposts: ").append(activeOutposts()).append(" active / ").append(outposts.size())
        .append(" total").append('\n');
    for (OutpostState outpost : outposts.values()) {
      builder.append("  - O").append(outpost.id())
          .append(" @ ").append(outpost.position())
          .append(" HP=").append(outpost.hp())
          .append(" state=");
      if (!outpost.isAlive()) {
        builder.append("destroyed");
      } else if (outpost.isDisabled()) {
        builder.append("disabled(").append(outpost.disabledTurnsRemaining()).append(')');
      } else {
        builder.append("active");
      }
      builder.append('\n');
    }
    builder.append("Jammed Zones: ").append(jamZones.size()).append('\n');
    for (JamZone zone : jamZones) {
      builder.append("  - center=").append(zone.center())
          .append(" turns=").append(zone.turnsRemaining())
          .append('\n');
    }
    builder.append("Shielded Units: ").append(shieldedUnits.keySet()).append('\n');
    builder.append("Fortified Units: ").append(fortifiedUnits.keySet()).append('\n');
    builder.append("Last Action: ").append(lastAction).append('\n');
    Optional<Integer> winner = winnerPlayerId();
    if (winner.isPresent()) {
      builder.append("Winner: ").append(DronePlayer.fromPlayerId(winner.get()));
    } else {
      builder.append("Winner: N/A");
    }
    return builder.toString();
  }

  public int unitCount(DronePlayer player) {
    int count = 0;
    for (DroneUnit unit : units.values()) {
      if (unit.owner() == player) {
        count++;
      }
    }
    return count;
  }

  public Optional<GridPosition> unitPosition(int unitId) {
    DroneUnit unit = units.get(unitId);
    return unit == null ? Optional.empty() : Optional.of(unit.position());
  }

  public Optional<Integer> unitHp(int unitId) {
    DroneUnit unit = units.get(unitId);
    return unit == null ? Optional.empty() : Optional.of(unit.hp());
  }

  public long stateHash() {
    long hash = 1469598103934665603L;
    hash = mix(hash, round);
    hash = mix(hash, currentPlayer.getPlayerId());
    hash = mix(hash, turnEnergy);
    hash = mix(hash, attackerBaseHp);
    hash = mix(hash, defenderBaseHp);
    hash = mix(hash, nextUnitId);

    List<Integer> unitIds = new ArrayList<>(units.keySet());
    Collections.sort(unitIds);
    for (Integer unitId : unitIds) {
      DroneUnit unit = units.get(unitId);
      hash = mix(hash, unitId);
      hash = mix(hash, unit.unitType().ordinal());
      hash = mix(hash, unit.position().x());
      hash = mix(hash, unit.position().y());
      hash = mix(hash, unit.hp());
    }

    List<Integer> outpostIds = new ArrayList<>(outposts.keySet());
    Collections.sort(outpostIds);
    for (Integer outpostId : outpostIds) {
      OutpostState outpost = outposts.get(outpostId);
      hash = mix(hash, outpostId);
      hash = mix(hash, outpost.position().x());
      hash = mix(hash, outpost.position().y());
      hash = mix(hash, outpost.hp());
      hash = mix(hash, outpost.disabledTurnsRemaining());
    }

    List<Integer> shieldedIds = new ArrayList<>(shieldedUnits.keySet());
    Collections.sort(shieldedIds);
    for (Integer unitId : shieldedIds) {
      hash = mix(hash, unitId);
      hash = mix(hash, shieldedUnits.get(unitId));
    }

    List<Integer> fortifiedIds = new ArrayList<>(fortifiedUnits.keySet());
    Collections.sort(fortifiedIds);
    for (Integer unitId : fortifiedIds) {
      hash = mix(hash, unitId);
      hash = mix(hash, fortifiedUnits.get(unitId));
    }

    for (JamZone zone : jamZones) {
      hash = mix(hash, zone.center().x());
      hash = mix(hash, zone.center().y());
      hash = mix(hash, zone.owner().ordinal());
      hash = mix(hash, zone.turnsRemaining());
    }
    return hash;
  }

  private static long mix(long hash, int value) {
    hash ^= value;
    hash *= 1099511628211L;
    return hash;
  }
}
