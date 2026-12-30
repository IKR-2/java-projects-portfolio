package edu.uw.tcss.model;

import java.beans.PropertyChangeListener;
import java.beans.PropertyChangeSupport;
import java.util.ArrayList;
import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.EnumMap;
import java.util.HashSet;
import java.util.List;
import java.util.ListIterator;
import java.util.Objects;
import java.util.Random;
import java.util.Set;

/**
 * The Bubble Break game: a paddle, up to two balls, and a configurable grid of bricks.
 *
 * <p>The ball returns to its starting speed whenever a life is lost, and every third brick
 * broken after that makes it faster, up to a maximum. The score multiplier carries over when a
 * life is lost and resets only in a new game; it is kept in tenths so the score stays an exact
 * integer. A combo counts bricks broken in a row without losing the ball: each brick after the
 * first in a combo earns a bonus, and losing the ball ends the combo.
 *
 * @author Viet Hoang
 * @author Claude Code
 * @version Sprint 2
 */
public final class BubbleBreakModel implements BubbleBreakGame {

    private static final int WIDTH = 800;
    private static final int HEIGHT = 600;
    private static final double PADDLE_WIDTH = 100;
    private static final double PADDLE_HEIGHT = 15;
    private static final double PADDLE_Y = 560;
    private static final int PADDLE_STEP = 7;

    private static final double BALL_RADIUS = 8;
    /** Ball speed in pixels per frame at the start of a game. */
    private static final double START_SPEED = 3.5;
    /** Maximum base speed before a temporary power-down. */
    private static final double MAX_SPEED = 8;
    private static final double SPEEDUP = 1.1;
    private static final double MAX_LAUNCH_ANGLE = Math.toRadians(30);
    private static final double MAX_REBOUND_ANGLE = Math.toRadians(60);

    private static final int START_LIVES = 3;
    private static final int COLUMNS = 12;
    private static final int ROWS = 8;
    private static final double BRICK_WIDTH = 60;
    private static final double BRICK_HEIGHT = 20;
    private static final double BRICK_GAP = 5;
    private static final double BRICK_TOP = 60;
    private static final double BRICK_LEFT =
            (WIDTH - COLUMNS * BRICK_WIDTH - (COLUMNS - 1) * BRICK_GAP) / 2;

    /** Bricks broken per speed-up. */
    private static final int BRICKS_PER_SPEEDUP = 3;
    /** Bricks broken per multiplier step. */
    private static final int BRICKS_PER_STEP = 2;
    /** The multiplier is 1.0 at the start, kept in tenths. */
    private static final int START_TENTHS = 10;
    /** 50 points per brick at 1.0, so 5 points per tenth of multiplier. */
    private static final int POINTS_PER_TENTH = 5;
    /** Bonus points for each brick already in the combo when another is broken. */
    private static final int COMBO_BONUS = 10;
    /** The bonus stops growing once the combo has this many bricks before the one broken. */
    private static final int COMBO_BONUS_STEPS = 10;

    private static final double WIDE_PADDLE_WIDTH = 150;
    private static final int DROP_INTERVAL = 5;
    private static final int SPLIT_INTERVAL = 10;
    private static final int EFFECT_FRAMES = 300;
    private static final double DROP_SIZE = 22;
    private static final double DROP_SPEED = 3;
    private static final double SPLIT_ANGLE = Math.toRadians(25);
    private static final int BOOSTED_SUBSTEPS = 4;
    private static final List<DropType> DROP_SEQUENCE = List.of(DropType.values());

    private final PropertyChangeSupport myListeners = new PropertyChangeSupport(this);
    private final Random myRandom = new Random();
    private final List<Brick> myLayout;
    private final List<Brick> myBricks = new ArrayList<>();
    private final List<MovingBall> myBalls = new ArrayList<>(2);
    private final List<Drop> myDrops = new ArrayList<>();
    private final EnumMap<DropType, Integer> myEffects = new EnumMap<>(DropType.class);
    private Phase myPhase;
    private int myScore;
    private int myLives;
    private int myBroken;
    private int mySpeedBricks;
    private int myCombo;
    private long myNextBallId;
    private double mySpeed;
    private double myPaddleX;

    /** Creates a game from the bundled full grid. */
    public BubbleBreakModel() {
        this(defaultLayout());
    }

