package edu.uw.tcss.view;

import edu.uw.tcss.model.BubbleBreakGame;
import edu.uw.tcss.model.BubbleBreakGame.Phase;
import edu.uw.tcss.model.BubbleBreakGame.Snapshot;

import java.awt.AWTEvent;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.GradientPaint;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.event.KeyEvent;
import java.awt.geom.Ellipse2D;
import java.awt.geom.RoundRectangle2D;
import java.text.NumberFormat;
import java.util.Locale;
import java.util.Objects;
import javax.swing.JPanel;
import javax.swing.Timer;

class BoardPanel extends JPanel {

    private static final Color FOAM = new Color(0xE6FCFF);
    private static final Color AQUA = new Color(0x5BEBFF);
    private static final Color COMBO = new Color(0xFF8A5C);
    private static final Color PANEL_FILL = new Color(3, 24, 58, 190);
    private static final int LIFE_SLOTS = 3;
    private static final int ANIMATION_MILLIS = 16;
    private static final BasicStroke OUTLINE = new BasicStroke(2);
    private static final BasicStroke DASHED = new BasicStroke(
            2, BasicStroke.CAP_BUTT, BasicStroke.JOIN_ROUND, 10, new float[] {4, 3}, 0);

    private final BubbleBreakGame myGame;
    private final Phase myOverlayPhase;
    private final OceanScene myScene;
    private final NumberFormat myScoreFormat = NumberFormat.getIntegerInstance(Locale.US);

    BoardPanel(final BubbleBreakGame game) {
        this(game, null);
    }

    BoardPanel(final BubbleBreakGame game, final Phase overlayPhase) {
        myGame = Objects.requireNonNull(game);
        myOverlayPhase = overlayPhase;
        myScene = OceanScene.of(myGame);
        if (myOverlayPhase != null) {
            setFocusable(true);
            setFocusTraversalKeysEnabled(false);
            enableEvents(AWTEvent.KEY_EVENT_MASK);
        }
        myGame.addPropertyChangeListener(event -> {
            if (BubbleBreakGame.PROPERTY_STATE.equals(event.getPropertyName())) {
                if (((Snapshot) event.getNewValue()).phase() == myOverlayPhase) {
                    requestFocusInWindow();
                }
                repaint();
            }
        });
        // Lets break bubbles finish floating up when the game stops (for example on the last brick).
        new Timer(ANIMATION_MILLIS, theEvent -> {
            if (isShowing() && myScene.hasBubbles()) {
                repaint();
            }
        }).start();
    }

    @Override
    public Dimension getPreferredSize() {
        final Snapshot state = myGame.snapshot();
        return new Dimension(state.fieldWidth(), state.fieldHeight());
    }

    @Override
    protected void processKeyEvent(final KeyEvent event) {
        if (event.getID() == KeyEvent.KEY_PRESSED && myGame.snapshot().phase() == myOverlayPhase) {
            myGame.pressAnyKey();
            event.consume();
        } else {
            super.processKeyEvent(event);
        }
    }

