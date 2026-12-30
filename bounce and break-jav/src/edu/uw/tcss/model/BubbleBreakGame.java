package edu.uw.tcss.model;

import java.beans.PropertyChangeListener;
import java.util.List;
import java.util.Set;

/**
 * The contract a view uses to run one game of Bubble Break.
 *
 * <p>The view forwards player input with {@link #pressAnyKey()} and drives time with
 * {@link #advanceFrame(int)}, typically from a Swing timer. It never reads model objects
 * directly; it reads an immutable {@link Snapshot} from {@link #snapshot()}. The model
 * tells registered listeners when the snapshot changes (Observer pattern), so the view
 * can repaint without polling. Nothing in this contract depends on Swing.
 *
 * <p>Change notification: the model fires exactly one kind of event, named
 * {@link #PROPERTY_STATE}. It is fired by {@link #pressAnyKey()} and
 * {@link #advanceFrame(int)}, and by no other method, and only when the {@link Snapshot}
 * returned by {@link #snapshot()} would differ from the one before the call. Each event
 * carries the complete snapshot after the change, so the view never needs to ask for more.
 * At most one event is fired per call.
 *
 * <p>A new game, before any method is called, is in phase {@link Phase#READY} with three
 * lives, a score of 0, all configured bricks at full durability, the paddle centered, and the
 * ball resting on the paddle. No event is fired for this initial state; the view reads it
 * with {@link #snapshot()}.
 *
 * <p>All coordinates are in field pixels, measured from the top-left corner of the
 * field, with x increasing to the right and y increasing downward.
 *
 * <p>Implementations are not required to be thread-safe. The view must call every
 * method on one thread (the Swing event dispatch thread), and listeners are notified
 * on the thread that made the call that changed the state.
 */
public interface BubbleBreakGame {

    /**
     * The property name of the one and only change notification. The event's new value is
     * the complete {@link Snapshot} after the change (never {@code null}); its old value
     * is the complete snapshot before it. The event is fired only by
     * {@link #pressAnyKey()} and {@link #advanceFrame(int)}, whenever the visible game
     * state changes; see those methods for exactly when.
     */
    String PROPERTY_STATE = "state";

    /**
     * Responds to the player pressing any key (Controls table; C4, C5).
     *
     * <p>Precondition: none.
     *
     * <p>Postconditions, by phase at the time of the call:
     * <ul>
     *   <li>{@link Phase#READY}: phase becomes {@link Phase#PLAYING} and the ball is
     *       launched from the paddle.</li>
     *   <li>{@link Phase#LIFE_LOST}: phase becomes {@link Phase#PLAYING} and the ball,
     *       which was reset onto the paddle, is launched again. Score, bricks and lives
     *       are unchanged.</li>
     *   <li>{@link Phase#GAME_OVER} or {@link Phase#WINNER}: a new game starts with
     *       three lives, a score of 0, all configured bricks at full durability, the paddle at its
     *       centered starting position, the ball speed, score multiplier and combo reset, and
     *       phase {@link Phase#PLAYING} with the ball launched from the paddle.</li>
     *   <li>{@link Phase#PLAYING}: no effect and no notification.</li>
     * </ul>
     *
     * <p>Notification: in {@link Phase#READY}, {@link Phase#LIFE_LOST}, {@link Phase#GAME_OVER}
     * and {@link Phase#WINNER} the phase always changes, so exactly one
     * {@link #PROPERTY_STATE} event is fired, carrying the snapshot after the change. In
     * {@link Phase#PLAYING} no event is fired.
     */
    void pressAnyKey();

