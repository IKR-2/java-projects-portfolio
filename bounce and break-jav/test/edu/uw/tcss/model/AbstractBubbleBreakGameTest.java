package edu.uw.tcss.model;

import static org.junit.jupiter.api.Assertions.*;

import edu.uw.tcss.model.BubbleBreakGame.Ball;
import edu.uw.tcss.model.BubbleBreakGame.Brick;
import edu.uw.tcss.model.BubbleBreakGame.Drop;
import edu.uw.tcss.model.BubbleBreakGame.DropType;
import edu.uw.tcss.model.BubbleBreakGame.Paddle;
import edu.uw.tcss.model.BubbleBreakGame.Phase;
import edu.uw.tcss.model.BubbleBreakGame.Snapshot;
import java.beans.PropertyChangeEvent;
import java.beans.PropertyChangeListener;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.NavigableMap;
import java.util.Random;
import java.util.Set;
import java.util.TreeMap;
import java.util.function.Consumer;
import java.util.function.Predicate;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

/**
 * Contract tests for {@link BubbleBreakGame}, written only against the interface and its
 * Javadoc. To run them against an implementation, subclass this class and return a new
 * game from {@link #createGame()}.
 *
 * <p>Every call made through {@link #step(int)} and {@link #press()} is checked against the
 * per-call rules of the Javadoc (notification, paddle movement, phase changes, scoring,
 * field bounds), so each test that plays the game also checks those rules on every frame.
 *
 * @author Viet Hoang
 * @author Claude Code
 * @version Sprint 2
 */
public abstract class AbstractBubbleBreakGameTest {

    private static final int WIDTH = 800;
    private static final int HEIGHT = 600;
    private static final double PADDLE_WIDTH = 100;
    private static final double PADDLE_HEIGHT = 15;
    private static final int PADDLE_STEP = 7;
    private static final int START_LIVES = 3;
    private static final int BRICK_COUNT = 96;
    private static final int ROWS = 8;
    private static final double SPEEDUP = 1.1;
    private static final int BRICKS_PER_SPEEDUP = 3;
    /** The ball's largest step per frame; the contract only says "a maximum speed". */
    private static final double MAX_STEP = 8;
    private static final double EPS = 1e-6;
    /** How far the ball's bottom may be from the paddle's top and still count as resting. */
    private static final double REST_TOLERANCE = 1.0;
    private static final int MAX_FRAMES = 200_000;
    private static final int MAX_WIN_FRAMES = 20_000_000;
    /** Bricks to break in a tracked rally, enough for several speed-ups. */
    private static final int RALLY_BRICKS = 16;
    private static final int[] BAD_DIRECTIONS = {-2, 2, 7, Integer.MIN_VALUE, Integer.MAX_VALUE};
    private static final int[] DIRECTIONS = {-1, 0, 1};
    private static final String NO_EVENT = "no event expected";
    private static final String PADDLE_MOVES = "paddle moves 7 px";
    /** Snapshots before a paddle bounce needed to see two clean incoming steps. */
    private static final int BEFORE_BOUNCE = 3;

    private final List<PropertyChangeEvent> myEvents = new ArrayList<>();
    private final List<Thread> myEventThreads = new ArrayList<>();
    private BubbleBreakGame myGame;
    private Snapshot myInitial;
    private double myFastestStep;

    /**
     * Creates a new game, in its initial state, for one test.
     *
     * @return a new game
     */
    protected abstract BubbleBreakGame createGame();

    /** Creates the game, records its initial snapshot and registers the recording listener. */
    @BeforeEach
    void setUp() {
        myGame = createGame();
        myInitial = myGame.snapshot();
        myGame.addPropertyChangeListener(this::record);
    }

    // ---------------------------------------------------------------- checked calls

    private void record(final PropertyChangeEvent theEvent) {
        myEvents.add(theEvent);
        myEventThreads.add(Thread.currentThread());
    }

    private Snapshot snap() {
        return myGame.snapshot();
    }

    /** Calls advanceFrame and checks every rule the Javadoc gives for that call. */
    private Snapshot step(final int theDirection) {
        final Snapshot before = snap();
        myGame.advanceFrame(theDirection);
        final Snapshot after = snap();
        checkInvariants(after);
        checkNotification(before, after);
        switch (before.phase()) {
            case PLAYING -> checkPlayingFrame(before, after, theDirection);
            case READY, LIFE_LOST -> checkRestingFrame(before, after, theDirection);
            default -> assertEquals(before, after, "nothing changes after the game has ended");
        }
        return after;
    }

    /** Calls pressAnyKey and checks every rule the Javadoc gives for that call. */
    private Snapshot press() {
        final Snapshot before = snap();
        myGame.pressAnyKey();
        final Snapshot after = snap();
        checkInvariants(after);
        checkNotification(before, after);
        if (before.phase() == Phase.PLAYING) {
            assertEquals(before, after, "pressAnyKey has no effect while PLAYING");
        } else {
            assertEquals(Phase.PLAYING, after.phase());
            assertNotEquals(before, after, "the phase always changes, so an event is fired");
        }
        if (before.phase() == Phase.READY || before.phase() == Phase.LIFE_LOST) {
            assertEquals(before.score(), after.score());
            assertEquals(before.livesRemaining(), after.livesRemaining());
            assertEquals(Set.copyOf(before.bricks()), Set.copyOf(after.bricks()));
        } else if (before.phase() != Phase.PLAYING) {
            assertFreshGame(after);
        }
        return after;
    }

    /** One event if and only if the snapshot changed, carrying the old and new snapshots. */
    private void checkNotification(final Snapshot theBefore, final Snapshot theAfter) {
        if (theBefore.equals(theAfter)) {
            assertTrue(myEvents.isEmpty(), NO_EVENT);
        } else {
            assertEquals(1, myEvents.size(), "exactly one event per call that changes the state");
            final PropertyChangeEvent event = myEvents.getFirst();
            assertEquals(BubbleBreakGame.PROPERTY_STATE, event.getPropertyName());
            assertEquals(theBefore, event.getOldValue());
            assertEquals(theAfter, event.getNewValue());
            assertSame(Thread.currentThread(), myEventThreads.getFirst());
        }
        myEvents.clear();
        myEventThreads.clear();
    }

