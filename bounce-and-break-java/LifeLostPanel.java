package edu.uw.tcss.view;

import edu.uw.tcss.model.BubbleBreakGame;
import edu.uw.tcss.model.BubbleBreakGame.Phase;
import edu.uw.tcss.model.BubbleBreakGame.Snapshot;

import java.awt.Graphics2D;

/**
 * Draws the board after a life is lost and forwards the relaunch key to the game.
 * Construct and use this panel on the Swing event dispatch thread.
 */
public final class LifeLostPanel extends BoardPanel {

    /**
     * Creates a life-lost panel backed by the supplied game.
     *
     * @param game the game to display and resume
     */
    public LifeLostPanel(final BubbleBreakGame game) {
        super(game, Phase.LIFE_LOST);
    }

    @Override
    void drawOverlay(final Graphics2D canvas, final Snapshot state) {
        drawPrompt(canvas, "Press any key to launch", 350, 360);
    }
}
