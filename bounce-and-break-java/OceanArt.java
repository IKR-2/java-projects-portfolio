package edu.uw.tcss.view;

import edu.uw.tcss.model.BubbleBreakGame.Brick;
import edu.uw.tcss.model.BubbleBreakGame.Drop;
import edu.uw.tcss.model.BubbleBreakGame.DropType;

import edu.uw.tcss.view.OceanScene.Bubble;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.GradientPaint;
import java.awt.LinearGradientPaint;
import java.awt.RadialGradientPaint;
import java.awt.RenderingHints;
import java.awt.Shape;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Line2D;
import java.awt.geom.Path2D;
import java.awt.geom.Point2D;
import java.awt.geom.RoundRectangle2D;
import java.awt.image.BufferedImage;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;

/** Java 2D painting for the underwater look: backdrop, bricks, paddle, ball and bubbles. */
final class OceanArt {

    /** Brick colors by row pair (the game has eight rows, two per color). */
    private static final List<Color> BRICK_COLORS = List.of(
            new Color(0xFF5F86), new Color(0xA46BFF), new Color(0x3F7BFF), new Color(0xFFC83A));
    private static final Color FOAM = new Color(0xDFFBFF);
    private static final int AMBIENT_COUNT = 22;
    private static final double[][] AMBIENT = ambientBubbles();
    private static final int SPRITE_MARGIN = 4;
    private static final Map<String, BufferedImage> BRICK_SPRITES = new HashMap<>();
    private static BufferedImage ourBackdrop;

    private OceanArt() {
    }

    /** The color of bricks in {@code row}. */
    static Color brickColor(final int row) {
        return BRICK_COLORS.get(row / 2);
    }

    static Color mix(final Color from, final Color to, final double amount) {
        return new Color(
                (int) Math.round(from.getRed() + (to.getRed() - from.getRed()) * amount),
                (int) Math.round(from.getGreen() + (to.getGreen() - from.getGreen()) * amount),
                (int) Math.round(from.getBlue() + (to.getBlue() - from.getBlue()) * amount));
    }

    static Color alpha(final Color color, final int alpha) {
        return new Color(color.getRed(), color.getGreen(), color.getBlue(), alpha);
    }

    // ---- backdrop ----------------------------------------------------------------------

    /**
     * Draws the backdrop. It is painted once into an image and reused, so it costs one image copy
     * per frame instead of hundreds of gradient fills.
     */
    static void drawBackdrop(final Graphics2D canvas, final int width, final int height) {
        if (ourBackdrop == null || ourBackdrop.getWidth() != width || ourBackdrop.getHeight() != height) {
            ourBackdrop = new BufferedImage(width, height, BufferedImage.TYPE_INT_RGB);
            final Graphics2D painter = ourBackdrop.createGraphics();
            try {
                painter.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                paintBackdrop(painter, width, height, 0);
            } finally {
                painter.dispose();
            }
        }
        canvas.drawImage(ourBackdrop, 0, 0, null);
    }

    private static void paintBackdrop(final Graphics2D canvas, final int width, final int height,
                                      final double time) {
        canvas.setPaint(new LinearGradientPaint(0, 0, 0, height, new float[] {0f, 0.45f, 1f},
                new Color[] {new Color(0x12B0BC), new Color(0x0A5D94), new Color(0x041745)}));
        canvas.fillRect(0, 0, width, height);
        drawRays(canvas, width, height, time);
        drawAmbientBubbles(canvas, height, time);
        drawSeabed(canvas, width, height, time);
    }

    private static void drawRays(final Graphics2D canvas, final int width, final int height, final double time) {
        final double length = height * 0.85;
        for (int i = 0; i < 6; i++) {
            final double left = 20 + i * 150 + Math.sin(time * 0.3 + i * 1.3) * 28;
            final double slant = 110;
            final int strength = (int) (58 + 30 * Math.sin(time * 0.8 + i * 1.7));
            final Path2D ray = new Path2D.Double();
            ray.moveTo(left, 0);
            ray.lineTo(left + 46, 0);
            ray.lineTo(left + slant + 150, length);
            ray.lineTo(left + slant, length);
            ray.closePath();
            canvas.setPaint(new GradientPaint((float) left, 0, new Color(210, 255, 255, strength),
                    (float) (left + slant), (float) length, new Color(210, 255, 255, 0)));
            canvas.fill(ray);
        }
    }

