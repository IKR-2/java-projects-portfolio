package edu.uw.tcss.model;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import edu.uw.tcss.model.BubbleBreakGame.Brick;
import edu.uw.tcss.model.BubbleBreakGame.Phase;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/**
 * Runs the {@link BubbleBreakGame} contract tests against {@link BubbleBreakModel}.
 *
 * @author Viet Hoang
 * @author Claude Code
 * @version Sprint 2
 */
class BubbleBreakModelTest extends AbstractBubbleBreakGameTest {

    @Override
    protected BubbleBreakGame createGame() {
        return new BubbleBreakModel();
    }

    @Test
    void rejectsEmptyAndMalformedLevelFiles(@TempDir final Path directory) throws IOException {
        final Path file = directory.resolve("level.txt");
        assertThrows(IOException.class, () -> new BubbleBreakModel(file));
        final String emptyRow = "............\n";
        Files.writeString(file, emptyRow.repeat(8));
        assertThrows(IllegalArgumentException.class, () -> new BubbleBreakModel(file));
        Files.writeString(file, "X...........\n" + emptyRow.repeat(7));
        assertThrows(IllegalArgumentException.class, () -> new BubbleBreakModel(file));
        Files.writeString(file, "#.\n" + emptyRow.repeat(7));
        assertThrows(IllegalArgumentException.class, () -> new BubbleBreakModel(file));
    }

    @Test
    void damageSurvivesLifeLossAndRestartRestoresTheLoadedPattern(@TempDir final Path directory)
            throws IOException {
        final Path file = directory.resolve("level.txt");
        Files.writeString(file, "############\n" + "............\n".repeat(7));
        final BubbleBreakModel game = new BubbleBreakModel(file);
        final List<Brick> startingBricks = game.snapshot().bricks();
        assertEquals(12, startingBricks.size());
        assertTrue(startingBricks.stream().allMatch(brick -> brick.row() == 0 && brick.hitsRemaining() == 2));
        Files.delete(file);

        game.pressAnyKey();
        for (int frame = 0; frame < 300
                && game.snapshot().bricks().stream().allMatch(brick -> brick.hitsRemaining() == 2); frame++) {
            game.advanceFrame(0);
        }
        final var cracked = game.snapshot();
        assertTrue(cracked.bricks().stream().anyMatch(brick -> brick.hitsRemaining() == 1));
        assertEquals(startingBricks.size(), cracked.bricks().size());
        assertEquals(0, cracked.score());
        assertEquals(0, cracked.combo());

        missBall(game);
        assertEquals(Phase.LIFE_LOST, game.snapshot().phase());
        assertEquals(cracked.bricks(), game.snapshot().bricks());
        for (int life = 0; life < 2; life++) {
            game.pressAnyKey();
            missBall(game);
        }
        assertEquals(Phase.GAME_OVER, game.snapshot().phase());
        game.pressAnyKey();
        assertEquals(Phase.PLAYING, game.snapshot().phase());
        assertEquals(startingBricks, game.snapshot().bricks());
    }

    private static void missBall(final BubbleBreakModel game) {
        for (int frame = 0; frame < 700 && game.snapshot().phase() == Phase.PLAYING; frame++) {
            final var ball = game.snapshot().balls().getFirst();
            game.advanceFrame(ball.centerX() < 400 ? 1 : -1);
        }
    }
}
