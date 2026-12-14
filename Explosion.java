import java.awt.*;

/**
 * Explosion class
 * A brief, self-terminating visual effect: a fiery circle that rapidly expands
 * from a point and fades out over {@link Constants#EXPLOSION_DURATION_MS}
 * milliseconds. It is purely cosmetic — it carries no collision behavior and is
 * not an {@link Entity}. {@link GamePanel} spawns one at an enemy's location the
 * instant Trogdor destroys it, then discards it once {@link #isFinished()}
 * reports the burst is over.
 *
 * <p>The draw is layered from a hot white-yellow core outward through orange to a
 * deep red rim. As the animation progresses the radius grows and the whole burst
 * fades (via decreasing alpha) so it dissolves instead of popping off.</p>
 *
 * @author Elliot Holmes + Qwen3
 * @version December 13, 2026
 */
public class Explosion implements Sprite {

    /** Center x of the burst, in panel coordinates. */
    private final double centerX;

    /** Center y of the burst, in panel coordinates. */
    private final double centerY;

    /** Wall-clock time (ms) at which this explosion started animating. */
    private final long startMillis;

    /** Total lifetime of the burst in milliseconds. */
    private final int durationMs;

    /** Maximum radius (px) the burst expands to at the end of its life. */
    private final int maxRadius;

    /**
     * Constructs an explosion centered at the given point, starting immediately.
     *
     * @param centerX the x coordinate of the burst's center
     * @param centerY the y coordinate of the burst's center
     */
    public Explosion(double centerX, double centerY) {
        this.centerX = centerX;
        this.centerY = centerY;
        this.startMillis = System.currentTimeMillis();
        this.durationMs = Constants.EXPLOSION_DURATION_MS;
        this.maxRadius = Constants.EXPLOSION_MAX_RADIUS;
    }

    /**
     * Reports whether the burst has played out and can be removed.
     *
     * @return {@code true} once {@link Constants#EXPLOSION_DURATION_MS} has elapsed
     */
    public boolean isFinished() {
        return System.currentTimeMillis() - startMillis >= durationMs;
    }

    @Override
    public double getX() {
        return centerX;
    }

    @Override
    public double getY() {
        return centerY;
    }

    /**
     * Draws the current frame of the burst. The expansion is eased so it shoots
     * out quickly then decelerates, and the entire effect fades toward the end of
     * its lifetime.
     *
     * @param g      the graphics context
     * @param x      the x coordinate to draw at (unused; center is stored internally)
     * @param y      the y coordinate to draw at (unused; center is stored internally)
     * @param frameW the current panel width (unused)
     * @param frameH the current panel height (unused)
     */
    @Override
    public void draw(Graphics2D g, double x, double y, int frameW, int frameH) {
        double elapsed = System.currentTimeMillis() - startMillis;
        // t in [0,1]; clamped for safety against overshoot.
        double t = Math.min(1.0, Math.max(0.0, elapsed / durationMs));
        // Ease-out so the circle rushes outward then settles.
        double eased = 1.0 - (1.0 - t) * (1.0 - t);
        double radius = eased * maxRadius;
        // Fade the whole burst over its second half.
        double fade = t < 0.5 ? 1.0 : (1.0 - t) * 2.0;

        Object prevAA = g.getRenderingHint(RenderingHints.KEY_ANTIALIASING);
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING,
                RenderingHints.VALUE_ANTIALIAS_ON);

        int d = (int) Math.round(radius * 2);
        int left = (int) Math.round(centerX - radius);
        int top = (int) Math.round(centerY - radius);
        if (d > 0) {
            // Outer deep-red shockwave.
            g.setColor(new Color(200, 40, 10, (int) (140 * fade)));
            g.fillOval(left, top, d, d);
            // Mid orange body.
            int md = (int) Math.round(radius * 2 * 0.72);
            int ml = (int) Math.round(centerX - radius * 0.72);
            int mt = (int) Math.round(centerY - radius * 0.72);
            g.setColor(new Color(255, 140, 20, (int) (200 * fade)));
            if (md > 0) {
                g.fillOval(ml, mt, md, md);
            }
            // Hot yellow-white core.
            int cd = (int) Math.round(radius * 2 * 0.4);
            int cl = (int) Math.round(centerX - radius * 0.4);
            int ct = (int) Math.round(centerY - radius * 0.4);
            g.setColor(new Color(255, 240, 170, (int) (230 * fade)));
            if (cd > 0) {
                g.fillOval(cl, ct, cd, cd);
            }
        }

        if (prevAA != null) {
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, prevAA);
        }
    }
}