    private void checkPlayingFrame(final Snapshot theBefore, final Snapshot theAfter, final int theDir) {
        assertNotEquals(theBefore.balls(), theAfter.balls(), "the balls move every PLAYING frame");
        assertEquals(Math.min(paddleXAfter(theBefore, theDir), WIDTH - theAfter.paddle().width()),
                theAfter.paddle().x(), EPS, PADDLE_MOVES);
        assertEquals(theBefore.paddle().y(), theAfter.paddle().y(), EPS);
        if (!theBefore.bricks().equals(theAfter.bricks())) {
            for (final Brick brick : theAfter.bricks()) {
                assertTrue(theBefore.bricks().stream().anyMatch(old -> old.x() == brick.x()
                        && old.y() == brick.y() && old.maxHits() == brick.maxHits()
                        && old.hitsRemaining() >= brick.hitsRemaining()),
                        "surviving bricks keep their position and can only lose durability");
            }
        }
        final int removed = theBefore.bricks().size() - theAfter.bricks().size();
        assertEquals(theBefore.score() + scoreForBricks(theBefore, removed), theAfter.score(),
                "each brick scores 50 x multiplier plus the combo bonus");
        if (theAfter.phase() == Phase.LIFE_LOST || theAfter.phase() == Phase.GAME_OVER) {
            assertEquals(0, theAfter.combo(), "losing the ball ends the combo");
        } else {
            assertEquals(theBefore.combo() + removed, theAfter.combo(), "each brick extends the combo");
        }
        if (theAfter.bricks().isEmpty()) {
            assertEquals(Phase.WINNER, theAfter.phase(), "breaking the last brick wins");
        }
        switch (theAfter.phase()) {
            case PLAYING, WINNER -> {
                assertEquals(theBefore.livesRemaining(), theAfter.livesRemaining());
                assertBallInField(theAfter);
            }
            case LIFE_LOST -> {
                assertEquals(theBefore.livesRemaining() - 1, theAfter.livesRemaining());
                assertTrue(theAfter.livesRemaining() > 0);
                assertBallResting(theAfter);
            }
            case GAME_OVER -> {
                assertEquals(1, theBefore.livesRemaining(), "GAME_OVER only when the last life is lost");
                assertEquals(0, theAfter.livesRemaining());
            }
            default -> fail("PLAYING never returns to READY");
        }
    }

    private void checkRestingFrame(final Snapshot theBefore, final Snapshot theAfter, final int theDir) {
        assertEquals(theBefore.phase(), theAfter.phase(), "advanceFrame does not change this phase");
        assertEquals(Math.min(paddleXAfter(theBefore, theDir), WIDTH - theAfter.paddle().width()),
                theAfter.paddle().x(), EPS, PADDLE_MOVES);
        final double moved = theAfter.paddle().x() - theBefore.paddle().x();
        assertEquals(theBefore.balls().getFirst().centerX() + moved, theAfter.balls().getFirst().centerX(), EPS, "ball moves with paddle");
        assertEquals(theBefore.balls().getFirst().centerY(), theAfter.balls().getFirst().centerY(), EPS);
        assertBallResting(theAfter);
        assertEquals(theBefore.score(), theAfter.score());
        assertEquals(theBefore.livesRemaining(), theAfter.livesRemaining());
        assertEquals(theBefore.combo(), theAfter.combo());
        assertEquals(theBefore.bricks(), theAfter.bricks());
        assertEquals(moved != 0, !theBefore.equals(theAfter), "an event only when the paddle moves");
    }

    /** Facts every snapshot must satisfy, from the record and class Javadoc. */
    private static void checkInvariants(final Snapshot theSnap) {
        assertNotNull(theSnap);
        assertEquals(WIDTH, theSnap.fieldWidth());
        assertEquals(HEIGHT, theSnap.fieldHeight());
        assertTrue(theSnap.score() >= 0, "score is never negative");
        assertTrue(theSnap.combo() >= 0 && theSnap.combo() <= BRICK_COUNT - theSnap.bricks().size(),
                "combo is at most the bricks broken");
        if (theSnap.phase() == Phase.READY || theSnap.phase() == Phase.LIFE_LOST
                || theSnap.phase() == Phase.GAME_OVER) {
            assertEquals(0, theSnap.combo(), "no combo while the ball is not in play");
        }
        assertTrue(theSnap.livesRemaining() >= 0 && theSnap.livesRemaining() <= START_LIVES);
        final Paddle paddle = theSnap.paddle();
        assertEquals(theSnap.activeEffects().contains(DropType.WIDE_PADDLE) ? 150 : PADDLE_WIDTH,
                paddle.width(), EPS);
        assertEquals(PADDLE_HEIGHT, paddle.height(), EPS);
        assertTrue(paddle.x() >= -EPS && paddle.x() + paddle.width() <= WIDTH + EPS, "paddle inside walls");
        assertEquals(theSnap.balls().size(),
                theSnap.balls().stream().map(Ball::id).distinct().count(), "active ball IDs are distinct");
        switch (theSnap.phase()) {
            case READY, LIFE_LOST -> assertEquals(1, theSnap.balls().size());
            case PLAYING -> assertTrue(theSnap.balls().size() >= 1 && theSnap.balls().size() <= 2);
            case GAME_OVER -> assertTrue(theSnap.balls().isEmpty());
            case WINNER -> assertTrue(theSnap.balls().size() <= 2);
        }
        if (theSnap.phase() == Phase.LIFE_LOST || theSnap.phase() == Phase.GAME_OVER) {
            assertTrue(theSnap.drops().isEmpty());
            assertTrue(theSnap.activeEffects().isEmpty());
        }
        if (theSnap.phase() == Phase.WINNER) {
            assertTrue(theSnap.bricks().isEmpty(), "no bricks in WINNER");
        }
        for (final Brick brick : theSnap.bricks()) {
            assertTrue(brick.row() >= 0 && brick.row() < ROWS, "row is 0 to 7");
            assertEquals(brick.row() < 2 ? 2 : 1, brick.maxHits());
            assertTrue(brick.hitsRemaining() >= 1 && brick.hitsRemaining() <= brick.maxHits());
        }
    }

    /**
     * The points {@code theRemoved} bricks broken in one frame score: 50 x multiplier (1.0, plus
     * 0.1 per two bricks already broken) plus 10 per brick already in the combo, up to 100.
     */
    private static int scoreForBricks(final Snapshot theBefore, final int theRemoved) {
        int points = 0;
        for (int i = 0; i < theRemoved; i++) {
            points += 5 * (10 + (broken(theBefore) + i) / 2) + 10 * Math.min(theBefore.combo() + i, 10);
        }
        return points;
    }

    private static double paddleXAfter(final Snapshot theBefore, final int theDir) {
        final double maxX = WIDTH - theBefore.paddle().width();
        final double step = theBefore.activeEffects().contains(DropType.FAST_PADDLE) ? 10.5 : PADDLE_STEP;
        return Math.clamp(theBefore.paddle().x() + step * theDir, 0, maxX);
    }

    private static void assertBallResting(final Snapshot theSnap) {
        final Ball ball = theSnap.balls().getFirst();
        final Paddle paddle = theSnap.paddle();
        assertEquals(paddle.y(), ball.centerY() + ball.radius(), REST_TOLERANCE, "ball rests on paddle top");
        assertTrue(ball.centerX() >= paddle.x() && ball.centerX() <= paddle.x() + paddle.width(),
                "ball is over the paddle");
    }

