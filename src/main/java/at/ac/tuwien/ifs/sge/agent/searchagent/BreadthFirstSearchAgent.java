package at.ac.tuwien.ifs.sge.agent.searchagent;

import at.ac.tuwien.ifs.sge.engine.Logger;
import at.ac.tuwien.ifs.sge.game.Game;
import java.util.ArrayDeque;
import java.util.List;
import java.util.Queue;

public class BreadthFirstSearchAgent<G extends Game<A, ?>, A> extends AbstractSearchAgent<G, A> {

  public BreadthFirstSearchAgent() {
    super();
  }

  public BreadthFirstSearchAgent(Logger log) {
    super(log);
  }

  public BreadthFirstSearchAgent(int maxDepth, int maxNodes) {
    super(maxDepth, maxNodes);
  }

  @Override
  protected Frontier<A> newFrontier() {
    return new QueueFrontier<>();
  }

  @Override
  protected void addChildren(Frontier<A> frontier, List<SearchNode<A>> children) {
    for (SearchNode<A> child : children) {
      frontier.add(child);
    }
  }

  private static final class QueueFrontier<A> implements Frontier<A> {
    private final Queue<SearchNode<A>> queue = new ArrayDeque<>();

    @Override
    public void add(SearchNode<A> node) {
      queue.add(node);
    }

    @Override
    public SearchNode<A> remove() {
      return queue.remove();
    }

    @Override
    public boolean isEmpty() {
      return queue.isEmpty();
    }
  }
}