    /**
     * Creates a game from a level file. Restarts reuse the validated layout.
     *
     * @param levelFile the file containing the brick pattern
     * @throws IOException if the file cannot be read
     * @throws IllegalArgumentException if the pattern is invalid
     */
    public BubbleBreakModel(final Path levelFile) throws IOException {
        this(readLayout(Files.readAllLines(levelFile)));
    }

    private BubbleBreakModel(final List<Brick> layout) {
        myLayout = layout;
        newGame();
        myPhase = Phase.READY;
    }

    private static List<Brick> defaultLayout() {
        try (InputStream input = BubbleBreakModel.class.getResourceAsStream("default-level.txt")) {
            if (input == null) {
                throw new IllegalStateException("Missing bundled default-level.txt");
            }
            try (var reader = new BufferedReader(new InputStreamReader(input, StandardCharsets.UTF_8))) {
                return readLayout(reader.lines().toList());
            }
        } catch (final IOException exception) {
            throw new UncheckedIOException("Could not load the bundled level", exception);
        }
    }

    private static List<Brick> readLayout(final List<String> lines) {
        if (lines.size() != ROWS) {
            throw new IllegalArgumentException("Expected exactly " + ROWS + " rows");
        }
        final List<Brick> layout = new ArrayList<>();
        for (int row = 0; row < ROWS; row++) {
            final String line = lines.get(row);
            if (line.length() != COLUMNS) {
                throw new IllegalArgumentException("Row " + (row + 1) + " must have " + COLUMNS + " cells");
            }
            for (int column = 0; column < COLUMNS; column++) {
                final char cell = line.charAt(column);
                if (cell == '#') {
                    final int hits = row < 2 ? 2 : 1;
                    layout.add(new Brick(BRICK_LEFT + column * (BRICK_WIDTH + BRICK_GAP),
                            BRICK_TOP + row * (BRICK_HEIGHT + BRICK_GAP),
                            BRICK_WIDTH, BRICK_HEIGHT, row, hits, hits));
                } else if (cell != '.') {
                    throw new IllegalArgumentException("Expected # or . at row " + (row + 1)
                            + ", column " + (column + 1));
                }
            }
        }
        if (layout.isEmpty()) {
            throw new IllegalArgumentException("The layout must contain at least one brick");
        }
        return List.copyOf(layout);
    }

    @Override
    public void pressAnyKey() {
        if (myPhase != Phase.PLAYING) {
            final Snapshot old = snapshot();
            if (myPhase == Phase.GAME_OVER || myPhase == Phase.WINNER) {
                newGame();
            }
            myBalls.getFirst().aim((myRandom.nextDouble() * 2 - 1) * MAX_LAUNCH_ANGLE);
            myPhase = Phase.PLAYING;
            fire(old);
        }
    }

    @Override
    public void advanceFrame(final int direction) {
        if (direction < -1 || direction > 1) {
            throw new IllegalArgumentException("Direction must be -1, 0 or +1: " + direction);
        }
        if (myPhase != Phase.GAME_OVER && myPhase != Phase.WINNER) {
            final Snapshot old = snapshot();
            final double step = PADDLE_STEP * (myEffects.containsKey(DropType.FAST_PADDLE) ? 1.5 : 1);
            myPaddleX = Math.clamp(myPaddleX + step * direction, 0, WIDTH - paddleWidth());
            if (myPhase == Phase.PLAYING) {
                playFrame();
            } else {
                myBalls.getFirst().x = myPaddleX + paddleWidth() / 2;
            }
            fire(old);
        }
    }

    @Override
    public Snapshot snapshot() {
        final List<Ball> balls = myBalls.stream()
                .map(ball -> new Ball(ball.id, ball.x, ball.y, BALL_RADIUS)).toList();
        return new Snapshot(myPhase, WIDTH, HEIGHT, myScore, myLives, myCombo,
                new Paddle(myPaddleX, PADDLE_Y, paddleWidth(), PADDLE_HEIGHT),
                balls, myBricks, myDrops, myEffects.keySet());
    }

    @Override
    public void addPropertyChangeListener(final PropertyChangeListener listener) {
        myListeners.addPropertyChangeListener(Objects.requireNonNull(listener));
    }

    private void fire(final Snapshot old) {
        myListeners.firePropertyChange(PROPERTY_STATE, old, snapshot());
    }