    private static void assertBallInField(final Snapshot theSnap) {
        for (final Ball ball : theSnap.balls()) {
            assertTrue(ball.centerX() - ball.radius() >= -EPS, "ball inside left wall");
            assertTrue(ball.centerX() + ball.radius() <= WIDTH + EPS, "ball inside right wall");
            assertTrue(ball.centerY() - ball.radius() >= -EPS, "ball inside top");
            assertTrue(ball.centerY() + ball.radius() <= HEIGHT + EPS, "ball has not reached the bottom");
        }
    }

    private void assertFreshGame(final Snapshot theSnap) {
        assertEquals(START_LIVES, theSnap.livesRemaining());
        assertEquals(0, theSnap.score());
        assertEquals(0, theSnap.combo());
        assertEquals(BRICK_COUNT, theSnap.bricks().size());
        assertEquals(Set.copyOf(myInitial.bricks()), Set.copyOf(theSnap.bricks()), "all bricks intact");
        assertEquals(myInitial.paddle(), theSnap.paddle(), "paddle back at its starting position");
    }

    /** Each bad direction throws, leaves the state unchanged and fires no event. */
    private void assertRejectsBadDirections() {
        for (final int bad : BAD_DIRECTIONS) {
            final Snapshot before = snap();
            assertThrows(IllegalArgumentException.class, () -> myGame.advanceFrame(bad));
            assertEquals(before, snap(), "state unchanged after IllegalArgumentException");
            assertTrue(myEvents.isEmpty(), NO_EVENT);
        }
    }

    /** Presses a key in a non-PLAYING phase and checks the ball then leaves the paddle upward. */
    private void pressAndCheckLaunch() {
        final Snapshot launched = press();
        final Snapshot next = step(0);
        assertTrue(next.balls().getFirst().centerY() < launched.balls().getFirst().centerY(), "ball is launched upward");
    }

    // ---------------------------------------------------------------- playing helpers

    /**
     * Plays until {@code theGoal} holds, steering with {@code thePilot} and pressing a key
     * whenever the game is not PLAYING. Every snapshot is passed to {@code theSink}.
     */
    private Snapshot play(final Pilot thePilot, final Predicate<Snapshot> theGoal, final int theMaxFrames,
                          final Consumer<Snapshot> theSink) {
        Snapshot now = snap();
        theSink.accept(now);
        for (int i = 0; i < theMaxFrames && !theGoal.test(now); i++) {
            if (now.phase() == Phase.PLAYING) {
                now = step(thePilot.direction(now));
            } else {
                now = press();
            }
            theSink.accept(now);
        }
        assertTrue(theGoal.test(now), "goal not reached within " + theMaxFrames + " frames");
        return now;
    }

    private Snapshot play(final Pilot thePilot, final Predicate<Snapshot> theGoal) {
        return play(thePilot, theGoal, MAX_FRAMES, theSnap -> { });
    }

    private static Predicate<Snapshot> phaseIs(final Phase thePhase) {
        return theSnap -> theSnap.phase() == thePhase;
    }

    private static int broken(final Snapshot theSnap) {
        return BRICK_COUNT - theSnap.bricks().size();
    }

    /** Launches the first ball and plays one life with the paddle following the ball. */
    private List<Snapshot> trackedRally() {
        press();
        final List<Snapshot> history = new ArrayList<>();
        play(Pilot.tracker(), theSnap -> theSnap.phase() != Phase.PLAYING || broken(theSnap) >= RALLY_BRICKS,
                MAX_FRAMES, history::add);
        history.removeIf(theSnap -> theSnap.phase() != Phase.PLAYING);
        assertTrue(broken(history.getLast()) >= RALLY_BRICKS / 2, "rally broke too few bricks to test");
        return history;
    }

    /**
     * Plays from PLAYING until the next frame that breaks a brick; returns its score per brick,
     * not counting the combo bonus.
     */
    private double scorePerBrickOfNextBreak(final Pilot thePilot) {
        Snapshot before = snap();
        for (int i = 0; i < MAX_FRAMES && before.phase() == Phase.PLAYING; i++) {
            final Snapshot after = step(thePilot.direction(before));
            final int removed = before.bricks().size() - after.bricks().size();
            if (removed > 0) {
                int bonus = 0;
                for (int b = 0; b < removed; b++) {
                    bonus += 10 * Math.min(before.combo() + b, 10);
                }
                return (after.score() - before.score() - bonus) / (double) removed;
            }
            before = after;
        }
        return fail("no brick broken");
    }

    private static boolean sameLeadBall(final Snapshot from, final Snapshot to) {
        return !from.balls().isEmpty() && !to.balls().isEmpty()
                && from.balls().getFirst().id() == to.balls().getFirst().id();
    }

    private static boolean cleanSpeedSample(final Snapshot first, final Snapshot middle, final Snapshot last) {
        return sameLeadBall(first, middle) && sameLeadBall(middle, last)
                && !first.activeEffects().contains(DropType.FAST_BALL)
                && !middle.activeEffects().contains(DropType.FAST_BALL)
                && first.bricks().size() == last.bricks().size();
    }

    @Test
    void dropsCycleAndTheTenthBreakCreatesASecondBall() {
        press();
        final List<DropType> spawned = new ArrayList<>();
        final Pilot pilot = Pilot.tracker();
        boolean sawSplit = false;
        for (int frame = 0; frame < MAX_FRAMES && broken(snap()) < 15; frame++) {
            final Snapshot before = snap();
            final Snapshot after = step(pilot.direction(before));
            assertEquals(Phase.PLAYING, after.phase(), "the pilot keeps the rally alive through the first split");
            for (int count = broken(before) + 1; count <= broken(after); count++) {
                if (count % 5 == 0) {
                    spawned.add(after.drops().getLast().type());
                }
                if (count == 10) {
                    assertEquals(1, before.balls().size());
                    assertEquals(2, after.balls().size());
                    final Ball second = after.balls().getLast();
                    assertNotEquals(after.balls().getFirst().id(), second.id());
                    final Snapshot next = step(pilot.direction(after));
                    assertEquals(second.id(), next.balls().getLast().id());
                    assertNotEquals(second, next.balls().getLast(), "the split ball moves on the next frame");
                    sawSplit = true;
                }
            }
        }
        assertTrue(sawSplit);
        assertEquals(List.of(DropType.WIDE_PADDLE, DropType.FAST_PADDLE, DropType.FAST_BALL), spawned);
    }

    private static double[] delta(final Snapshot theFrom, final Snapshot theTo) {
        return new double[] {theTo.balls().getFirst().centerX() - theFrom.balls().getFirst().centerX(),
            theTo.balls().getFirst().centerY() - theFrom.balls().getFirst().centerY()};
    }

    private static double length(final double[] theVector) {
        return Math.hypot(theVector[0], theVector[1]);
    }

