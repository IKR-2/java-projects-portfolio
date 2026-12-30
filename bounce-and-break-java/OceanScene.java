package edu.uw.tcss.view;

import edu.uw.tcss.model.BubbleBreakGame;
import edu.uw.tcss.model.BubbleBreakGame.Brick;
import edu.uw.tcss.model.BubbleBreakGame.Phase;
import edu.uw.tcss.model.BubbleBreakGame.Snapshot;

import java.awt.Color;
import java.awt.geom.Point2D;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Deque;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.WeakHashMap;

/**
 * The purely visual state shared by every panel of one game: the animation clock, the bubbles
 * released when a brick breaks and the water trail behind the ball. It only watches the game's
 * published snapshots; it never changes the game. Use it on the Swing event dispatch thread.
 */
final class OceanScene {

    /** How many recent ball positions make up the water trail. */
    private static final int TRAIL_LENGTH = 16;
    private static final int BUBBLES_PER_BRICK = 9;
    /** Longest animation step, so a stalled frame does not make the bubbles jump. */
    private static final double MAX_STEP = 0.1;
    private static final Map<BubbleBreakGame, OceanScene> SCENES = new WeakHashMap<>();

    private final List<Bubble> myBubbles = new ArrayList<>();
    private final Map<Long, Deque<Point2D.Double>> myTrails = new HashMap<>();
    private final Random myRandom = new Random();
    private long myLastNanos = System.nanoTime();
    private double myTime;

    private OceanScene(final BubbleBreakGame game) {
        game.addPropertyChangeListener(event -> {
            if (BubbleBreakGame.PROPERTY_STATE.equals(event.getPropertyName())) {
                observe((Snapshot) event.getOldValue(), (Snapshot) event.getNewValue());
            }
        });
    }

    /** Returns the scene for {@code game}, creating it on first use. */
    static OceanScene of(final BubbleBreakGame game) {
        return SCENES.computeIfAbsent(game, OceanScene::new);
    }

    /** Moves the animation forward by the real time since the previous call. */
    void advance() {
        final long now = System.nanoTime();
        final double step = Math.min((now - myLastNanos) / 1e9, MAX_STEP);
        myLastNanos = now;
        myTime += step;
        for (final Bubble bubble : myBubbles) {
            bubble.age += step;
            bubble.x += bubble.driftX * step + Math.sin(myTime * 6 + bubble.wobble) * 8 * step;
            bubble.y += bubble.riseY * step;
            bubble.riseY *= Math.pow(0.55, step);
        }
        myBubbles.removeIf(bubble -> bubble.age >= bubble.life);
    }

    /** Seconds of animation so far; drives every swaying and drifting decoration. */
    double time() {
        return myTime;
    }

    /** The bubbles released by broken bricks that are still on screen. */
    List<Bubble> bubbles() {
        return Collections.unmodifiableList(myBubbles);
    }

    boolean hasBubbles() {
        return !myBubbles.isEmpty();
    }

    /** Recent ball positions, oldest first. */
    List<Point2D.Double> trail(final long ballId) {
        final var trail = myTrails.get(ballId);
        return trail == null ? List.of() : List.copyOf(trail);
    }

    private void observe(final Snapshot previous, final Snapshot state) {
        if (state.phase() == Phase.PLAYING
                && (previous.phase() == Phase.WINNER || previous.phase() == Phase.GAME_OVER)) {
            myBubbles.clear();
        } else if (state.bricks().size() < previous.bricks().size()) {
            final var positions = new HashSet<Point2D.Double>();
            for (final Brick brick : state.bricks()) {
                positions.add(new Point2D.Double(brick.x(), brick.y()));
            }
            for (final Brick brick : previous.bricks()) {
                if (!positions.contains(new Point2D.Double(brick.x(), brick.y()))) {
                    burst(brick);
                }
            }
        }
        if (state.phase() == Phase.PLAYING || state.phase() == Phase.WINNER) {
            myTrails.keySet().removeIf(id -> state.balls().stream().noneMatch(ball -> ball.id() == id));
            for (final var ball : state.balls()) {
                final var trail = myTrails.computeIfAbsent(ball.id(), id -> new ArrayDeque<>());
                trail.addLast(new Point2D.Double(ball.centerX(), ball.centerY()));
                if (trail.size() > TRAIL_LENGTH) {
                    trail.removeFirst();
                }
            }
        } else {
            myTrails.clear();
        }
    }

    private void burst(final Brick brick) {
        final Color tint = OceanArt.brickColor(brick.row());
        for (int i = 0; i < BUBBLES_PER_BRICK; i++) {
            final Bubble bubble = new Bubble();
            bubble.x = brick.x() + myRandom.nextDouble() * brick.width();
            bubble.y = brick.y() + myRandom.nextDouble() * brick.height();
            bubble.radius = 2 + myRandom.nextDouble() * 4;
            bubble.driftX = (myRandom.nextDouble() - 0.5) * 90;
            bubble.riseY = -50 - myRandom.nextDouble() * 90;
            bubble.life = 0.7 + myRandom.nextDouble() * 0.7;
            bubble.wobble = myRandom.nextDouble() * Math.PI * 2;
            bubble.tint = tint;
            myBubbles.add(bubble);
        }
    }

    /** One short-lived bubble; the fields are changed only by its scene. */
    static final class Bubble {
        double x;
        double y;
        double radius;
        double driftX;
        double riseY;
        double age;
        double life;
        double wobble;
        Color tint;
    }
}
