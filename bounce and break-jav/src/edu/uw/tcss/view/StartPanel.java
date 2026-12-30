package edu.uw.tcss.view;

import edu.uw.tcss.model.BubbleBreakGame;
import edu.uw.tcss.model.BubbleBreakGame.Phase;

import java.awt.Font;
import java.awt.Graphics2D;

/**
 * Draws the Bubble Break start screen and forwards the start key to the game.
 * Construct and use this panel on the Swing event dispatch thread.
 */
public final class StartPanel extends BoardPanel {

    /**
     * Creates a start panel backed by the supplied game.
     *
     * @param game the game to display and start
     */
    public StartPanel(final BubbleBreakGame game) {
        super(game, Phase.READY);
    }

    @Override
    void drawOverlayContent(final Graphics2D canvas, final int centerX, final int top) {
        drawTitle(canvas, "Bubble Break", 42f, centerX, top + 61);
        canvas.setFont(getFont().deriveFont(Font.PLAIN, 15f));
        drawCentered(canvas, "Left and right arrow keys move the paddle", centerX, top + 91);
        drawPrompt(canvas, "Press any key to start", centerX, top + 108);
    }
}