    private static boolean sameDirection(final double[] theA, final double[] theB) {
        return Math.abs(theA[0] / length(theA) - theB[0] / length(theB)) < EPS
                && Math.abs(theA[1] / length(theA) - theB[1] / length(theB)) < EPS;
    }

    private static boolean sameVector(final double[] theA, final double[] theB) {
        return Math.abs(theA[0] - theB[0]) < EPS && Math.abs(theA[1] - theB[1]) < EPS;
    }

    // ---------------------------------------------------------------- tests

    /** The class Javadoc's description of a new game. */
    @Nested
    class InitialState {
        /** A new game is READY with three lives and a score of 0. */
        @Test
        void startsReadyWithThreeLivesAndNoScore() {
            checkInvariants(myInitial);
            assertEquals(Phase.READY, myInitial.phase());
            assertEquals(START_LIVES, myInitial.livesRemaining());
            assertEquals(0, myInitial.score());
        }

        /** A new game has all 96 bricks, in rows 0 to 7. */
        @Test
        @DisplayName("[C3] new game has a full grid of 96 bricks in rows 0 to 7")
        void hasAll96BricksInRows0To7() {
            assertEquals(BRICK_COUNT, myInitial.bricks().size());
            final Set<Integer> rows = new HashSet<>();
            myInitial.bricks().forEach(theBrick -> rows.add(theBrick.row()));
            for (int row = 0; row < ROWS; row++) {
                assertTrue(rows.contains(row), "a brick in row " + row);
            }
        }

        /** A new game has the paddle centered and the ball resting on it. */
        @Test
        void paddleIsCenteredAndBallRestsOnIt() {
            final Paddle paddle = myInitial.paddle();
            assertEquals(WIDTH / 2.0, paddle.x() + paddle.width() / 2, EPS, "paddle centered");
            assertBallResting(myInitial);
        }
    }

    /** {@link BubbleBreakGame#snapshot()}. */
    @Nested
    class SnapshotMethod {
        /** snapshot() never returns null, and calling it changes nothing and fires no event. */
        @Test
        void isNeverNullAndDoesNotChangeTheState() {
            final Snapshot first = snap();
            assertNotNull(first);
            assertEquals(first, snap());
            assertEquals(first, snap());
            assertTrue(myEvents.isEmpty(), NO_EVENT);
        }

        /** A snapshot's brick list is immutable. */
        @Test
        void bricksCannotBeModified() {
            final List<Brick> bricks = snap().bricks();
            assertThrows(UnsupportedOperationException.class, bricks::clear);
        }

        /** A snapshot does not change when the game later changes. */
        @Test
        void earlierSnapshotDoesNotChangeWhenTheGameChanges() {
            final Snapshot early = snap();
            final String text = early.toString();
            press();
            for (int i = 0; i < PADDLE_STEP; i++) {
                step(1);
            }
            assertEquals(text, early.toString());
            assertNotEquals(early, snap());
        }
    }

    /** The {@link Snapshot} record's constructor. */
    @Nested
    class SnapshotRecord {
        /** The Snapshot constructor rejects a null brick list. */
        @Test
        void nullBricksThrows() {
            assertThrows(NullPointerException.class, () -> new Snapshot(Phase.READY, WIDTH, HEIGHT, 0,
                    START_LIVES, 0, myInitial.paddle(), myInitial.balls(), null, List.of(), Set.of()));
        }

        /** The Snapshot constructor rejects a null brick. */
        @Test
        void nullBrickElementThrows() {
            final List<Brick> withNull = Collections.singletonList(null);
            assertThrows(NullPointerException.class, () -> new Snapshot(Phase.READY, WIDTH, HEIGHT, 0,
                    START_LIVES, 0, myInitial.paddle(), myInitial.balls(), withNull, List.of(), Set.of()));
        }

        /** The Snapshot constructor rejects a null ball, drop or effect collection or element. */
        @Test
        void nullBallsDropsAndEffectsThrow() {
            final Paddle paddle = myInitial.paddle();
            final List<Brick> bricks = myInitial.bricks();
            assertThrows(NullPointerException.class, () -> new Snapshot(Phase.READY, WIDTH, HEIGHT, 0,
                    START_LIVES, 0, paddle, null, bricks, List.of(), Set.of()));
            assertThrows(NullPointerException.class, () -> new Snapshot(Phase.READY, WIDTH, HEIGHT, 0,
                    START_LIVES, 0, paddle, myInitial.balls(), bricks, null, Set.of()));
            assertThrows(NullPointerException.class, () -> new Snapshot(Phase.READY, WIDTH, HEIGHT, 0,
                    START_LIVES, 0, paddle, myInitial.balls(), bricks, List.of(), null));
            assertThrows(NullPointerException.class, () -> new Snapshot(Phase.READY, WIDTH, HEIGHT, 0,
                    START_LIVES, 0, paddle, Collections.singletonList(null), bricks, List.of(), Set.of()));
            assertThrows(NullPointerException.class, () -> new Snapshot(Phase.READY, WIDTH, HEIGHT, 0,
                    START_LIVES, 0, paddle, myInitial.balls(), bricks, Collections.singletonList(null), Set.of()));
        }

        /** The snapshot's ball, drop and effect collections are immutable. */
        @Test
        void ballsDropsAndEffectsCannotBeModified() {
            final Snapshot snapshot = snap();
            assertThrows(UnsupportedOperationException.class, () -> snapshot.balls().clear());
            assertThrows(UnsupportedOperationException.class,
                    () -> snapshot.drops().add(new Drop(DropType.WIDE_PADDLE, 0, 0, 1, 1)));
            assertThrows(UnsupportedOperationException.class,
                    () -> snapshot.activeEffects().add(DropType.FAST_BALL));
        }

        /** The Snapshot constructor copies the brick list. */
        @Test
        void copiesBricks() {
            final List<Brick> source = new ArrayList<>(myInitial.bricks());
            final Snapshot copy = new Snapshot(Phase.READY, WIDTH, HEIGHT, 0, START_LIVES, 0,
                    myInitial.paddle(), myInitial.balls(), source, List.of(), Set.of());
            source.clear();
            assertEquals(BRICK_COUNT, copy.bricks().size());
            assertThrows(UnsupportedOperationException.class, () -> copy.bricks().add(myInitial.bricks().getFirst()));
        }
    }

    /** {@link BubbleBreakGame#addPropertyChangeListener} and the event it delivers. */
    @Nested
    class Listeners {
        /** Registering a null listener throws NullPointerException. */
        @Test
        void nullListenerThrows() {
            assertThrows(NullPointerException.class, () -> myGame.addPropertyChangeListener(null));
        }

        /** Only pressAnyKey and advanceFrame fire events. */
        @Test
        void registeringAndReadingFireNoEvent() {
            myGame.addPropertyChangeListener(theEvent -> fail("registering must not fire"));
            myGame.snapshot();
            assertTrue(myEvents.isEmpty(), NO_EVENT);
        }

