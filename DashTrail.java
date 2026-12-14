import java.awt.*;
import java.awt.geom.Line2D;

/**
 * DashTrail class
 * A brief, self-terminating visual effect that traces the straight-line path a
 * {@link Player} teleported along when it dashes. A bright energy "head" shoots
 * from the start point to the destination over the first portion of the effect's
 * life, dragging a tapering cyan glow behind it, and the whole streak then fades
 * out. It is purely cosmetic — it carries no collision behavior and is not an
 * {@link Entity}. {@link GamePanel} spawns one from a dash's origin to its
 * landing point, then discards it once {@link #isFinished()} reports the streak
 * has played out.
 *
 * <p>The animation is tuned to feel quick and snappy: the head races to the
 * target in roughly the first {@value #HEAD_TRAVEL_FRACTION} of a very short
 * lifetime, so the eye reads it as an instantaneous blink-step with an
 * afterimage rather than a slow projectile.</p>
 *
 * @author Elliot Holmes + Qwen3
 * @version December 13, 2026
 */
public class DashTrail implements Sprite {

    /**
     * Fraction of the trail's total lifetime over which the bright head travels
     * from the start to the destination. The remainder of the life is spent
     * fading the lingering streak out.
     */
    private static final double HEAD_TRAVEL_FRACTION = 0.45;

    /** Start x of the dash path, in panel coordinates. */
    private final double startX;

    /** Start y of the dash path, in panel coordinates. */
    private final double startY;

    /** End x of the dash path (the player's landing point), in panel coordinates. */
    private final double endX;

    /** End y of the dash path (the player's landing point), in panel coordinates. */
    private final double endY;

    /** Wall-clock time (ms) at which this trail started animating. */
    private final long startMillis;

    /** Total lifetime of the streak in milliseconds. */
    private final int durationMs;

    /**
     * Constructs a dash trail from the given start point to the given end point,
     * starting immediately.
     *
     * @param startX     the x coordinate the player dashed from
     * @param startY     the y coordinate the player dashed from
     * @param endX       the x coordinate the player landed on
     * @param endY       the y coordinate the player landed on
     * @param durationMs how long, in milliseconds, the streak lingers before fading
     */
    public DashTrail(double startX, double startY, double endX, double endY, int durationMs) {
        this.startX = startX;
        this.startY = startY;
        this.endX = endX;
        this.endY = endY;
        this.startMillis = System.currentTimeMillis();
        this.durationMs = durationMs;
    }

    /**
     * Reports whether the streak has played out and can be removed.
     *
     * @return {@code true} once the trail's lifetime has elapsed
     */
    public boolean isFinished() {
        return System.currentTimeMillis() - startMillis >= durationMs;
    }

    @Override
    public double getX() {
        return startX;
    }

    @Override
    public double getY() {
        return startY;
    }

    /**
     * Draws the current frame of the dash streak. The bright head advances from
     * the start toward the destination over the first fraction of the lifetime,
     * laying down a tapering glow; the entire effect then fades out toward the end
     * so it dissolves instead of popping off.
     *
     * @param g      the graphics context
     * @param x      the x coordinate to draw at (unused; endpoints are stored internally)
     * @param y      the y coordinate to draw at (unused; endpoints are stored internally)
     * @param frameW the current panel width (unused)
     * @param frameH the current panel height (unused)
     */
    @Override
    public void draw(Graphics2D g, double x, double y, int frameW, int frameH) {
        double elapsed = System.currentTimeMillis() - startMillis;
        // t in [0,1]; clamped for safety against overshoot.
        double t = Math.min(1.0, Math.max(0.0, elapsed / (double) durationMs));

        Object prevAA = g.getRenderingHint(RenderingHints.KEY_ANTIALIASING);
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING,
                RenderingHints.VALUE_ANTIALIAS_ON);
        g.setStroke(new BasicStroke(1f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));

        // How far the head has traveled along the path (reaches the end early).
        double travel = Math.min(1.0, t / HEAD_TRAVEL_FRACTION);
        double headX = startX + (endX - startX) * travel;
        double headY = startY + (endY - startY) * travel;

        // Overall opacity of the streak: strong while the head is traveling, then
        // fading across the remainder of the lifetime.
        double alpha;
        if (t < HEAD_TRAVEL_FRACTION) {
            alpha = 1.0;
        } else {
            double fadeT = (t - HEAD_TRAVEL_FRACTION) / (1.0 - HEAD_TRAVEL_FRACTION);
            alpha = 1.0 - fadeT;
        }

        // Layered glow: a wide, faint outer halo under a narrow, bright core, both
        // drawn from the start to the current head position to suggest motion.
        drawGlowLine(g, startX, startY, headX, headY, 14f,
                new Color(40, 170, 255, (int) (60 * alpha)));
        drawGlowLine(g, startX, startY, headX, headY, 7f,
                new Color(90, 205, 255, (int) (150 * alpha)));
        drawGlowLine(g, startX, startY, headX, headY, 3f,
                new Color(220, 245, 255, (int) (235 * alpha)));

        // A bright pulse riding at the head while it still has ground to cover.
        if (travel < 1.0) {
            int headSize = 18;
            g.setColor(new Color(160, 220, 255, (int) (120 * alpha)));
            g.fillOval((int) (headX - headSize / 2.0), (int) (headY - headSize / 2.0),
                    headSize, headSize);
            int coreSize = 9;
            g.setColor(new Color(255, 255, 255, (int) (240 * alpha)));
            g.fillOval((int) (headX - coreSize / 2.0), (int) (headY - coreSize / 2.0),
                    coreSize, coreSize);
        }

        // Sparkle at the landing point once the head has arrived.
        if (travel >= 1.0) {
            int ring = (int) Math.round((1.0 + t * 2.0) * 14);
            g.setColor(new Color(140, 210, 255, (int) (90 * alpha)));
            g.drawOval((int) (endX - ring / 2.0), (int) (endY - ring / 2.0), ring, ring);
        }

        if (prevAA != null) {
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, prevAA);
        }
    }

    /**
     * Draws a single rounded line segment at the requested width and color.
     *
     * @param g     the graphics context
     * @param x1    start x
     * @param y1    start y
     * @param x2    end x
     * @param y2    end y
     * @param width stroke width in pixels
     * @param color the color (including alpha) to draw with
     */
    private void drawGlowLine(Graphics2D g, double x1, double y1, double x2, double y2,
            float width, Color color) {
        Stroke prev = g.getStroke();
        g.setColor(color);
        g.setStroke(new BasicStroke(width, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g.draw(new Line2D.Double(x1, y1, x2, y2));
        g.setStroke(prev);
    }
}
