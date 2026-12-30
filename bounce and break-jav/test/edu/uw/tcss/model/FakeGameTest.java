package edu.uw.tcss.model;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import edu.uw.tcss.model.BubbleBreakGame.Ball;
import edu.uw.tcss.model.BubbleBreakGame.Brick;
import edu.uw.tcss.model.BubbleBreakGame.DropType;
import edu.uw.tcss.model.BubbleBreakGame.Phase;
import edu.uw.tcss.model.BubbleBreakGame.Snapshot;
import java.beans.PropertyChangeEvent;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * Checks that {@link FakeGame}, the static model used to preview the wireframes, shows an
 * example of every Stretch feature the interface carries.
 *
 * @author Claude Code
 * @version Sprint 2
 */
class FakeGameTest {

    private static final int FULL_GRID = 96;

    private FakeGame myGame;
    private final List<PropertyChangeEvent> myEvents = new ArrayList<>();

    @BeforeEach
    void setUp() {
        myGame = new FakeGame();
        myGame.addPropertyChangeListener(myEvents::add);
    }

    private Snapshot show(final Phase thePhase) {
        myGame.showPhase(thePhase);
        return myGame.snapshot();
    }

    @Test
    @DisplayName("[S3] the ready snapshot shows a sparse layout, not the full grid")
    void readyLayoutIsSparse() {
        final Snapshot ready = myGame.snapshot();
        assertEquals(Phase.READY, ready.phase());
        assertTrue(!ready.bricks().isEmpty() && ready.bricks().size() < FULL_GRID);
    }

    @Test
    @DisplayName("[S1] the board shows reinforced bricks, a cracked brick and ordinary bricks")
    void showsReinforcedCrackedAndOrdinaryBricks() {
        final List<Brick> bricks = show(Phase.PLAYING).bricks();
        assertTrue(bricks.stream().anyMatch(brick -> brick.maxHits() == 2 && brick.hitsRemaining() == 2),
                "a reinforced brick");
        assertTrue(bricks.stream().anyMatch(brick -> brick.maxHits() == 2 && brick.hitsRemaining() == 1),
                "a cracked brick");
        assertTrue(bricks.stream().anyMatch(brick -> brick.maxHits() == 1), "an ordinary brick");
        for (final Brick brick : bricks) {
            assertTrue(brick.hitsRemaining() >= 1 && brick.hitsRemaining() <= brick.maxHits());
        }
    }

    @Test
    @DisplayName("[S2] the playing board shows a power-up, a power-down and a widened paddle")
    void showsDropsAndAWidenedPaddle() {
        final Snapshot playing = show(Phase.PLAYING);
        final List<DropType> types = playing.drops().stream().map(BubbleBreakGame.Drop::type).toList();
        assertTrue(types.contains(DropType.FAST_BALL), "the red power-down");
        assertTrue(types.contains(DropType.WIDE_PADDLE) || types.contains(DropType.FAST_PADDLE),
                "a green power-up");
        assertTrue(playing.activeEffects().contains(DropType.WIDE_PADDLE));
        assertEquals(150, playing.paddle().width());
        assertEquals(100, show(Phase.READY).paddle().width());
    }

    @Test
    @DisplayName("[S4] the playing board shows two balls with different IDs")
    void showsTwoBalls() {
        final List<Ball> balls = show(Phase.PLAYING).balls();
        assertEquals(2, balls.size());
        assertNotEquals(balls.get(0).id(), balls.get(1).id());
    }

    @Test
    void ballsMatchTheContractInEveryPhase() {
        assertEquals(1, show(Phase.READY).balls().size());
        assertEquals(1, show(Phase.LIFE_LOST).balls().size());
        assertTrue(show(Phase.GAME_OVER).balls().isEmpty());
        final Snapshot winner = show(Phase.WINNER);
        assertTrue(winner.bricks().isEmpty());
        assertTrue(winner.balls().size() <= 2);
    }

    @Test
    void snapshotsHaveNoDropsOrEffectsWhenTheBallIsNotInPlay() {
        for (final Phase phase : List.of(Phase.READY, Phase.LIFE_LOST, Phase.GAME_OVER)) {
            final Snapshot snapshot = show(phase);
            assertTrue(snapshot.drops().isEmpty(), phase + " has no drops");
            assertTrue(snapshot.activeEffects().isEmpty(), phase + " has no effects");
        }
    }

    @Test
    void pressAnyKeyLeavesNonPlayingPhasesAndFiresOneEvent() {
        myGame.pressAnyKey();
        assertEquals(Phase.PLAYING, myGame.snapshot().phase());
        assertEquals(1, myEvents.size());
        myGame.pressAnyKey();
        assertEquals(1, myEvents.size(), "no event while PLAYING");
    }

    @Test
    void advanceFrameRejectsBadDirectionsAndFiresNothing() {
        assertThrows(IllegalArgumentException.class, () -> myGame.advanceFrame(2));
        assertThrows(IllegalArgumentException.class, () -> myGame.advanceFrame(-2));
        myGame.advanceFrame(1);
        assertTrue(myEvents.isEmpty());
    }
}