        /** The event is named "state" and carries the old and new snapshots. */
        @Test
        void eventIsNamedStateAndCarriesBothSnapshots() {
            final Snapshot before = snap();
            myGame.pressAnyKey();
            assertEquals(1, myEvents.size());
            final PropertyChangeEvent event = myEvents.getFirst();
            assertEquals("state", event.getPropertyName());
            assertEquals(before, event.getOldValue());
            assertInstanceOf(Snapshot.class, event.getNewValue());
            assertEquals(snap(), event.getNewValue());
            assertSame(Thread.currentThread(), myEventThreads.getFirst());
        }

        /** A listener registered twice is notified twice. */
        @Test
        void sameListenerRegisteredTwiceIsNotifiedTwice() {
            final List<PropertyChangeEvent> received = new ArrayList<>();
            final PropertyChangeListener listener = received::add;
            myGame.addPropertyChangeListener(listener);
            myGame.addPropertyChangeListener(listener);
            press();
            assertEquals(2, received.size());
        }

        /** A listener receives every change made after it registers. */
        @Test
        void laterListenerReceivesEveryLaterEvent() {
            press();
            final List<PropertyChangeEvent> received = new ArrayList<>();
            myGame.addPropertyChangeListener(received::add);
            final int frames = 20;
            for (int i = 0; i < frames; i++) {
                step(0);
            }
            assertEquals(frames, received.size(), "one event per PLAYING frame");
        }
    }

    /** advanceFrame in READY. */
    @Nested
    class ReadyFrames {
        /** In READY the paddle moves 7 pixels and the ball moves with it. */
        @Test
        @DisplayName("[C1] paddle moves left and right 7 pixels in READY")
        void paddleMoves7PixelsAndBallMovesWithIt() {
            assertEquals(myInitial.paddle().x() - PADDLE_STEP, step(-1).paddle().x(), EPS);
            assertEquals(myInitial.paddle().x(), step(1).paddle().x(), EPS);
            assertEquals(myInitial.paddle().x() + PADDLE_STEP, step(1).paddle().x(), EPS);
        }

        /** In READY a direction of 0 changes nothing and fires no event. */
        @Test
        @DisplayName("[C1] paddle does not move when direction is 0")
        void stillPaddleChangesNothing() {
            assertEquals(myInitial, step(0));
        }

        /** In READY the paddle stops at the walls and fires no event once it is there. */
        @Test
        @DisplayName("[C1] paddle stops at both walls in READY")
        void paddleStopsAtBothWallsWithoutEvents() {
            for (int i = 0; i < WIDTH / PADDLE_STEP; i++) {
                step(-1);
            }
            assertEquals(0, snap().paddle().x(), EPS);
            for (int i = 0; i < WIDTH / PADDLE_STEP; i++) {
                step(1);
            }
            assertEquals(WIDTH - PADDLE_WIDTH, snap().paddle().x(), EPS);
            assertEquals(Phase.READY, snap().phase());
        }

        /** A direction other than -1, 0 or +1 throws, changing nothing and firing no event. */
        @Test
        void badDirectionThrows() {
            assertRejectsBadDirections();
        }
    }

    /** pressAnyKey from READY, and advanceFrame in PLAYING. */
    @Nested
    class Playing {
        /** Any key in READY starts PLAYING and launches the ball. */
        @Test
        void anyKeyLaunchesTheBall() {
            pressAndCheckLaunch();
        }

        /** Any key while PLAYING has no effect and fires no event. */
        @Test
        void anyKeyWhilePlayingDoesNothing() {
            press();
            press();
            step(0);
            press();
        }

        /** While PLAYING every frame fires an event, even with a direction of 0. */
        @Test
        void eventEveryFrameEvenWhenStill() {
            press();
            for (int i = 0; i < MAX_FRAMES && snap().phase() == Phase.PLAYING; i++) {
                step(0);
            }
            assertNotEquals(Phase.PLAYING, snap().phase(), "a still paddle eventually loses the ball");
        }

        /** While PLAYING the paddle moves 7 pixels and stops at the walls. */
        @Test
        @DisplayName("[C1] paddle moves 7 pixels and stops at both walls while PLAYING")
        void paddleStopsAtBothWalls() {
            press();
            for (int i = 0; i < WIDTH / PADDLE_STEP; i++) {
                step(-1);
            }
            assertEquals(0, snap().paddle().x(), EPS);
            for (int i = 0; i < WIDTH / PADDLE_STEP; i++) {
                step(1);
            }
            assertEquals(WIDTH - PADDLE_WIDTH, snap().paddle().x(), EPS);
        }

        /** A direction other than -1, 0 or +1 throws, changing nothing and firing no event. */
        @Test
        void badDirectionThrows() {
            press();
            step(0);
            assertRejectsBadDirections();
        }

        /** Bricks the ball hits are removed and scored; the ball stays in the field. */
        @Test
        @DisplayName("[C3] bricks the ball hits disappear and are scored")
        void bricksHitAreRemovedAndScored() {
            final List<Snapshot> rally = trackedRally();
            assertTrue(rally.getLast().score() > 0);
        }

        /** The ball bounces off a brick it breaks. */
        @Test
        @DisplayName("[C2][C3] ball bounces off a brick it breaks")
        void ballBouncesOffBricks() {
            final List<Snapshot> h = trackedRally();
            int checked = 0;
            for (int i = 2; i < h.size() - 1; i++) {
                final boolean breaksAlone = h.get(i - 2).balls().size() == 1
                        && h.get(i - 1).balls().size() == 1 && h.get(i).balls().size() == 1
                        && sameLeadBall(h.get(i - 2), h.get(i + 1))
                        && h.get(i).bricks().size() < h.get(i - 1).bricks().size()
                        && h.get(i - 2).bricks().size() == h.get(i - 1).bricks().size()
                        && h.get(i).bricks().size() == h.get(i + 1).bricks().size();
                if (breaksAlone) {
                    assertFalse(sameDirection(delta(h.get(i - 2), h.get(i - 1)), delta(h.get(i), h.get(i + 1))),
                            "ball changes direction when it breaks a brick");
                    checked++;
                }
            }
            assertTrue(checked > 0);
        }