    private void newGame() {
        myLives = START_LIVES;
        myScore = 0;
        myBroken = 0;
        myCombo = 0;
        resetSpeed();
        clearDrops();
        myPaddleX = (WIDTH - PADDLE_WIDTH) / 2;
        restBallOnPaddle();
        myBricks.clear();
        myBricks.addAll(myLayout);
    }

    private void resetSpeed() {
        mySpeed = START_SPEED;
        mySpeedBricks = 0;
    }

    private void restBallOnPaddle() {
        myBalls.clear();
        myBalls.add(new MovingBall(myNextBallId++, myPaddleX + paddleWidth() / 2,
                PADDLE_Y - BALL_RADIUS));
    }

    private double paddleWidth() {
        return myEffects.containsKey(DropType.WIDE_PADDLE) ? WIDE_PADDLE_WIDTH : PADDLE_WIDTH;
    }

    private void clearDrops() {
        myDrops.clear();
        myEffects.clear();
    }

    private void playFrame() {
        final boolean boosted = myEffects.containsKey(DropType.FAST_BALL);
        final int substeps = boosted ? BOOSTED_SUBSTEPS : 1;
        final double speedFactor = (boosted ? 2.0 : 1.0) / substeps;
        final int fallingAtStart = myDrops.size();
        // Visit the balls that started the frame, so a split starts moving next frame.
        final List<MovingBall> moving = new ArrayList<>(myBalls);
        for (int step = 0; step < substeps; step++) {
            final var balls = moving.iterator();
            while (balls.hasNext()) {
                final MovingBall ball = balls.next();
                moveBall(ball, mySpeed * speedFactor);
                if (ball.y + BALL_RADIUS >= HEIGHT) {
                    myBalls.remove(ball);
                    balls.remove();
                }
            }
        }

        final double collisionWidth = paddleWidth();
        myEffects.replaceAll((type, frames) -> frames - 1);
        myEffects.values().removeIf(frames -> frames == 0);
        moveDrops(fallingAtStart, collisionWidth);
        myPaddleX = Math.min(myPaddleX, WIDTH - paddleWidth());
        if (myBricks.isEmpty()) {
            myPhase = Phase.WINNER;
        } else if (myBalls.isEmpty()) {
            myLives--;
            myCombo = 0;
            resetSpeed();
            clearDrops();
            myPhase = myLives == 0 ? Phase.GAME_OVER : Phase.LIFE_LOST;
            if (myPhase == Phase.LIFE_LOST) {
                restBallOnPaddle();
            }
        }
    }

    private void moveBall(final MovingBall ball, final double distance) {
        final double previousX = ball.x;
        final double previousY = ball.y;
        ball.x += ball.dx * distance;
        ball.y += ball.dy * distance;
        bounceOffWalls(ball);
        bounceOffPaddle(ball, previousY);
        hitBricks(ball, previousX, previousY);
    }

    private void bounceOffWalls(final MovingBall ball) {
        if (ball.x <= BALL_RADIUS) {
            ball.x = BALL_RADIUS;
            ball.dx = Math.abs(ball.dx);
        } else if (ball.x >= WIDTH - BALL_RADIUS) {
            ball.x = WIDTH - BALL_RADIUS;
            ball.dx = -Math.abs(ball.dx);
        }
        if (ball.y <= BALL_RADIUS) {
            ball.y = BALL_RADIUS;
            ball.dy = Math.abs(ball.dy);
        }
    }

    private void bounceOffPaddle(final MovingBall ball, final double previousY) {
        final boolean crossedTop = previousY + BALL_RADIUS <= PADDLE_Y && ball.y + BALL_RADIUS >= PADDLE_Y;
        final double width = paddleWidth();
        final boolean overPaddle = ball.x >= myPaddleX - BALL_RADIUS
                && ball.x <= myPaddleX + width + BALL_RADIUS;
        if (ball.dy > 0 && crossedTop && overPaddle) {
            final double halfWidth = width / 2;
            final double offset = Math.clamp((ball.x - myPaddleX - halfWidth) / halfWidth, -1, 1);
            ball.y = PADDLE_Y - BALL_RADIUS;
            ball.aim(offset * MAX_REBOUND_ANGLE);
        }
    }