    @Override
    protected void paintComponent(final Graphics graphics) {
        super.paintComponent(graphics);
        final Snapshot state = myGame.snapshot();
        final Graphics2D canvas = (Graphics2D) graphics.create();
        try {
            canvas.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            canvas.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
            canvas.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);
            final double scale = Math.min((double) getWidth() / state.fieldWidth(),
                    (double) getHeight() / state.fieldHeight());
            canvas.translate((getWidth() - state.fieldWidth() * scale) / 2,
                    (getHeight() - state.fieldHeight() * scale) / 2);
            canvas.scale(scale, scale);
            canvas.clipRect(0, 0, state.fieldWidth(), state.fieldHeight());
            myScene.advance();
            drawField(canvas, state);
            drawHud(canvas, state);
            if (state.phase() == myOverlayPhase) {
                drawOverlay(canvas, state);
            }
        } finally {
            canvas.dispose();
        }
    }

    private void drawField(final Graphics2D canvas, final Snapshot state) {
        final int width = state.fieldWidth();
        final int height = state.fieldHeight();
        OceanArt.drawBackdrop(canvas, width, height);

        if (state.phase() == Phase.WINNER && state.bricks().isEmpty()) {
            canvas.setColor(new Color(255, 255, 255, 110));
            canvas.setStroke(DASHED);
            canvas.draw(new RoundRectangle2D.Double(30, 70, width - 60, 188, 12, 12));
        }

        for (final var brick : state.bricks()) {
            OceanArt.drawBrick(canvas, new RoundRectangle2D.Double(brick.x(), brick.y(),
                    brick.width(), brick.height(), 10, 10), brick);
        }

        final var paddle = state.paddle();
        OceanArt.drawPaddle(canvas, new RoundRectangle2D.Double(paddle.x(), paddle.y(),
                paddle.width(), paddle.height(), 8, 8));

        for (final var drop : state.drops()) {
            OceanArt.drawDrop(canvas, drop);
        }
        for (final var ball : state.balls()) {
            OceanArt.drawBall(canvas, ball.centerX(), ball.centerY(), ball.radius(),
                    myScene.trail(ball.id()), myScene.time());
        }
        OceanArt.drawBubbles(canvas, myScene.bubbles());
    }

    private void drawHud(final Graphics2D canvas, final Snapshot state) {
        drawGlassPanel(canvas, new RoundRectangle2D.Double(20, 12, 200, 34, 34, 34));
        canvas.setFont(getFont().deriveFont(Font.BOLD, 11f));
        canvas.setColor(AQUA);
        canvas.drawString("SCORE", 38, 33);
        canvas.setFont(getFont().deriveFont(Font.BOLD, 20f));
        drawShadowed(canvas, myScoreFormat.format(state.score()), 92, 36, FOAM);

        final double panelWidth = 40 + LIFE_SLOTS * 24 + 44;
        final var lives = new RoundRectangle2D.Double(state.fieldWidth() - 20 - panelWidth, 12,
                panelWidth, 34, 34, 34);
        drawGlassPanel(canvas, lives);
        canvas.setFont(getFont().deriveFont(Font.BOLD, 11f));
        canvas.setColor(AQUA);
        canvas.drawString("LIVES", (float) lives.x + 18, 33);
        final double indicatorsX = lives.x + 76;
        for (int slot = 0; slot < LIFE_SLOTS; slot++) {
            final double centerX = indicatorsX + 24 * slot + 8;
            if (slot < state.livesRemaining()) {
                OceanArt.drawGlassBubble(canvas, centerX, 29, 8, new Color(0x1CB0FF), 255);
            } else {
                canvas.setColor(new Color(255, 255, 255, 110));
                canvas.setStroke(DASHED);
                canvas.draw(new Ellipse2D.Double(centerX - 8, 21, 16, 16));
            }
        }

        if (state.combo() >= 2) {
            final String text = "Combo x" + state.combo();
            canvas.setFont(getFont().deriveFont(Font.BOLD, 18f));
            final int textWidth = canvas.getFontMetrics().stringWidth(text);
            final var pill = new RoundRectangle2D.Double(state.fieldWidth() / 2.0 - textWidth / 2.0 - 18, 12,
                    textWidth + 36, 34, 34, 34);
            drawGlassPanel(canvas, pill);
            drawShadowed(canvas, text, (int) (pill.x + 18), 36, COMBO);
        }
    }

    private static void drawGlassPanel(final Graphics2D canvas, final RoundRectangle2D shape) {
        canvas.setColor(PANEL_FILL);
        canvas.fill(shape);
        canvas.setPaint(new GradientPaint(0, (float) shape.getY(), new Color(255, 255, 255, 55),
                0, (float) (shape.getY() + shape.getHeight() / 2), new Color(255, 255, 255, 0)));
        canvas.fill(shape);
        canvas.setStroke(OUTLINE);
        canvas.setColor(new Color(91, 235, 255, 170));
        canvas.draw(shape);
    }

    private static void drawShadowed(final Graphics2D canvas, final String text, final int x,
                                     final int baseline, final Color color) {
        canvas.setColor(new Color(0, 10, 30, 170));
        canvas.drawString(text, x + 1, baseline + 2);
        canvas.setColor(color);
        canvas.drawString(text, x, baseline);
    }

    void drawOverlay(final Graphics2D canvas, final Snapshot state) {
        final int centerX = state.fieldWidth() / 2;
        final int top = state.fieldHeight() / 2 + 5;
        final var overlay = new RoundRectangle2D.Double(centerX - 210, top, 420, 180, 28, 28);
        for (int glow = 3; glow >= 1; glow--) {
            canvas.setColor(new Color(91, 235, 255, 22));
            canvas.setStroke(new BasicStroke(2 + glow * 4f));
            canvas.draw(overlay);
        }
        canvas.setPaint(new GradientPaint(0, top, new Color(8, 70, 120, 238),
                0, top + 180, new Color(3, 22, 66, 242)));
        canvas.fill(overlay);
        canvas.setPaint(new GradientPaint(0, top, new Color(255, 255, 255, 60),
                0, top + 70, new Color(255, 255, 255, 0)));
        canvas.fill(overlay);
        canvas.setStroke(OUTLINE);
        canvas.setColor(AQUA);
        canvas.draw(overlay);
        canvas.setColor(FOAM);
        drawOverlayContent(canvas, centerX, top);
    }

    void drawOverlayContent(final Graphics2D canvas, final int centerX, final int top) {
        // Panels with an overlay supply its content.
    }

    final void drawRestartContent(final Graphics2D canvas, final String title, final int centerX, final int top) {
        drawTitle(canvas, title, 44f, centerX, top + 75);
        drawPrompt(canvas, "Press any key to restart", centerX, top + 91);
    }

    /** Draws a large title in glowing aqua lettering with a soft shadow. */
    final void drawTitle(final Graphics2D canvas, final String text, final float size, final int centerX,
                         final int baseline) {
        canvas.setFont(getFont().deriveFont(Font.BOLD, size));
        final int left = centerX - canvas.getFontMetrics().stringWidth(text) / 2;
        canvas.setColor(new Color(0, 10, 30, 170));
        canvas.drawString(text, left + 2, baseline + 3);
        canvas.setColor(new Color(91, 235, 255, 30));
        for (int spread = 3; spread >= 1; spread--) {
            for (int dx = -spread; dx <= spread; dx += spread) {
                for (int dy = -spread; dy <= spread; dy += spread) {
                    canvas.drawString(text, left + dx, baseline + dy);
                }
            }
        }
        canvas.setPaint(new GradientPaint(0, baseline - size * 0.75f, Color.WHITE,
                0, baseline, new Color(0x6FE3FF)));
        canvas.drawString(text, left, baseline);
        canvas.setColor(FOAM);
    }

    final void drawPrompt(final Graphics2D canvas, final String text, final int centerX, final int top) {
        canvas.setFont(getFont().deriveFont(Font.BOLD, 14f));
        final int width = Math.max(220, canvas.getFontMetrics().stringWidth(text) + 36);
        final var prompt = new RoundRectangle2D.Double(centerX - width / 2.0, top, width, 44, 22, 22);
        canvas.setPaint(new GradientPaint(0, top, new Color(0x1FB5D6), 0, top + 44, new Color(0x0A5C9A)));
        canvas.fill(prompt);
        canvas.setPaint(new GradientPaint(0, top, new Color(255, 255, 255, 110),
                0, top + 22, new Color(255, 255, 255, 0)));
        canvas.fill(prompt);
        canvas.setStroke(OUTLINE);
        canvas.setColor(FOAM);
        canvas.draw(prompt);
        drawCentered(canvas, text, centerX, top + 27);
    }

    static void drawCentered(final Graphics2D canvas, final String text, final int centerX,
                                     final int baseline) {
        canvas.drawString(text, centerX - canvas.getFontMetrics().stringWidth(text) / 2, baseline);
    }
}
