package edu.uw.tcss.view;

import edu.uw.tcss.model.BubbleBreakGame;

/**
 * Draws the Bubble Break field and HUD during play.
 * Construct and use this panel on the Swing event dispatch thread.
 */
public final class PlayingPanel extends BoardPanel {

    /**
     * Creates a playing panel backed by the supplied game.
     *
     * @param game the game to display
     */
    public PlayingPanel(final BubbleBreakGame game) {
        super(game);
    }
}
