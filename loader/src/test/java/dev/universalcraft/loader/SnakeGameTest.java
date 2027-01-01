package dev.universalcraft.loader;

import org.junit.jupiter.api.Test;

import java.awt.Point;
import java.util.Random;

import static org.junit.jupiter.api.Assertions.*;

class SnakeGameTest {
    @Test
    void movesAndRejectsAnImmediateReverse() {
        SnakeGame game = new SnakeGame(new Random(4));
        game.turn(-1, 0);
        game.tick();
        assertEquals(new Point(10, 10), game.body().peekFirst());
        assertFalse(game.over());
    }

    @Test
    void eatsFoodAndGrows() {
        Random foodOnNextCell = new Random() {
            private final int[] values = {10, 10, 11, 10};
            private int next;
            @Override public int nextInt(int bound) { return values[next++] % bound; }
        };
        SnakeGame game = new SnakeGame(foodOnNextCell);
        game.tick();
        assertEquals(1, game.score());
        assertEquals(4, game.body().size());
        assertEquals(new Point(10, 10), game.body().peekFirst());
    }

    @Test
    void endsAtTheWallAndRestartResetsTheGame() {
        SnakeGame game = new SnakeGame(new Random(5));
        game.turn(0, -1);
        for (int i = 0; i < 11; i++) game.tick();
        assertTrue(game.over());
        game.restart();
        assertFalse(game.over());
        assertEquals(0, game.score());
        assertEquals(3, game.body().size());
    }
}