        /** Where the ball meets the paddle sets its rebound angle. */
        @Test
        @DisplayName("[C2] ball bounces off the paddle at an angle set by the hit position")
        void paddleHitPositionSetsReboundAngle() {
            final List<Snapshot> h = trackedRally();
            int mirrored = 0;
            int bounces = 0;
            for (int i = BEFORE_BOUNCE; i < h.size() - 2; i++) {
                final double[] in = delta(h.get(i - 2), h.get(i - 1));
                final double[] out = delta(h.get(i + 1), h.get(i + 2));
                final boolean clean = sameVector(delta(h.get(i - BEFORE_BOUNCE), h.get(i - 2)), in)
                        && sameVector(delta(h.get(i), h.get(i + 1)), out)
                        && h.get(i - BEFORE_BOUNCE).bricks().size() == h.get(i + 2).bricks().size();
                final Snapshot hit = h.get(i);
                final boolean nearPaddle = hit.balls().getFirst().centerY() + hit.balls().getFirst().radius()
                        >= hit.paddle().y() - 2 * length(in);
                if (clean && in[1] > 0 && out[1] < 0 && nearPaddle) {
                    bounces++;
                    if (Math.abs(in[0] / length(in) - out[0] / length(out)) < EPS) {
                        mirrored++;
                    }
                }
            }
            assertTrue(bounces > 1, "rally had too few paddle bounces");
            assertTrue(mirrored < bounces, "a plain mirror bounce ignores where the ball hit");
        }

        /** Every three bricks broken make the ball 10% faster, up to a maximum. */
        @Test
        @DisplayName("[C2] ball gets faster every three bricks broken, up to a maximum")
        void ballGets10PercentFasterEveryTwoBricksUpToAMaximum() {
            final List<Snapshot> h = trackedRally();
            final NavigableMap<Integer, Double> speeds = new TreeMap<>();
            for (int i = 2; i < h.size(); i++) {
                final double[] d1 = delta(h.get(i - 2), h.get(i - 1));
                final double[] d2 = delta(h.get(i - 1), h.get(i));
                final boolean noBreak = cleanSpeedSample(h.get(i - 2), h.get(i - 1), h.get(i));
                if (noBreak && sameVector(d1, d2)) {
                    final double speed = length(d2);
                    final Double seen = speeds.putIfAbsent(broken(h.get(i)) / BRICKS_PER_SPEEDUP, speed);
                    assertTrue(seen == null || Math.abs(seen - speed) < EPS, "speed constant between speed-ups");
                }
            }
            assertTrue(speeds.containsKey(0) && speeds.size() > 1, "too few straight frames to measure");
            boolean capped = false;
            Integer prev = speeds.firstKey();
            for (final Integer pairs : speeds.tailMap(prev, false).keySet()) {
                final double ratio = speeds.get(pairs) / speeds.get(prev);
                final double expected = Math.pow(SPEEDUP, pairs - prev);
                assertTrue(ratio >= 1 - EPS && ratio <= expected + EPS, "10% faster per three bricks");
                assertFalse(capped && ratio > 1 + EPS, "no faster once the maximum is reached");
                capped |= ratio < expected - EPS;
                prev = pairs;
            }
            assertTrue(speeds.lastEntry().getValue() > speeds.firstEntry().getValue() + EPS, "ball sped up");
        }

        /** The ball reaching the bottom edge loses a life. */
        @Test
        @DisplayName("[C4] ball passing the paddle to the bottom edge loses a life")
        void ballReachingTheBottomLosesALife() {
            press();
            final List<Snapshot> h = new ArrayList<>();
            play(Pilot.dodger(), phaseIs(Phase.LIFE_LOST), MAX_FRAMES, h::add);
            final Snapshot last = h.get(h.size() - 2);
            final double[] v = delta(h.get(h.size() - 3), last);
            assertTrue(v[1] > 0, "ball was falling");
            assertTrue(last.balls().getFirst().centerY() + v[1] + last.balls().getFirst().radius() >= HEIGHT - EPS,
                    "life lost only when the ball reaches the bottom edge");
        }
    }

    /** The LIFE_LOST phase. */
    @Nested
    class LifeLost {
        /** Launches the ball and loses it once. */
        @BeforeEach
        void loseOneLife() {
            press();
            play(Pilot.dodger(), phaseIs(Phase.LIFE_LOST));
        }

        /** Losing a life takes one life and resets the ball onto the paddle. */
        @Test
        @DisplayName("[C4] losing a life takes exactly one life and resets the ball")
        void oneLifeGoneAndBallBackOnPaddle() {
            assertEquals(START_LIVES - 1, snap().livesRemaining());
            assertBallResting(snap());
        }

        /** In LIFE_LOST the paddle moves with the ball on it and stops at the wall. */
        @Test
        @DisplayName("[C1] paddle moves and stops at the wall in LIFE_LOST")
        void paddleAndBallMoveTogetherAndStopAtWall() {
            step(0);
            for (int i = 0; i < WIDTH / PADDLE_STEP; i++) {
                step(1);
            }
            assertEquals(WIDTH - PADDLE_WIDTH, snap().paddle().x(), EPS);
            assertEquals(Phase.LIFE_LOST, snap().phase());
        }

        /** A direction other than -1, 0 or +1 throws, changing nothing and firing no event. */
        @Test
        void badDirectionThrows() {
            assertRejectsBadDirections();
        }

        /** Any key in LIFE_LOST relaunches, keeping score, bricks and lives. */
        @Test
        void anyKeyRelaunchesKeepingScoreBricksAndLives() {
            pressAndCheckLaunch();
        }
    }

    /** The GAME_OVER phase. */
    @Nested
    class GameOver {
        /** Loses every life. */
        @BeforeEach
        void loseAllLives() {
            play(Pilot.dodger(), phaseIs(Phase.GAME_OVER));
        }

        /** GAME_OVER has no lives left and no ball. */
        @Test
        @DisplayName("[C4] losing the last life leaves no lives and no ball")
        void noLivesAndNoBall() {
            assertEquals(0, snap().livesRemaining());
            assertTrue(snap().balls().isEmpty());
        }

        /** In GAME_OVER frames change nothing and fire no event. */
        @Test
        void framesChangeNothing() {
            for (final int dir : DIRECTIONS) {
                step(dir);
            }
        }

        /** A direction other than -1, 0 or +1 throws, changing nothing and firing no event. */
        @Test
        void badDirectionThrows() {
            assertRejectsBadDirections();
        }

        /** Any key starts a new game: three lives, no score, all bricks, paddle reset, ball launched. */
        @Test
        void anyKeyStartsANewGame() {
            pressAndCheckLaunch();
        }
    }

    /** Resets on a new game that the Javadoc names but a single snapshot cannot show. */
    @Nested
    class NewGameResets {
        /** A new game resets the ball speed and the score multiplier. */
        @Test
        void ballSpeedAndScoreMultiplierReset() {
            final Pilot tracker = Pilot.tracker();
            final Snapshot launched = press();
            final double startSpeed = length(delta(launched, step(0)));
            final double firstBrickScore = scorePerBrickOfNextBreak(tracker);
            play(tracker, theSnap -> broken(theSnap) >= RALLY_BRICKS / 2 || theSnap.phase() != Phase.PLAYING);
            play(Pilot.dodger(), phaseIs(Phase.GAME_OVER));

            final Snapshot relaunched = press();
            assertEquals(startSpeed, length(delta(relaunched, step(0))), EPS, "ball speed reset");
            assertEquals(firstBrickScore, scorePerBrickOfNextBreak(tracker), EPS, "multiplier reset");
        }
    }

