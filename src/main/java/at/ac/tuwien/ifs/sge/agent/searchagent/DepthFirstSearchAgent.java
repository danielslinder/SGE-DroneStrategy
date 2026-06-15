package at.ac.tuwien.ifs.sge.agent.searchagent;

import at.ac.tuwien.ifs.sge.engine.Logger;
import at.ac.tuwien.ifs.sge.game.Game;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.List;

public class DepthFirstSearchAgent<G extends Game<A, ?>, A> extends AbstractSearchAgent<G, A> {

  public DepthFirstSearchAgent() {
    super();
  }

  public DepthFirstSearchAgent(Logger log) {
    super(log);
  }

  public DepthFirstSearchAgent(int maxDepth, int maxNodes) {
    super(maxDepth, maxNodes);
  }

  @Override
  protected Frontier<A> newFrontier() {
    return new StackFrontier<>();
  }

  @Override
  protected void addChildren(Frontier<A> frontier, List<SearchNode<A>> children) {
    for (int i = children.size() - 1; i >= 0; i--) {
      frontier.add(children.get(i));
    }
  }

  private static final class StackFrontier<A> implements Frontier<A> {
    private final Deque<SearchNode<A>> stack = new ArrayDeque<>();

    @Override
    public void add(SearchNode<A> node) {
      stack.push(node);
    }

    @Override
    public SearchNode<A> remove() {
      return stack.pop();
    }

    @Override
    public boolean isEmpty() {
      return stack.isEmpty();
    }
  }
}
