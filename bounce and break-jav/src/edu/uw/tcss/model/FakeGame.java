package edu.uw.tcss.model;

import java.beans.PropertyChangeListener;
import java.beans.PropertyChangeSupport;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Set;

/**
 * A static model for previewing the five Bubble Break wireframes.
 * Use {@link #showPhase(Phase)} to select a board directly.
 */
public final class FakeGame implements BubbleBreakGame {

    private static final Set<Integer> PLAYING_GAPS = Set.of(87, 88, 89, 90, 76, 77, 65);
    private static final Set<Integer> GAME_OVER_GAPS = Set.of(50, 51, 52, 55, 56);

    private static final Snapshot READY = board(Phase.READY, 0, 3, 350,
            List.of(new Ball(1, 400, 551, 9)), bricks(8, PLAYING_GAPS));
    private static final Snapshot LAUNCHED = board(Phase.PLAYING, 0, 3, 350,
            List.of(new Ball(1, 400, 530, 9)), READY.bricks());
    private static final Snapshot PLAYING = new Snapshot(Phase.PLAYING, 800, 600, 450, 3, 2,
            new Paddle(420, 560, 150, 15),
            List.of(new Ball(1, 509, 409, 9), new Ball(2, 285, 358, 9)),
            bricks(8, PLAYING_GAPS, true),
            List.of(new Drop(DropType.FAST_PADDLE, 310, 450, 22, 22),
                    new Drop(DropType.FAST_BALL, 585, 325, 22, 22)), Set.of(DropType.WIDE_PADDLE));
    private static final Snapshot LIFE_LOST = board(Phase.LIFE_LOST, 450, 2, 400,
            List.of(new Ball(3, 450, 551, 9)), PLAYING.bricks());
    private static final Snapshot RESUMED = board(Phase.PLAYING, 450, 2, 400,
            List.of(new Ball(3, 450, 530, 9)), PLAYING.bricks());
    private static final Snapshot GAME_OVER = board(Phase.GAME_OVER, 1100, 0, 350,
            List.of(), bricks(5, GAME_OVER_GAPS));
    private static final Snapshot WINNER = board(Phase.WINNER, 4800, 2, 260,
            List.of(new Ball(4, 309, 389, 9)), List.of());

    private final PropertyChangeSupport myListeners = new PropertyChangeSupport(this);
    private Snapshot mySnapshot = READY;

    /**
     * Displays the fixed wireframe board for the given phase.
     *
     * @param phase the board to display
     */
    public void showPhase(final Phase phase) {
        setSnapshot(switch (phase) {
            case READY -> READY;
            case PLAYING -> PLAYING;
            case LIFE_LOST -> LIFE_LOST;
            case GAME_OVER -> GAME_OVER;
            case WINNER -> WINNER;
        });
    }

    @Override
    public void pressAnyKey() {
        switch (mySnapshot.phase()) {
            case READY, GAME_OVER, WINNER -> setSnapshot(LAUNCHED);
            case LIFE_LOST -> setSnapshot(RESUMED);
            case PLAYING -> { }
        }
    }

    @Override
    public void advanceFrame(final int direction) {
        if (direction < -1 || direction > 1) {
            throw new IllegalArgumentException("Direction must be -1, 0 or 1");
        }
    }

    @Override
    public Snapshot snapshot() {
        return mySnapshot;
    }

    @Override
    public void addPropertyChangeListener(final PropertyChangeListener listener) {
        myListeners.addPropertyChangeListener(Objects.requireNonNull(listener));
    }

    private void setSnapshot(final Snapshot snapshot) {
        final Snapshot previous = mySnapshot;
        mySnapshot = snapshot;
        myListeners.firePropertyChange(PROPERTY_STATE, previous, snapshot);
    }

    private static Snapshot board(final Phase phase, final int score, final int lives,
                                  final int paddleX, final List<Ball> balls, final List<Brick> bricks) {
        return new Snapshot(phase, 800, 600, score, lives, 0,
                new Paddle(paddleX, 560, 100, 15), balls, bricks, List.of(), Set.of());
    }

    private static List<Brick> bricks(final int rows, final Set<Integer> gaps) {
        return bricks(rows, gaps, false);
    }

    private static List<Brick> bricks(final int rows, final Set<Integer> gaps, final boolean damaged) {
        final int columns = 12;
        final List<Brick> bricks = new ArrayList<>();
        for (int row = 0; row < rows; row++) {
            for (int column = 0; column < columns; column++) {
                if (!gaps.contains(row * columns + column)) {
                    final int hits = row < 2 ? 2 : 1;
                    final int remaining = damaged && row == 1 && column == 4 ? 1 : hits;
                    bricks.add(new Brick(30 + 62 * column, 70 + 24 * row, 58, 20, row, hits, remaining));
                }
            }
        }
        return bricks;
    }
}