    private void hitBricks(final MovingBall ball, final double previousX, final double previousY) {
        boolean flipX = false;
        boolean flipY = false;
        boolean split = false;
        final Set<Integer> contacts = new HashSet<>();
        final ListIterator<Brick> bricks = myBricks.listIterator();
        while (bricks.hasNext()) {
            final Brick brick = bricks.next();
            if (!touches(ball, brick)) {
                continue;
            }
            final int column = (int) ((brick.x() - BRICK_LEFT) / (BRICK_WIDTH + BRICK_GAP));
            final int cell = brick.row() * COLUMNS + column;
            if (ball.contacts.contains(cell)) {
                contacts.add(cell);
                continue;
            }
            if (brick.hitsRemaining() > 1) {
                bricks.set(new Brick(brick.x(), brick.y(), brick.width(), brick.height(),
                        brick.row(), brick.maxHits(), brick.hitsRemaining() - 1));
                contacts.add(cell);
            } else {
                bricks.remove();
                scoreBrick(brick);
                split |= myBroken % SPLIT_INTERVAL == 0 && myBalls.size() == 1;
            }
            final boolean level = previousY >= brick.y() && previousY <= brick.y() + brick.height();
            final boolean withinWidth = previousX >= brick.x() && previousX <= brick.x() + brick.width();
            flipX |= level && !withinWidth;
            flipY |= !level || withinWidth;
        }
        ball.contacts = contacts;
        if (flipX) {
            ball.dx = -ball.dx;
        }
        if (flipY) {
            ball.dy = -ball.dy;
        }
        if (split) {
            splitBall(ball);
        }
    }

    private boolean touches(final MovingBall ball, final Brick brick) {
        final double nearestX = Math.clamp(ball.x, brick.x(), brick.x() + brick.width());
        final double nearestY = Math.clamp(ball.y, brick.y(), brick.y() + brick.height());
        return Math.hypot(ball.x - nearestX, ball.y - nearestY) <= BALL_RADIUS;
    }

    private void splitBall(final MovingBall ball) {
        final MovingBall second = new MovingBall(myNextBallId++, ball.x, ball.y);
        final double angle = Math.atan2(ball.dx, -ball.dy);
        second.aim(angle + (ball.dx >= 0 ? -SPLIT_ANGLE : SPLIT_ANGLE));
        second.contacts = ball.contacts;
        myBalls.add(second);
    }

    private void scoreBrick(final Brick brick) {
        final int bonusSteps = Math.min(myCombo, COMBO_BONUS_STEPS);
        myScore += POINTS_PER_TENTH * (START_TENTHS + myBroken / BRICKS_PER_STEP) + COMBO_BONUS * bonusSteps;
        myBroken++;
        myCombo++;
        mySpeedBricks++;
        if (mySpeedBricks % BRICKS_PER_SPEEDUP == 0) {
            mySpeed = Math.min(MAX_SPEED, mySpeed * SPEEDUP);
        }
        if (myBroken % DROP_INTERVAL == 0) {
            final int index = (myBroken / DROP_INTERVAL - 1) % DROP_SEQUENCE.size();
            myDrops.add(new Drop(DROP_SEQUENCE.get(index), brick.x() + (brick.width() - DROP_SIZE) / 2,
                    brick.y() + (brick.height() - DROP_SIZE) / 2, DROP_SIZE, DROP_SIZE));
        }
    }

    private void moveDrops(final int fallingAtStart, final double collisionWidth) {
        final ListIterator<Drop> drops = myDrops.listIterator();
        for (int processed = 0; processed < fallingAtStart; processed++) {
            final Drop drop = drops.next();
            final double y = drop.y() + DROP_SPEED;
            if (y + drop.height() >= PADDLE_Y && y <= PADDLE_Y + PADDLE_HEIGHT
                    && drop.x() + drop.width() >= myPaddleX && drop.x() <= myPaddleX + collisionWidth) {
                myEffects.put(drop.type(), EFFECT_FRAMES);
                drops.remove();
            } else if (y >= HEIGHT) {
                drops.remove();
            } else {
                drops.set(new Drop(drop.type(), drop.x(), y, drop.width(), drop.height()));
            }
        }
    }

    /** The model's private position, unit heading, and brick contacts for one ball. */
    private static final class MovingBall {
        private final long id;
        private double x;
        private double y;
        private double dx;
        private double dy;
        private Set<Integer> contacts = Set.of();

        MovingBall(final long id, final double x, final double y) {
            this.id = id;
            this.x = x;
            this.y = y;
        }

        void aim(final double angle) {
            dx = Math.sin(angle);
            dy = -Math.cos(angle);
        }
    }
}
