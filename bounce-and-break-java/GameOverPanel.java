package edu.uw.tcss.view;

import edu.uw.tcss.model.BubbleBreakGame;
import edu.uw.tcss.model.BubbleBreakGame.Phase;

import java.awt.Graphics2D;

/**
 * Draws the Bubble Break field with the game-over overlay and handles restart keys.
 * Construct and use this panel on the Swing event dispatch thread.
 */
public final class GameOverPanel extends BoardPanel {

    /**
     * Creates a panel backed by the supplied game.
     *
     * @param game the game to display and restart
     */
    public GameOverPanel(final BubbleBreakGame game) {
        super(game, Phase.GAME_OVER);
    }

    @Override
    void drawOverlayContent(final Graphics2D canvas, final int centerX, final int top) {
        drawRestartContent(canvas, "GAME OVER", centerX, top);
    }
}
