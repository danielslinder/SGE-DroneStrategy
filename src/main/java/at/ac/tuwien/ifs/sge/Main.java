package at.ac.tuwien.ifs.sge;

import at.ac.tuwien.ifs.sge.game.drone.DroneTactics;

public class Main {
  public static void main(String[] args) {
    DroneTactics game = new DroneTactics();
    System.out.println(game.toTextRepresentation());
    System.out.println("Possible actions: " + game.getPossibleActions().size());
  }
}
