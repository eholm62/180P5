import java.awt.*;
import java.awt.geom.GeneralPath;

/**
 * SpawnIndicator
 * A purely cosmetic telegraph of the <em>next</em> enemy that will enter the
 * arena. It remembers which edge of the play field the upcoming enemy has been
 * pre-generated to come from ({@link #getEdge()}) and where along that edge
 * (as a normalized {@code 0..1} fraction, {@link #getAlongFraction()}), and
 * renders a small pulsing chevron hugging that border, pointing inward toward
 * the arena.
 *
 * <p>Storing the along-edge position as a <em>fraction</em> rather than an
 * absolute pixel offset keeps the plan valid if the panel is resized: the actual
 * spawn coordinates and the marker's drawn position are both derived from the
 * current width/height whenever they are needed.</p>
 *
 * <p>The indicator has no lifecycle of its own — {@link GamePanel} decides when
 * to reveal it (once the previously spawned enemy has crossed into the arena)
 * and re-stages a fresh indicator for the enemy after that.</p>
 *
 * @author Elliot Holmes + Qwen3
 * @version December 13, 2026
 */
public class SpawnIndicator {

    /** Enemy will enter from the top edge, moving downward. */
    public static final int EDGE_TOP = 0;
    /** Enemy will enter from the bottom edge, moving upward. */
    public static final int EDGE_BOTTOM = 1;
    /** Enemy will enter from the left edge, moving rightward. */
    public static final int EDGE_LEFT = 2;
    /** Enemy will enter from the right edge, moving leftward. */
    public static final int EDGE_RIGHT = 3;

    /** The border this upcoming enemy will appear from. One of the EDGE_* values. */
    private final int edge;

    /** Normalized position (0..1) of the upcoming enemy along its edge. */
    private final double alongFraction;

    /**
     * Constructs an indicator for a spawn at the given {@code edge}, positioned
     * {@code alongFraction} of the way along that edge (0 = start, 1 = end).
     *
     * @param edge          one of {@link #EDGE_TOP}, {@link #EDGE_BOTTOM},
     *                      {@link #EDGE_LEFT}, {@link #EDGE_RIGHT}
     * @param alongFraction normalized 0..1 location along the chosen edge
     */
    public SpawnIndicator(int edge, double alongFraction) {
        this.edge = edge;
        this.alongFraction = alongFraction;
    }

    /** @return the edge constant this indicator points at */
    public int getEdge() {
        return edge;
    }

    /** @return the normalized 0..1 position along the edge */
    public double getAlongFraction() {
        return alongFraction;
    }

    /**
     * Returns the absolute top-left spawn coordinates this indicator represents
     * for an entity of the given {@code size} within a panel of size
     * {@code (w, h)}. The near side is placed fully off screen, mirroring the
     * normal spawn placement, so the eventual enemy walks in from the indicated
     * border.
     *
     * @param size the spawning entity's bounding-box width/height in pixels
     * @param w    current panel width
     * @param h    current panel height
     * @return a two-element array {@code {x, y}} for the entity's top-left corner
     */
    public double[] toSpawnPoint(int size, int w, int h) {
        double margin = size + Constants.ENEMY_SPAWN_MARGIN;
        double ex;
        double ey;
        switch (edge) {
            case EDGE_TOP:
                ex = alongFraction * Math.max(0, w - size);
                ey = -margin;
                break;
            case EDGE_BOTTOM:
                ex = alongFraction * Math.max(0, w - size);
                ey = h + margin - size;
                break;
            case EDGE_LEFT:
                ex = -margin;
                ey = alongFraction * Math.max(0, h - size);
                break;
            default: // EDGE_RIGHT
                ex = w + margin - size;
                ey = alongFraction * Math.max(0, h - size);
                break;
        }
        return new double[] { ex, ey };
    }

    /**
     * Draws the pulsing chevron just inside the indicated border, centered at the
     * along-edge position and pointing into the arena. The marker throbs in
     * brightness at {@link Constants#SPAWN_INDICATOR_PULSE_HZ} to catch the eye.
     *
     * @param g the graphics context to draw on
     * @param w current panel width
     * @param h current panel height
     */
    public void draw(Graphics2D g, int w, int h) {
        if (w <= 0 || h <= 0) {
            return;
        }
        int inset = Constants.SPAWN_INDICATOR_INSET;
        int s = Constants.SPAWN_INDICATOR_SIZE;
        // Half-size used to center the chevron on its edge coordinate.
        double half = s / 2.0;

        // Throb between a dim and a bright alpha for a gentle pulse.
        double t = System.currentTimeMillis() / 1000.0;
        double phase = 0.5 + 0.5 * Math.sin(2.0 * Math.PI * Constants.SPAWN_INDICATOR_PULSE_HZ * t);
        int alpha = (int) Math.round(110 + 130 * phase);

        Object prevAA = g.getRenderingHint(RenderingHints.KEY_ANTIALIASING);
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING,
                RenderingHints.VALUE_ANTIALIAS_ON);

        GeneralPath chevron = new GeneralPath();
        // Build the triangle in local terms (base on the edge, tip pointing into
        // the arena) depending on which edge we are marking.
        if (edge == EDGE_TOP || edge == EDGE_BOTTOM) {
            double cx = clamp(alongFraction * w, half, w - half);
            if (edge == EDGE_TOP) {
                double base = inset;
                chevron.moveTo(cx - half, base);
                chevron.lineTo(cx + half, base);
                chevron.lineTo(cx, base + s); // tip downward into the arena
            } else {
                double base = h - inset;
                chevron.moveTo(cx - half, base);
                chevron.lineTo(cx + half, base);
                chevron.lineTo(cx, base - s); // tip upward into the arena
            }
        } else {
            double cy = clamp(alongFraction * h, half, h - half);
            if (edge == EDGE_LEFT) {
                double base = inset;
                chevron.moveTo(base, cy - half);
                chevron.lineTo(base, cy + half);
                chevron.lineTo(base + s, cy); // tip rightward into the arena
            } else {
                double base = w - inset;
                chevron.moveTo(base, cy - half);
                chevron.lineTo(base, cy + half);
                chevron.lineTo(base - s, cy); // tip leftward into the arena
            }
        }
        chevron.closePath();

        Color fill = new Color(255, 80, 40, alpha);
        Color outline = new Color(255, 200, 120, Math.min(255, alpha + 40));

        // Soft dark backing so the chevron stays visible on light backgrounds.
        Color shadow = new Color(0, 0, 0, (int) (alpha * 0.45));
        g.translate(1, 1);
        g.setColor(shadow);
        g.fill(chevron);
        g.translate(-1, -1);

        g.setColor(fill);
        g.fill(chevron);
        g.setColor(outline);
        g.draw(chevron);

        if (prevAA != null) {
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, prevAA);
        }
    }

    /**
     * Restricts {@code value} to the inclusive range {@code [min, max]}.
     *
     * @param value the value to clamp
     * @param min   lower bound
     * @param max   upper bound
     * @return the clamped value
     */
    private static double clamp(double value, double min, double max) {
        return Math.max(min, Math.min(max, value));
    }
}
