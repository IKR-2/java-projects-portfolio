package edu.uw.tcss.view;

import edu.uw.tcss.model.BubbleBreakGame;
import edu.uw.tcss.model.BubbleBreakGame.Phase;
import edu.uw.tcss.model.BubbleBreakGame.Snapshot;
import edu.uw.tcss.model.BubbleBreakModel;

import java.awt.CardLayout;
import java.awt.GraphicsEnvironment;
import java.awt.KeyboardFocusManager;
import java.awt.event.KeyEvent;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Path;
import java.util.EnumMap;
import java.util.Map;
import javax.swing.JComponent;
import javax.swing.JFrame;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.SwingUtilities;
import javax.swing.Timer;

/**
 * Launches Bubble Break: one window that shows the panel for the game's current phase and
 * drives the game at 60 frames per second.
 *
 * <p>The left and right arrow keys steer the paddle; any other key is handled by the panel
 * that is showing (start, relaunch or restart). Everything here runs on the Swing event
 * dispatch thread.
 *
 * @author Claude Code
 * @version Sprint 2
 */
public final class BubbleBreakApp {

    private static final int FRAMES_PER_SECOND = 60;
    private static final int FRAME_MILLIS = 1000 / FRAMES_PER_SECOND;

    private final CardLayout myCards = new CardLayout();
    private final JPanel myDeck = new JPanel(myCards);
    private final Map<Phase, JComponent> myPanels = new EnumMap<>(Phase.class);
    private boolean myLeftHeld;
    private boolean myRightHeld;

    private BubbleBreakApp(final BubbleBreakGame game) {
        myPanels.put(Phase.READY, new StartPanel(game));
        myPanels.put(Phase.PLAYING, new PlayingPanel(game));
        myPanels.put(Phase.LIFE_LOST, new LifeLostPanel(game));
        myPanels.put(Phase.GAME_OVER, new GameOverPanel(game));
        myPanels.put(Phase.WINNER, new WinnerPanel(game));
        myPanels.forEach((phase, panel) -> myDeck.add(panel, phase.name()));
        // Registered after the panels, so their own listeners have already run.
        game.addPropertyChangeListener(event -> {
            if (BubbleBreakGame.PROPERTY_STATE.equals(event.getPropertyName())) {
                show(((Snapshot) event.getNewValue()).phase());
            }
        });
    }

    /**
     * Starts a new game of Bubble Break in its own window.
     *
     * @param args optional path to a level file
     */
    public static void main(final String[] args) {
        final BubbleBreakModel game;
        try {
            if (args.length > 1) {
                throw new IllegalArgumentException("Expected at most one level-file path");
            }
            game = args.length == 0 ? new BubbleBreakModel() : new BubbleBreakModel(Path.of(args[0]));
        } catch (final IOException | UncheckedIOException | IllegalArgumentException
                       | IllegalStateException exception) {
            final String level = args.length == 1 ? args[0] : "default level";
            final String message = "Could not start Bubble Break (" + level + "). "
                    + exception.getMessage();
            System.err.println(message);
            if (!GraphicsEnvironment.isHeadless()) {
                SwingUtilities.invokeLater(() -> JOptionPane.showMessageDialog(
                        null, message, "Bubble Break", JOptionPane.ERROR_MESSAGE));
            }
            return;
        }
        SwingUtilities.invokeLater(() -> launch(game));
    }

    /** Builds and shows the window for {@code game}, and starts the frame timer. */
    static void launch(final BubbleBreakGame game) {
        final BubbleBreakApp app = new BubbleBreakApp(game);
        final JFrame frame = new JFrame("Bubble Break");
        frame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        frame.add(app.myDeck);
        frame.setResizable(false);
        frame.pack();
        frame.setLocationRelativeTo(null);
        app.watchArrowKeys();
        frame.setVisible(true);
        app.show(game.snapshot().phase());
        new Timer(FRAME_MILLIS, theEvent -> game.advanceFrame(app.direction())).start();
    }

    /** Shows the panel for {@code phase} and, if it takes keys, gives it the focus. */
    private void show(final Phase phase) {
        myCards.show(myDeck, phase.name());
        final JComponent panel = myPanels.get(phase);
        if (panel.isFocusable()) {
            panel.requestFocusInWindow();
        }
    }

    /**
     * Tracks the arrow keys for the whole window without consuming any event, so the
     * panels still see every key press.
     */
    private void watchArrowKeys() {
        KeyboardFocusManager.getCurrentKeyboardFocusManager().addKeyEventDispatcher(event -> {
            final boolean down = event.getID() == KeyEvent.KEY_PRESSED;
            if (down || event.getID() == KeyEvent.KEY_RELEASED) {
                if (event.getKeyCode() == KeyEvent.VK_LEFT) {
                    myLeftHeld = down;
                } else if (event.getKeyCode() == KeyEvent.VK_RIGHT) {
                    myRightHeld = down;
                }
            }
            return false;
        });
    }

    /** The paddle direction this frame: -1 left, +1 right, 0 if neither or both are held. */
    private int direction() {
        return (myRightHeld ? 1 : 0) - (myLeftHeld ? 1 : 0);
    }
}