    /** Losing the ball: the speed returns to its start and the combo ends. */
    @Nested
    class LosingTheBall {
        /** After a speed-up, losing a life puts the ball back at its starting speed. */
        @Test
        @DisplayName("[C2][C4] losing a life resets the ball to its starting speed")
        void ballSpeedResetsWhenALifeIsLost() {
            final Snapshot launched = press();
            final double startSpeed = length(delta(launched, step(0)));
            play(Pilot.tracker(), theSnap -> broken(theSnap) >= 2 * BRICKS_PER_SPEEDUP + 1);
            play(Pilot.dodger(), phaseIs(Phase.LIFE_LOST));

            final Snapshot relaunched = press();
            assertEquals(startSpeed, length(delta(relaunched, step(0))), EPS, "ball speed reset on a lost life");
        }

        /** The ball speeds up again after a reset, three bricks after it. */
        @Test
        @DisplayName("[C2] the speed-up count restarts after a lost life")
        void speedUpCountRestartsAfterALostLife() {
            press();
            play(Pilot.tracker(), theSnap -> broken(theSnap) >= BRICKS_PER_SPEEDUP - 1);
            play(Pilot.dodger(), phaseIs(Phase.LIFE_LOST));
            final int brokenBefore = broken(snap());
            press();
            final List<Snapshot> h = new ArrayList<>();
            play(Pilot.tracker(), theSnap -> theSnap.phase() != Phase.PLAYING
                    || broken(theSnap) >= brokenBefore + 2 * BRICKS_PER_SPEEDUP + 1, MAX_FRAMES, h::add);
            h.removeIf(theSnap -> theSnap.phase() != Phase.PLAYING);
            final double startSpeed = length(delta(h.get(0), h.get(1)));
            int checked = 0;
            for (int i = 2; i < h.size(); i++) {
                final double[] d1 = delta(h.get(i - 2), h.get(i - 1));
                final double[] d2 = delta(h.get(i - 1), h.get(i));
                if (cleanSpeedSample(h.get(i - 2), h.get(i - 1), h.get(i)) && sameVector(d1, d2)) {
                    final int sinceReset = broken(h.get(i)) - brokenBefore;
                    final double expected = startSpeed * Math.pow(SPEEDUP, sinceReset / BRICKS_PER_SPEEDUP);
                    assertEquals(expected, length(d2), EPS, "speed after " + sinceReset + " bricks since the reset");
                    checked++;
                }
            }
            assertTrue(sinceResetReached(h, brokenBefore), "rally broke too few bricks to test");
            assertTrue(checked > 0);
        }

        private boolean sinceResetReached(final List<Snapshot> theHistory, final int theBrokenBefore) {
            return broken(theHistory.getLast()) - theBrokenBefore >= BRICKS_PER_SPEEDUP;
        }

        /** Losing the ball ends a combo, and the next brick starts a new one. */
        @Test
        @DisplayName("combo ends when the ball is lost and starts again at one")
        void comboResetsWhenTheBallIsLost() {
            press();
            play(Pilot.tracker(), theSnap -> theSnap.combo() >= 3);
            assertTrue(snap().combo() >= 3);
            play(Pilot.dodger(), phaseIs(Phase.LIFE_LOST));
            assertEquals(0, snap().combo(), "combo reset when the ball was lost");
            press();
            assertEquals(0, snap().combo(), "relaunching does not restore the combo");
            final int brokenBefore = broken(snap());
            play(Pilot.tracker(), theSnap -> theSnap.combo() > 0);
            assertEquals(broken(snap()) - brokenBefore, snap().combo(), "a new combo counts from the next brick");
        }

        /** Losing the last life ends the combo, and a new game starts without one. */
        @Test
        @DisplayName("combo is cleared at GAME_OVER and in the new game")
        void comboClearedAtGameOverAndNewGame() {
            press();
            play(Pilot.tracker(), theSnap -> theSnap.combo() >= 2);
            play(Pilot.dodger(), phaseIs(Phase.GAME_OVER));
            assertEquals(0, snap().combo());
            assertEquals(0, press().combo());
        }

        /** A combo grows with each brick in a row and bonuses make the score exceed the plain total. */
        @Test
        @DisplayName("bricks in a row build a combo that earns bonus points")
        void comboBuildsAndEarnsBonus() {
            press();
            final Snapshot rally = play(Pilot.tracker(), theSnap -> theSnap.combo() >= 5);
            int plain = 0;
            for (int i = 0; i < broken(rally); i++) {
                plain += 5 * (10 + i / 2);
            }
            assertTrue(rally.score() > plain, "combo bonus adds to the score");
        }
    }

    /** Falling drops: catching one starts a timed effect, and losing the ball clears everything. */
    @Nested
    class DropEffects {
        /** Frames an effect lasts, which the contract gives as 300; one frame of slack either way. */
        private static final int EFFECT_FRAMES = 300;

        /** Catching each kind of drop shows its effect, which then ends after about 300 frames. */
        @Test
        @DisplayName("[S2] a caught drop's effect lasts 300 playing frames, then ends")
        void caughtDropEffectsLastThreeHundredFrames() {
            final Map<DropType, Integer> framesActive = new EnumMap<>(DropType.class);
            final Set<DropType> expired = EnumSet.noneOf(DropType.class);
            final Snapshot[] previous = new Snapshot[1];
            press();
            previous[0] = snap();
            play(Pilot.goalkeeper(), theSnap -> expired.size() == DropType.values().length, MAX_FRAMES, theSnap -> {
                for (final DropType type : DropType.values()) {
                    final boolean was = previous[0].activeEffects().contains(type);
                    final boolean is = theSnap.activeEffects().contains(type);
                    if (is) {
                        framesActive.put(type, was ? framesActive.get(type) + 1 : 1);
                    } else if (was && theSnap.phase() == Phase.PLAYING) {
                        final int frames = framesActive.get(type);
                        if (frames <= EFFECT_FRAMES + 1) {
                            assertEquals(EFFECT_FRAMES, frames, 1, type + " lasts 300 playing frames");
                            expired.add(type);
                        }
                    }
                }
                previous[0] = theSnap;
            });
            assertEquals(EnumSet.allOf(DropType.class), expired);
        }