    /**
     * Advances the game by one frame, moving the paddle in the given direction
     * (C1, C2, C3, C4, C5).
     *
     * <p>Precondition: {@code direction} is -1 (left), 0 (still) or +1 (right).
     *
     * <p>Postconditions, by phase at the time of the call:
     * <ul>
     *   <li>{@link Phase#PLAYING}: the paddle moves 7 pixels in {@code direction},
     *       stopping at the field walls (C1). The ball moves one step and bounces off
     *       the walls, the top, the paddle and bricks; where it meets the paddle sets
     *       its rebound angle (C2). Each distinct ball contact subtracts one hit from a brick.
     *       The final hit removes the brick and scores 50 points times the current
     *       multiplier (C3), which rises by 0.1 every
     *       two bricks broken in the game. Every three bricks broken since the ball last
     *       had its starting speed makes the ball 10% faster, up to a maximum speed (C2).
     *       Every brick broken extends the combo by one (see {@link Snapshot#combo()}) and
     *       scores a combo bonus of 10 points for each brick already in the combo, up to
     *       100 points. Every fifth destruction spawns a falling drop, centered on the
     *       destroyed brick, whose type follows the order of {@link DropType}, starting over
     *       only in a new game. Each drop falls 3 pixels every PLAYING frame. A drop that
     *       touches the paddle is caught: it leaves {@link Snapshot#drops()} and its effect
     *       (see {@link DropType}) is active for 300 PLAYING frames, shown in
     *       {@link Snapshot#activeEffects()}; another catch of the same kind restarts the
     *       300 frames, and different effects can be active together. A drop that reaches the
     *       bottom edge uncaught simply leaves {@link Snapshot#drops()}. Effects change the
     *       paddle width and speed and the ball speed only while they are active.
     *       Every tenth destruction splits the ball if it is the only active ball.
     *       A ball is removed at the bottom edge. When the last ball leaves,
     *       one life is lost, the combo ends, drops and effects clear, and ball speed returns to its
     *       starting speed, and phase becomes {@link Phase#LIFE_LOST}
     *       with the ball reset onto the paddle, or {@link Phase#GAME_OVER} if no lives
     *       remain (C4, C5). If the last brick breaks, phase becomes
     *       {@link Phase#WINNER} (C5).</li>
     *   <li>{@link Phase#READY} or {@link Phase#LIFE_LOST}: the paddle moves as above and
     *       the ball moves with it, resting on the paddle (C1, C2, C4). The phase does
     *       not change.</li>
     *   <li>{@link Phase#GAME_OVER} or {@link Phase#WINNER}: nothing changes, because the
     *       game has ended. The paddle does not move.</li>
     * </ul>
     *
     * <p>Notification: one {@link #PROPERTY_STATE} event is fired, carrying the snapshot
     * after the change, if and only if the visible state changed during the call:
     * <ul>
     *   <li>{@link Phase#PLAYING}: fired every frame in which the ball moves, which is
     *       every frame, even when {@code direction} is 0. This covers a paddle or ball
     *       move, a brick removed, a score change, a life lost and a change of phase to
     *       {@link Phase#LIFE_LOST}, {@link Phase#GAME_OVER} or {@link Phase#WINNER}.</li>
     *   <li>{@link Phase#READY} or {@link Phase#LIFE_LOST}: fired only when the paddle
     *       actually moves. Not fired if {@code direction} is 0 or the paddle is already
     *       at the wall it is pushed against.</li>
     *   <li>{@link Phase#GAME_OVER} or {@link Phase#WINNER}: never fired.</li>
     *   <li>Not fired when an {@link IllegalArgumentException} is thrown.</li>
     * </ul>
     *
     * @param direction -1 to move left, 0 to stay still, +1 to move right
     * @throws IllegalArgumentException if {@code direction} is not -1, 0 or +1;
     *         the state is unchanged
     */
    void advanceFrame(int direction);

    /**
     * Returns the current state for drawing (C1, C2, C3, C4, C5).
     *
     * <p>Precondition: none.
     *
     * <p>Postcondition: the result is immutable, never {@code null}, and does not change
     * when the game later changes. Calling this method does not change the state.
     *
     * @return the current snapshot of the game
     */
    Snapshot snapshot();

    /**
     * Registers a listener to be told whenever the game state changes (all Core items).
     * Each notification is a {@link java.beans.PropertyChangeEvent} named
     * {@link #PROPERTY_STATE} whose new value is the complete {@link Snapshot} after the
     * change; there are no other events. The view typically calls this once, at start-up,
     * and repaints from the event's new value.
     *
     * <p>Precondition: {@code listener} is not {@code null}.
     *
     * <p>Postcondition: {@code listener} receives every later change notification, on
     * the thread that made the change. Registering the same listener twice means it is
     * notified twice.
     *
     * @param listener the listener to notify
     * @throws NullPointerException if {@code listener} is {@code null}
     */
    void addPropertyChangeListener(PropertyChangeListener listener);

