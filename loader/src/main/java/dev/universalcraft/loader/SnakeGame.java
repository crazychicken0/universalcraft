package dev.universalcraft.loader;

import java.awt.Point;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.Random;

/** Small deterministic-tick Snake model used by the conversion loading window. */
final class SnakeGame {
    static final int CELLS = 20;
    private final Deque<Point> body = new ArrayDeque<>();
    private final Random random;
    private Point food;
    private int dx, dy, score;
    private boolean over;

    SnakeGame() { this(new Random()); }

    SnakeGame(Random random) {
        this.random = random;
        restart();
    }

    void turn(int x, int y) {
        if (x == 0 && y == 0 || body.size() > 1 && dx == -x && dy == -y) return;
        dx = x;
        dy = y;
    }

    void tick() {
        if (over) return;
        Point head = body.peekFirst();
        Point next = new Point(head.x + dx, head.y + dy);
        if (next.x < 0 || next.y < 0 || next.x >= CELLS || next.y >= CELLS || body.contains(next)) {
            over = true;
            return;
        }
        body.addFirst(next);
        if (next.equals(food)) {
            score++;
            placeFood();
        } else body.removeLast();
    }

    void restart() {
        body.clear();
        body.add(new Point(9, 10)); body.add(new Point(8, 10)); body.add(new Point(7, 10));
        dx = 1; dy = 0; score = 0; over = false;
        placeFood();
    }

    private void placeFood() {
        do { food = new Point(random.nextInt(CELLS), random.nextInt(CELLS)); }
        while (body.contains(food));
    }

    Deque<Point> body() { return body; }
    Point food() { return food; }
    int score() { return score; }
    boolean over() { return over; }
}