        /** Losing the last ball clears every falling drop and active effect, and the paddle shrinks back. */
        @Test
        @DisplayName("[S2] losing a life clears drops and effects")
        void losingALifeClearsDropsAndEffects() {
            press();
            final Snapshot active = play(Pilot.goalkeeper(), theSnap -> !theSnap.activeEffects().isEmpty());
            assertEquals(Phase.PLAYING, active.phase());
            final Snapshot lost = play(Pilot.dodger(), theSnap -> theSnap.phase() != Phase.PLAYING);
            assertTrue(lost.drops().isEmpty(), "no drops after the ball is lost");
            assertTrue(lost.activeEffects().isEmpty(), "no effects after the ball is lost");
            assertEquals(PADDLE_WIDTH, lost.paddle().width(), EPS, "paddle back to normal width");
        }

        /** A new game starts the drop sequence again with the wide paddle. */
        @Test
        @DisplayName("[S2] a new game restarts the drop sequence")
        void newGameRestartsTheDropSequence() {
            press();
            play(Pilot.tracker(), theSnap -> !theSnap.drops().isEmpty());
            play(Pilot.dodger(), phaseIs(Phase.GAME_OVER));
            assertTrue(snap().drops().isEmpty());
            press();
            final Snapshot first = play(Pilot.tracker(), theSnap -> !theSnap.drops().isEmpty());
            assertEquals(DropType.WIDE_PADDLE, first.drops().getFirst().type(), "the sequence starts over");
        }
    }

    /** The WINNER phase. */
    @Nested
    class Winner {
        /** Plays until every brick is broken, tracking the ball's fastest step. */
        @BeforeEach
        void breakEveryBrick() {
            final Snapshot[] previous = new Snapshot[1];
            final double[] fastest = new double[1];
            play(Pilot.tracker(), phaseIs(Phase.WINNER), MAX_WIN_FRAMES, theSnap -> {
                if (previous[0] != null && previous[0].phase() == Phase.PLAYING
                        && theSnap.phase() == Phase.PLAYING && sameLeadBall(previous[0], theSnap)
                        && !previous[0].activeEffects().contains(DropType.FAST_BALL)) {
                    fastest[0] = Math.max(fastest[0], length(delta(previous[0], theSnap)));
                }
                previous[0] = theSnap;
            });
            myFastestStep = fastest[0];
        }

        /** The ball reaches the maximum speed over a whole game but never passes it. */
        @Test
        @DisplayName("[C2] ball speed never passes the maximum")
        void ballNeverPassesTheMaximumSpeed() {
            assertTrue(myFastestStep <= MAX_STEP + EPS, "step " + myFastestStep + " is over the maximum");
            assertTrue(myFastestStep > MAX_STEP - 0.5, "the ball reached the maximum speed");
        }

        /** WINNER has no bricks left. */
        @Test
        @DisplayName("[C5] breaking every brick reaches WINNER with no bricks left")
        void noBricksRemain() {
            assertTrue(snap().bricks().isEmpty());
            assertBallInField(snap());
        }

        /** In WINNER frames change nothing, and a bad direction still throws. */
        @Test
        void framesChangeNothingAndBadDirectionThrows() {
            for (final int dir : DIRECTIONS) {
                step(dir);
            }
            assertRejectsBadDirections();
        }

        /** Any key starts a new game: three lives, no score, all bricks, paddle reset, ball launched. */
        @Test
        void anyKeyStartsANewGame() {
            pressAndCheckLaunch();
        }
    }

    /**
     * Steers the paddle from snapshots alone. A tracker predicts where the falling ball
     * will meet the paddle and goes there, hitting it at a varying offset so rebounds
     * reach every brick. A dodger goes to the far side so the ball is lost.
     */
    private static final class Pilot {
        private static final int OFFSET_RANGE = 40;
        private final Random myRandom = new Random(305);
        private final boolean myDodge;
        private final boolean myCatchDrops;
        private Snapshot myPrevious;
        private double myPreviousDy;
        private double myOffset;

        private Pilot(final boolean theDodge, final boolean theCatchDrops) {
            myDodge = theDodge;
            myCatchDrops = theCatchDrops;
        }

        static Pilot tracker() {
            return new Pilot(false, false);
        }

        static Pilot dodger() {
            return new Pilot(true, false);
        }

        /** A tracker that also goes for the lowest falling drop whenever the ball leaves time to. */
        static Pilot goalkeeper() {
            return new Pilot(false, true);
        }

        int direction(final Snapshot theNow) {
            final Ball ball = theNow.balls().getFirst();
            final boolean moving = myPrevious != null && myPrevious.phase() == Phase.PLAYING
                    && myPrevious.balls().getFirst().id() == ball.id();
            final double dx = moving ? ball.centerX() - myPrevious.balls().getFirst().centerX() : 0;
            final double dy = moving ? ball.centerY() - myPrevious.balls().getFirst().centerY() : 0;
            if (dy > 0 && myPreviousDy <= 0) {
                myOffset = myRandom.nextInt(-OFFSET_RANGE, OFFSET_RANGE + 1);
            }
            myPrevious = theNow;
            myPreviousDy = dy;
            final double landing = dy > 0 ? landing(theNow, dx, dy) : ball.centerX();
            final double target;
            if (myDodge) {
                target = landing < WIDTH / 2.0 ? WIDTH : 0;
            } else {
                target = landing + myOffset;
            }
            final Paddle paddle = theNow.paddle();
            final double center = paddle.x() + paddle.width() / 2;
            final double goal = myCatchDrops ? dropTarget(theNow, center, landing, dy) : target;
            final double gap = goal - center;
            return Math.abs(gap) <= PADDLE_STEP / 2.0 ? 0 : (int) Math.signum(gap);
        }

        /**
         * The lowest falling drop's center if the paddle can reach it and still be back under
         * the ball in time; otherwise the ball's landing spot.
         */
        private static double dropTarget(final Snapshot theNow, final double theCenter, final double theLanding,
                                         final double theDy) {
            final var lowest = theNow.drops().stream().max(Comparator.comparingDouble(Drop::y));
            if (lowest.isEmpty()) {
                return theLanding;
            }
            final double dropX = lowest.get().x() + lowest.get().width() / 2;
            if (theDy > 0) {
                final Ball ball = theNow.balls().getFirst();
                final double framesToLand = (theNow.paddle().y() - ball.radius() - ball.centerY()) / theDy;
                final double travel = Math.abs(dropX - theCenter) + Math.abs(dropX - theLanding);
                if (framesToLand * PADDLE_STEP < travel + 5 * PADDLE_STEP) {
                    return theLanding;
                }
            }
            return dropX;
        }

        /** The ball's x where it will reach the paddle's top, reflected off the side walls. */
        private static double landing(final Snapshot theNow, final double theDx, final double theDy) {
            final Ball ball = theNow.balls().getFirst();
            final double r = ball.radius();
            final double x = ball.centerX() + theDx * (theNow.paddle().y() - r - ball.centerY()) / theDy;
            final double span = WIDTH - 2 * r;
            double u = ((x - r) % (2 * span) + 2 * span) % (2 * span);
            if (u > span) {
                u = 2 * span - u;
            }
            return r + u;
        }
    }
}