    /**
     * The screen the game is on, which tells the view what prompt or message to draw.
     */
    enum Phase {
        /**
         * Before the first game; waiting for any key to start. The paddle can move and
         * the ball rests on it and moves with it.
         */
        READY,
        /** The ball is in play. */
        PLAYING,
        /** A life was just lost; the ball rests on the paddle until any key is pressed. */
        LIFE_LOST,
        /**
         * No lives remain; the view shows "GAME OVER". The paddle no longer moves. Any key
         * starts a new game.
         */
        GAME_OVER,
        /**
         * Every brick is broken; the view shows "WINNER". The paddle no longer moves. Any
         * key starts a new game.
         */
        WINNER
    }

    /**
     * Everything the view needs to draw one frame.
     *
     * @param phase the current screen
     * @param fieldWidth the field width in pixels (800)
     * @param fieldHeight the field height in pixels (600)
     * @param score the current score, never negative
     * @param livesRemaining lives left, from 3 down to 0
     * @param combo the bricks broken in a row without losing the ball, never negative; 0 in
     *        a new game and whenever the ball is lost
     * @param paddle the paddle's bounds
     * @param balls one resting ball in READY or LIFE_LOST, one or two active balls in
     *        PLAYING, no balls in GAME_OVER, and the remaining balls in WINNER
     * @param bricks bricks with at least one hit remaining, in no guaranteed order; empty when {@code phase}
     *        is {@link Phase#WINNER}
     * @param drops the power-ups and power-downs currently falling
     * @param activeEffects the drop types whose effects are currently active
     */
    record Snapshot(Phase phase, int fieldWidth, int fieldHeight, int score, int livesRemaining,
                    int combo, Paddle paddle, List<Ball> balls, List<Brick> bricks, List<Drop> drops,
                    Set<DropType> activeEffects) {

        /**
         * Copies the collections so the snapshot stays immutable.
         *
         * @throws NullPointerException if a collection or any of its elements is {@code null}
         */
        public Snapshot {
            balls = List.copyOf(balls);
            bricks = List.copyOf(bricks);
            drops = List.copyOf(drops);
            activeEffects = Set.copyOf(activeEffects);
        }
    }

    /**
     * The paddle's bounding rectangle.
     *
     * @param x the left edge
     * @param y the top edge
     * @param width the width (100)
     * @param height the height (15)
     */
    record Paddle(double x, double y, double width, double height) { }

    /**
     * The ball, drawn as a circle.
     *
     * @param id the stable identifier for this ball across frames
     * @param centerX the x coordinate of the center
     * @param centerY the y coordinate of the center
     * @param radius the radius
     */
    record Ball(long id, double centerX, double centerY, double radius) { }

    /**
     * One brick still on the board.
     *
     * @param x the left edge
     * @param y the top edge
     * @param width the width
     * @param height the height
     * @param row the row from the top, 0 to 7, which sets the brick's color
     * @param maxHits the number of hits this brick takes to break at full durability: 2 in
     *        rows 0 and 1 (reinforced), 1 in every other row
     * @param hitsRemaining the number of hits left before it breaks, from 1 to {@code maxHits};
     *        less than {@code maxHits} means the brick is cracked
     */
    record Brick(double x, double y, double width, double height, int row,
                 int maxHits, int hitsRemaining) { }

    /**
     * Types of falling drops, in the order they spawn: the fifth brick destroyed in a game
     * releases the first type, the tenth the second, and so on, starting over after the last.
     */
    enum DropType {
        /** A power-up: the paddle is 150 pixels wide instead of 100 while active. */
        WIDE_PADDLE,
        /** A power-up: the paddle moves 1.5 times as far per frame while active. */
        FAST_PADDLE,
        /** A power-down: every ball moves at twice its current speed while active. */
        FAST_BALL
    }

    /**
     * A drop that is still falling.
     *
     * @param type the effect it gives when caught
     * @param x the left edge
     * @param y the top edge
     * @param width the width
     * @param height the height
     */
    record Drop(DropType type, double x, double y, double width, double height) { }
}
