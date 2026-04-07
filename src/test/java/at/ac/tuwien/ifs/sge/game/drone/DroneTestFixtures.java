package at.ac.tuwien.ifs.sge.game.drone;

import java.util.ArrayList;
import java.util.List;

final class DroneTestFixtures {

  private DroneTestFixtures() {
  }

  static DroneConfiguration smallFixture() {
    return new DroneConfiguration(
        6,
        4,
        12,
        4,
        4,
        1,
        10,
        8,
        3,
        new GridPosition(0, 1),
        new GridPosition(5, 1),
        List.of(new GridPosition(2, 3)),
        List.of(new GridPosition(4, 2)),
        List.of(
            new DroneConfiguration.InitialUnitPlacement(DroneUnitType.STRIKER, new GridPosition(1, 1)),
            new DroneConfiguration.InitialUnitPlacement(DroneUnitType.SABOTEUR, new GridPosition(1, 2)),
            new DroneConfiguration.InitialUnitPlacement(DroneUnitType.INTERCEPTOR, new GridPosition(4, 1))
        )
    );
  }

  static DroneConfiguration defaultFixture() {
    return DroneConfiguration.defaultConfiguration();
  }

  static DroneConfiguration stressFixture() {
    List<GridPosition> obstacles = new ArrayList<>();
    for (int x = 4; x <= 9; x++) {
      obstacles.add(new GridPosition(x, 3));
      obstacles.add(new GridPosition(x, 8));
    }

    List<DroneConfiguration.InitialUnitPlacement> units = new ArrayList<>();
    units.add(new DroneConfiguration.InitialUnitPlacement(DroneUnitType.STRIKER, new GridPosition(1, 4)));
    units.add(new DroneConfiguration.InitialUnitPlacement(DroneUnitType.STRIKER, new GridPosition(1, 6)));
    units.add(new DroneConfiguration.InitialUnitPlacement(DroneUnitType.SABOTEUR, new GridPosition(2, 5)));
    units.add(new DroneConfiguration.InitialUnitPlacement(DroneUnitType.ESCORT, new GridPosition(2, 4)));
    units.add(new DroneConfiguration.InitialUnitPlacement(DroneUnitType.ESCORT, new GridPosition(2, 6)));
    units.add(new DroneConfiguration.InitialUnitPlacement(DroneUnitType.INTERCEPTOR, new GridPosition(12, 4)));
    units.add(new DroneConfiguration.InitialUnitPlacement(DroneUnitType.INTERCEPTOR, new GridPosition(12, 6)));
    units.add(new DroneConfiguration.InitialUnitPlacement(DroneUnitType.GUARDIAN, new GridPosition(11, 5)));
    units.add(new DroneConfiguration.InitialUnitPlacement(DroneUnitType.JAMMER, new GridPosition(11, 4)));
    units.add(new DroneConfiguration.InitialUnitPlacement(DroneUnitType.JAMMER, new GridPosition(11, 6)));

    return new DroneConfiguration(
        14,
        12,
        40,
        5,
        5,
        1,
        16,
        10,
        4,
        new GridPosition(0, 5),
        new GridPosition(13, 5),
        obstacles,
        List.of(new GridPosition(10, 2), new GridPosition(10, 5), new GridPosition(10, 9)),
        units
    );
  }
}