    private static double[][] ambientBubbles() {
        final Random random = new Random(7);
        final double[][] bubbles = new double[AMBIENT_COUNT][];
        for (int i = 0; i < AMBIENT_COUNT; i++) {
            // x, radius, speed, phase
            bubbles[i] = new double[] {random.nextDouble() * 800, 2 + random.nextDouble() * 5,
                14 + random.nextDouble() * 26, random.nextDouble()};
        }
        return bubbles;
    }

    private static void drawAmbientBubbles(final Graphics2D canvas, final int height, final double time) {
        canvas.setStroke(new BasicStroke(1f));
        final double travel = height + 30;
        for (final double[] bubble : AMBIENT) {
            final double y = height + 15 - (time * bubble[2] + bubble[3] * travel) % travel;
            final double x = bubble[0] + Math.sin(time * 0.9 + bubble[3] * 20) * 9;
            final double radius = bubble[1];
            canvas.setColor(new Color(255, 255, 255, 22));
            canvas.fill(new Ellipse2D.Double(x - radius, y - radius, 2 * radius, 2 * radius));
            canvas.setColor(new Color(255, 255, 255, 90));
            canvas.draw(new Ellipse2D.Double(x - radius, y - radius, 2 * radius, 2 * radius));
            canvas.setColor(new Color(255, 255, 255, 150));
            canvas.fill(new Ellipse2D.Double(x - radius * 0.5, y - radius * 0.6, radius * 0.5, radius * 0.5));
        }
    }

    private static void drawSeabed(final Graphics2D canvas, final int width, final int height, final double time) {
        final Path2D hills = new Path2D.Double();
        hills.moveTo(0, height - 40);
        hills.quadTo(width * 0.2, height - 70, width * 0.4, height - 36);
        hills.quadTo(width * 0.6, height - 14, width * 0.8, height - 48);
        hills.quadTo(width * 0.92, height - 66, width, height - 38);
        hills.lineTo(width, height);
        hills.lineTo(0, height);
        hills.closePath();
        canvas.setColor(new Color(0x0A4B63));
        canvas.fill(hills);

        drawSeaweed(canvas, 14, height - 14, 80, time, 0.0);
        drawSeaweed(canvas, 34, height - 12, 58, time, 1.4);
        drawSeaweed(canvas, 146, height - 20, 46, time, 2.2);
        drawSeaweed(canvas, 655, height - 20, 50, time, 0.7);
        drawSeaweed(canvas, 766, height - 12, 62, time, 3.1);
        drawSeaweed(canvas, 786, height - 14, 84, time, 2.0);

        drawBranchCoral(canvas, 66, height - 14, new Color(0xFF6F91), time, 0.0);
        drawFanCoral(canvas, 112, height - 10, new Color(0xB86BE8));
        drawDomeCoral(canvas, 202, height - 8, new Color(0xFF9A5C));
        drawDomeCoral(canvas, 596, height - 8, new Color(0x36D6C4));
        drawFanCoral(canvas, 690, height - 10, new Color(0xFF7FB0));
        drawBranchCoral(canvas, 736, height - 14, new Color(0xFF9A5C), time, 1.7);

        final Path2D sand = new Path2D.Double();
        sand.moveTo(0, height - 12);
        sand.quadTo(width * 0.25, height - 28, width * 0.5, height - 16);
        sand.quadTo(width * 0.75, height - 4, width, height - 22);
        sand.lineTo(width, height);
        sand.lineTo(0, height);
        sand.closePath();
        canvas.setPaint(new GradientPaint(0, height - 28, new Color(0xE3CE97), 0, height, new Color(0xA68F5E)));
        canvas.fill(sand);

        drawFish(canvas, 52 + 34 * Math.sin(time * 0.5), 400 + 14 * Math.sin(time * 0.9), 11,
                Math.cos(time * 0.5) >= 0, new Color(0xFF8A3D), new Color(0xFFD08A));
        drawFish(canvas, 748 - 34 * Math.sin(time * 0.42 + 1.3), 340 + 12 * Math.sin(time * 0.8),
                12, Math.cos(time * 0.42 + 1.3) < 0, new Color(0xFFD23F), new Color(0xFFF1A8));
        drawFish(canvas, 40 + 24 * Math.sin(time * 0.7 + 2), 485 + 8 * Math.sin(time * 1.1),
                8, Math.cos(time * 0.7 + 2) >= 0, new Color(0x59E0FF), new Color(0xC9F6FF));
        drawFish(canvas, 762 - 26 * Math.sin(time * 0.6 + 0.5), 470 + 10 * Math.sin(time * 1.0),
                9, Math.cos(time * 0.6 + 0.5) < 0, new Color(0xFF6F91), new Color(0xFFC0D0));
        for (int i = 0; i < 3; i++) {
            drawFish(canvas, 30 + 20 * Math.sin(time * 0.45 + i * 0.5) + i * 9,
                    305 + i * 11 + 4 * Math.sin(time * 1.3 + i), 5,
                    Math.cos(time * 0.45 + i * 0.5) >= 0, new Color(0x7CF2D0), new Color(0xD8FFF3));
        }
    }

