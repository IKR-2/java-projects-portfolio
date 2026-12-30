package edu.uw.tcss.view;

import edu.uw.tcss.model.BubbleBreakGame;
import edu.uw.tcss.model.BubbleBreakGame.Phase;

import java.awt.Graphics2D;

/**
 * Draws the cleared board and winner overlay and forwards the restart key to the game.
 * Construct and use this panel on the Swing event dispatch thread.
 */
public final class WinnerPanel extends BoardPanel {

    /**
     * Creates a winner panel backed by the supplied game.
     *
     * @param game the game to display and restart
     */
    public WinnerPanel(final BubbleBreakGame game) {
        super(game, Phase.WINNER);
    }

    @Override
    void drawOverlayContent(final Graphics2D canvas, final int centerX, final int top) {
        drawRestartContent(canvas, "WINNER", centerX, top);
    }
}