    private static void drawSeaweed(final Graphics2D canvas, final double x, final double base,
                                    final double height, final double time, final double phase) {
        final double sway = Math.sin(time * 1.3 + phase) * 11;
        final Path2D blade = new Path2D.Double();
        blade.moveTo(x, base);
        blade.curveTo(x - sway * 0.6 - 6, base - height * 0.35, x + sway * 0.8 + 6, base - height * 0.7,
                x + sway, base - height);
        canvas.setStroke(new BasicStroke(7f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        canvas.setColor(new Color(0x1E9E62));
        canvas.draw(blade);
        canvas.setStroke(new BasicStroke(2.5f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        canvas.setColor(new Color(0x5BE08F));
        canvas.draw(blade);
    }

    private static void drawBranchCoral(final Graphics2D canvas, final double x, final double base,
                                        final Color color, final double time, final double phase) {
        canvas.setColor(mix(color, Color.BLACK, 0.2));
        branch(canvas, x, base, Math.PI / 2 + Math.sin(time * 0.8 + phase) * 0.03, 22, 4);
        canvas.setColor(color);
        branch(canvas, x, base - 1, Math.PI / 2 + Math.sin(time * 0.8 + phase) * 0.03, 22, 4, 0.55f);
    }

    private static void branch(final Graphics2D canvas, final double x, final double y, final double angle,
                               final double length, final int depth) {
        branch(canvas, x, y, angle, length, depth, 1f);
    }

    private static void branch(final Graphics2D canvas, final double x, final double y, final double angle,
                               final double length, final int depth, final float thin) {
        if (depth == 0) {
            return;
        }
        final double endX = x + Math.cos(angle) * length;
        final double endY = y - Math.sin(angle) * length;
        canvas.setStroke(new BasicStroke((depth * 2.4f + 1f) * thin, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        canvas.draw(new Line2D.Double(x, y, endX, endY));
        branch(canvas, endX, endY, angle + 0.5, length * 0.74, depth - 1, thin);
        branch(canvas, endX, endY, angle - 0.45, length * 0.74, depth - 1, thin);
    }

    private static void drawFanCoral(final Graphics2D canvas, final double x, final double base, final Color color) {
        final Path2D fan = new Path2D.Double();
        fan.moveTo(x, base);
        fan.curveTo(x - 38, base - 18, x - 30, base - 52, x, base - 54);
        fan.curveTo(x + 30, base - 52, x + 38, base - 18, x, base);
        canvas.setPaint(new GradientPaint((float) x, (float) (base - 54), mix(color, Color.WHITE, 0.3),
                (float) x, (float) base, mix(color, Color.BLACK, 0.25)));
        canvas.fill(fan);
        canvas.setStroke(new BasicStroke(1f));
        canvas.setColor(alpha(mix(color, Color.BLACK, 0.45), 130));
        for (int i = -3; i <= 3; i++) {
            canvas.draw(new Line2D.Double(x, base, x + i * 9, base - 48 + Math.abs(i) * 6));
        }
    }

    private static void drawDomeCoral(final Graphics2D canvas, final double x, final double base,
                                      final Color color) {
        final Shape dome = new Ellipse2D.Double(x - 30, base - 28, 60, 56);
        canvas.setPaint(new RadialGradientPaint(new Point2D.Double(x - 8, base - 16), 34f, new float[] {0f, 1f},
                new Color[] {mix(color, Color.WHITE, 0.4), mix(color, Color.BLACK, 0.3)}));
        canvas.fill(dome);
        canvas.setColor(alpha(Color.WHITE, 70));
        for (int i = 0; i < 6; i++) {
            final double dotX = x - 18 + (i % 3) * 16 + (i / 3) * 6;
            final double dotY = base - 14 + (i / 3) * 9 - (i % 3 == 1 ? 6 : 0);
            canvas.fill(new Ellipse2D.Double(dotX, dotY, 4, 4));
        }
    }

    private static void drawFish(final Graphics2D canvas, final double x, final double y, final double size,
                                 final boolean facingRight, final Color body, final Color belly) {
        final Graphics2D fish = (Graphics2D) canvas.create();
        try {
            fish.translate(x, y);
            if (!facingRight) {
                fish.scale(-1, 1);
            }
            final Path2D tail = new Path2D.Double();
            tail.moveTo(-size * 0.8, 0);
            tail.lineTo(-size * 1.6, -size * 0.6);
            tail.lineTo(-size * 1.4, 0);
            tail.lineTo(-size * 1.6, size * 0.6);
            tail.closePath();
            fish.setColor(mix(body, Color.BLACK, 0.15));
            fish.fill(tail);
            final Shape torso = new Ellipse2D.Double(-size, -size * 0.55, size * 2, size * 1.1);
            fish.setPaint(new GradientPaint(0, (float) (-size * 0.55), body, 0, (float) (size * 0.55), belly));
            fish.fill(torso);
            fish.setColor(alpha(Color.WHITE, 110));
            fish.fill(new Ellipse2D.Double(-size * 0.5, -size * 0.4, size * 1.1, size * 0.28));
            fish.setColor(Color.WHITE);
            fish.fill(new Ellipse2D.Double(size * 0.4, -size * 0.28, size * 0.38, size * 0.38));
            fish.setColor(new Color(0x08203A));
            fish.fill(new Ellipse2D.Double(size * 0.52, -size * 0.2, size * 0.2, size * 0.2));
        } finally {
            fish.dispose();
        }
    }

    // ---- bricks, paddle, ball ----------------------------------------------------------

    /** Draws a brick from a sprite painted once per color and size, since there are many bricks. */
    static void drawBrick(final Graphics2D canvas, final RoundRectangle2D.Double brick, final Brick state) {
        final Color base = brickColor(state.row());
        final int width = (int) Math.round(brick.width);
        final int height = (int) Math.round(brick.height);
        final String key = base.getRGB() + ":" + width + "x" + height;
        final BufferedImage sprite = BRICK_SPRITES.computeIfAbsent(key, k -> {
            final BufferedImage image = new BufferedImage(width + 2 * SPRITE_MARGIN, height + 2 * SPRITE_MARGIN,
                    BufferedImage.TYPE_INT_ARGB);
            final Graphics2D painter = image.createGraphics();
            try {
                painter.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                paintBrick(painter, new RoundRectangle2D.Double(SPRITE_MARGIN, SPRITE_MARGIN, width, height,
                        10, 10), base);
            } finally {
                painter.dispose();
            }
            return image;
        });
        canvas.drawImage(sprite, (int) Math.round(brick.x) - SPRITE_MARGIN,
                (int) Math.round(brick.y) - SPRITE_MARGIN, null);
        if (state.maxHits() > 1) {
            final Graphics2D detail = (Graphics2D) canvas.create();
            try {
                detail.setStroke(new BasicStroke(2f));
                if (state.hitsRemaining() == state.maxHits()) {
                    detail.setColor(new Color(255, 249, 212));
                    detail.draw(new RoundRectangle2D.Double(brick.x + 3, brick.y + 3,
                            brick.width - 6, brick.height - 6, 7, 7));
                } else {
                    final double center = brick.getCenterX();
                    final Path2D crack = new Path2D.Double();
                    crack.moveTo(center - 5, brick.y + 1);
                    crack.lineTo(center + 2, brick.y + 7);
                    crack.lineTo(center - 3, brick.y + 12);
                    crack.lineTo(center + 6, brick.getMaxY() - 1);
                    detail.setColor(new Color(29, 25, 44));
                    detail.draw(crack);
                }
            } finally {
                detail.dispose();
            }
        }
    }

    /** Draws the color and symbol for a falling drop. */
    static void drawDrop(final Graphics2D canvas, final Drop drop) {
        final Graphics2D icon = (Graphics2D) canvas.create();
        try {
            icon.translate(drop.x(), drop.y());
            icon.scale(drop.width() / 22, drop.height() / 22);
            final Color color = drop.type() == DropType.FAST_BALL
                    ? new Color(169, 34, 54) : new Color(23, 118, 69);
            icon.setColor(color);
            icon.fillRoundRect(0, 0, 22, 22, 8, 8);
            icon.setColor(Color.WHITE);
            icon.setStroke(new BasicStroke(1.5f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            icon.drawRoundRect(1, 1, 20, 20, 7, 7);
            switch (drop.type()) {
                case WIDE_PADDLE -> {
                    icon.drawLine(5, 11, 17, 11);
                    icon.drawPolyline(new int[] {8, 5, 8}, new int[] {8, 11, 14}, 3);
                    icon.drawPolyline(new int[] {14, 17, 14}, new int[] {8, 11, 14}, 3);
                }
                case FAST_PADDLE -> icon.fillPolygon(
                        new int[] {12, 7, 11, 9, 16, 12}, new int[] {4, 12, 12, 18, 9, 9}, 6);
                case FAST_BALL -> {
                    icon.fillOval(11, 7, 8, 8);
                    icon.drawLine(5, 9, 9, 9);
                    icon.drawLine(4, 13, 8, 13);
                }
            }
        } finally {
            icon.dispose();
        }
    }

    private static void paintBrick(final Graphics2D canvas, final RoundRectangle2D.Double brick, final Color base) {
        canvas.setColor(new Color(0, 18, 50, 80));
        canvas.fill(new RoundRectangle2D.Double(brick.x + 1, brick.y + 3, brick.width, brick.height, 10, 10));
        canvas.setPaint(new GradientPaint(0, (float) brick.y, mix(base, Color.WHITE, 0.35),
                0, (float) (brick.y + brick.height), mix(base, Color.BLACK, 0.28)));
        canvas.fill(brick);
        final double glossHeight = brick.height * 0.45;
        canvas.setPaint(new GradientPaint(0, (float) (brick.y + 2), new Color(255, 255, 255, 170),
                0, (float) (brick.y + 2 + glossHeight), new Color(255, 255, 255, 20)));
        canvas.fill(new RoundRectangle2D.Double(brick.x + 3, brick.y + 2, brick.width - 6, glossHeight, 8, 8));
        canvas.setColor(new Color(255, 255, 255, 60));
        canvas.setStroke(new BasicStroke(1f));
        canvas.draw(new Line2D.Double(brick.x + 7, brick.y + brick.height - 3,
                brick.x + brick.width - 7, brick.y + brick.height - 3));
        canvas.setColor(alpha(mix(base, Color.BLACK, 0.5), 220));
        canvas.setStroke(new BasicStroke(1.5f));
        canvas.draw(brick);
    }

    static void drawPaddle(final Graphics2D canvas, final RoundRectangle2D.Double paddle) {
        canvas.setColor(new Color(90, 255, 240, 40));
        canvas.fill(new RoundRectangle2D.Double(paddle.x - 4, paddle.y - 3, paddle.width + 8, paddle.height + 10,
                14, 14));
        canvas.setPaint(new GradientPaint(0, (float) paddle.y, new Color(0x7FF5E8),
                0, (float) (paddle.y + paddle.height), new Color(0x0A6B94)));
        canvas.fill(paddle);
        final Path2D wave = new Path2D.Double();
        final double mid = paddle.y + paddle.height * 0.62;
        wave.moveTo(paddle.x + 8, mid);
        for (double dx = 8; dx < paddle.width - 12; dx += 16) {
            wave.quadTo(paddle.x + dx + 4, mid - 4, paddle.x + dx + 8, mid);
            wave.quadTo(paddle.x + dx + 12, mid + 4, paddle.x + dx + 16, mid);
        }
        canvas.setStroke(new BasicStroke(1.2f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        canvas.setColor(new Color(255, 255, 255, 90));
        canvas.draw(wave);
        canvas.setPaint(new GradientPaint(0, (float) (paddle.y + 1), new Color(255, 255, 255, 180),
                0, (float) (paddle.y + paddle.height * 0.5), new Color(255, 255, 255, 10)));
        canvas.fill(new RoundRectangle2D.Double(paddle.x + 4, paddle.y + 1.5, paddle.width - 8,
                paddle.height * 0.4, 6, 6));
        canvas.setStroke(new BasicStroke(1.5f));
        canvas.setColor(FOAM);
        canvas.draw(paddle);
    }

    static void drawBall(final Graphics2D canvas, final double centerX, final double centerY, final double radius,
                         final List<Point2D.Double> trail, final double time) {
        final int count = trail.size();
        for (int i = 0; i < count - 1; i++) {
            final double fade = (i + 1.0) / count;
            final double size = radius * (0.35 + 0.65 * fade);
            final Point2D.Double spot = trail.get(i);
            canvas.setPaint(new RadialGradientPaint(spot, (float) (size * 2.2), new float[] {0f, 1f},
                    new Color[] {new Color(150, 245, 255, (int) (95 * fade)), new Color(60, 200, 255, 0)}));
            canvas.fill(new Ellipse2D.Double(spot.x - size * 2.2, spot.y - size * 2.2, size * 4.4, size * 4.4));
        }
        final double pulse = 1 + 0.08 * Math.sin(time * 5);
        final double halo = radius * 3.2 * pulse;
        canvas.setPaint(new RadialGradientPaint(new Point2D.Double(centerX, centerY), (float) halo,
                new float[] {0f, 1f}, new Color[] {new Color(120, 235, 255, 120), new Color(60, 200, 255, 0)}));
        canvas.fill(new Ellipse2D.Double(centerX - halo, centerY - halo, 2 * halo, 2 * halo));
        final Ellipse2D.Double bubble = new Ellipse2D.Double(centerX - radius, centerY - radius, 2 * radius,
                2 * radius);
        canvas.setPaint(new RadialGradientPaint(new Point2D.Double(centerX - radius * 0.35, centerY - radius * 0.4),
                (float) (radius * 1.5), new float[] {0f, 0.55f, 1f},
                new Color[] {new Color(0xE8FBFF), new Color(0x1CB0FF), new Color(0x0A5FB8)}));
        canvas.fill(bubble);
        canvas.setStroke(new BasicStroke(1.2f));
        canvas.setColor(new Color(255, 255, 255, 220));
        canvas.draw(bubble);
        canvas.setColor(new Color(255, 255, 255, 230));
        canvas.fill(new Ellipse2D.Double(centerX - radius * 0.55, centerY - radius * 0.65, radius * 0.5,
                radius * 0.35));
    }

    /** A small glass bubble, used for lives and for the bubbles from broken bricks. */
    static void drawGlassBubble(final Graphics2D canvas, final double centerX, final double centerY,
                                final double radius, final Color tint, final int strength) {
        final Ellipse2D.Double shape = new Ellipse2D.Double(centerX - radius, centerY - radius, 2 * radius,
                2 * radius);
        canvas.setColor(alpha(tint, strength / 3));
        canvas.fill(shape);
        canvas.setStroke(new BasicStroke(1.2f));
        canvas.setColor(alpha(mix(tint, Color.WHITE, 0.6), strength));
        canvas.draw(shape);
        canvas.setColor(new Color(255, 255, 255, Math.min(255, strength)));
        canvas.fill(new Ellipse2D.Double(centerX - radius * 0.55, centerY - radius * 0.6, radius * 0.55,
                radius * 0.45));
    }

    static void drawBubbles(final Graphics2D canvas, final List<Bubble> bubbles) {
        for (final Bubble bubble : bubbles) {
            final double left = 1 - bubble.age / bubble.life;
            drawGlassBubble(canvas, bubble.x, bubble.y, bubble.radius, bubble.tint,
                    (int) Math.max(0, Math.min(255, 230 * left)));
        }
    }
}
