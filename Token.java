import java.awt.*;
import java.awt.geom.Ellipse2D;

/**
 * Token class
 * A small, stationary gold collectible that {@link GamePanel} drops where
 * Trogdor destroys an enemy. The player picks it up by walking over it; on
 * contact the panel removes the token and increments the Burnination Token
 * counter shown in the HUD. If the player never collects it, the token
 * automatically disappears after {@link Constants#TOKEN_LIFETIME_MS}
 * milliseconds (see {@link #isExpired()}), giving the player a limited window
 * to grab each coin.
 *
 * <p>It extends {@link Entity} purely to reuse its bounding-box collision
 * helpers, but it deliberately never moves, so its {@link #update()} keeps it
 * planted. Visually it is a simple coin — a gold disc with a darker rim, a
 * bright crescent highlight, and a small engraved flame emblem — with a gentle
 * vertical bob so a resting pile of them shimmers and clearly reads as
 * pickups rather than scenery.</p>
 *
 * <p>To communicate its dwindling lifetime, the coin emits a white flash whose
 * pulse rate accelerates over its life: a slow, gentle glow shortly after it
 * spawns that ramps into a rapid strobe just before it expires. The flash is a
 * purely cosmetic overlay and never affects the collision bounds.</p>
 *
 * @author Elliot Holmes + Qwen3
 * @version December 13, 2026
 */
public class Token extends Entity {

    /** Wall-clock time (ms) at which this token spawned, used to drive the bob and flash. */
    private final long spawnMillis;

    /**
     * Constructs a token whose top-left corner is at the given position.
     *
     * @param x      top-left x coordinate
     * @param y      top-left y coordinate
     * @param width  coin bounding-box width in pixels
     * @param height coin bounding-box height in pixels
     */
    public Token(double x, double y, int width, int height) {
        super(x, y, width, height);
        this.spawnMillis = System.currentTimeMillis();
    }

    /**
     * Tokens do not move; this overrides {@link Entity#update()} to stay planted
     * so the base velocity integration never drifts a dropped coin.
     */
    @Override
    public void update() {
        // Intentionally stationary — no movement for a dropped token.
    }

    /**
     * Reports whether this token has lived past {@link Constants#TOKEN_LIFETIME_MS}
     * and should therefore be automatically removed by {@link GamePanel}.
     *
     * @return {@code true} once the token's lifetime has elapsed
     */
    public boolean isExpired() {
        return System.currentTimeMillis() - spawnMillis >= Constants.TOKEN_LIFETIME_MS;
    }

    /**
     * Current fraction of this token's life that has elapsed, clamped to
     * {@code [0, 1]}. Drives both the accelerating flash and the end-of-life fade.
     *
     * @return the age as a value between 0 (just spawned) and 1 (about to expire)
     */
    private double ageFraction() {
        double frac = (System.currentTimeMillis() - spawnMillis)
                / (double) Constants.TOKEN_LIFETIME_MS;
        return Math.min(1.0, Math.max(0.0, frac));
    }

    /**
     * Intensity of the white flash at the current instant, in {@code [0, 1]} where
     * 1 is a full-white blink and 0 is no flash.
     *
     * <p>The pulse is a linear chirp: its instantaneous frequency rises steadily
     * from {@link Constants#TOKEN_FLASH_START_HZ} to
     * {@link Constants#TOKEN_FLASH_END_HZ} cycles/second across the token's
     * lifetime. Rather than feeding a fixed frequency into a sine (which would
     * jump discontinuously), we integrate that ramping frequency into a phase
     * angle, so the blink smoothly accelerates from a slow pulse into a fast
     * strobe. Raising the sine to a power sharpens each peak into a brief flash
     * rather than a soft, sustained glow.</p>
     *
     * @return the current white-flash intensity
     */
    private double flashIntensity() {
        // Elapsed time in seconds, and total lifetime in seconds.
        double t = (System.currentTimeMillis() - spawnMillis) / 1000.0;
        double T = Constants.TOKEN_LIFETIME_MS / 1000.0;
        double f0 = Constants.TOKEN_FLASH_START_HZ;
        double f1 = Constants.TOKEN_FLASH_END_HZ;
        // Integral of the linearly-ramping instantaneous frequency f0 + (f1-f0)*t/T:
        //   phase(t) = 2*PI * ( f0*t + 0.5*(f1 - f0)*t^2 / T )
        double phase = 2.0 * Math.PI * (f0 * t + 0.5 * (f1 - f0) * t * t / T);
        // Map the sine to [0,1], then sharpen into brief flashes.
        double pulse = 0.5 + 0.5 * Math.sin(phase);
        return Math.pow(pulse, 3.0);
    }

    /**
     * Draws the gold coin, bobbing gently in place and flashing white at an
     * accelerating rate as it ages. Both the bob and the flash are purely visual:
     * they offset/tint the rendered coin without changing the collision bounds, so
     * pickups stay reliable. Near the end of its life the whole coin also fades
     * out, telegraphing that it is about to disappear.
     *
     * @param g      the graphics context
     * @param x      the x coordinate to draw at
     * @param y      the y coordinate to draw at
     * @param frameW the current panel width (unused)
     * @param frameH the current panel height (unused)
     */
    @Override
    public void draw(Graphics2D g, double x, double y, int frameW, int frameH) {
        int size = getWidth();
        double age = ageFraction();
        // Gentle sinusoidal bob based on how long this token has existed.
        double phase = (System.currentTimeMillis() - spawnMillis) / 350.0;
        double bob = Math.sin(phase) * Constants.TOKEN_BOB_AMPLITUDE;
        double dx = x;
        double dy = y + bob;

        Object prevAA = g.getRenderingHint(RenderingHints.KEY_ANTIALIASING);
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING,
                RenderingHints.VALUE_ANTIALIAS_ON);

        // Over the final 20% of life, dissolve the whole coin (and its flash) so it
        // fades away rather than popping off when it expires.
        double lifeAlpha = age < 0.8 ? 1.0 : (1.0 - age) / 0.2;
        Composite prevComposite = g.getComposite();
        g.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER,
                (float) lifeAlpha));

        Ellipse2D outer = new Ellipse2D.Double(dx, dy, size, size);
        // Gold coin body.
        g.setColor(new Color(255, 200, 40));
        g.fill(outer);
        // Darker rim so it reads as a solid token.
        g.setColor(new Color(170, 120, 10));
        g.setStroke(new BasicStroke(Math.max(1f, size / 12f)));
        g.draw(outer);

        // Inner recessed ring for a struck-coin look.
        double inset = size * 0.20;
        Ellipse2D inner = new Ellipse2D.Double(dx + inset, dy + inset,
                size - inset * 2, size - inset * 2);
        g.setColor(new Color(230, 170, 25));
        g.setStroke(new BasicStroke(Math.max(1f, size / 18f)));
        g.draw(inner);

        // Bright crescent highlight near the top-left.
        g.setColor(new Color(255, 245, 200));
        double hl = size * 0.18;
        g.fill(new Ellipse2D.Double(dx + size * 0.24, dy + size * 0.20, hl, hl * 0.7));

        // Small engraved flame emblem in the center (burnination theme).
        drawFlame(g, dx + size / 2.0, dy + size / 2.0, size * 0.34);

        // White flash overlay — the accelerating "hurry up and grab me" cue.
        double flash = flashIntensity();
        if (flash > 0.01) {
            int alpha = (int) Math.round(220 * flash);
            g.setColor(new Color(255, 255, 255, alpha));
            g.fill(outer);
        }

        g.setComposite(prevComposite);
        if (prevAA != null) {
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, prevAA);
        }
    }

    /**
     * Renders a tiny orange-red flame glyph centered on the given point, sized by
     * {@code scale}. It is a simple teardrop shape with a lighter inner flame,
     * evoking Trogdor's fire without needing a sprite.
     *
     * @param g     the graphics context
     * @param cx    flame center x
     * @param cy    flame center y
     * @param scale overall flame height in pixels
     */
    private void drawFlame(Graphics2D g, double cx, double cy, double scale) {
        double w = scale * 0.7;
        double h = scale;
        double left = cx - w / 2.0;
        double top = cy - h / 2.0;

        // Outer flame body.
        g.setColor(new Color(210, 70, 20));
        Polygon flame = new Polygon();
        flame.addPoint((int) (cx), (int) top);
        flame.addPoint((int) (left + w), (int) (top + h * 0.55));
        flame.addPoint((int) cx, (int) (top + h));
        flame.addPoint((int) left, (int) (top + h * 0.55));
        g.fillPolygon(flame);

        // Inner hot core.
        double iw = w * 0.5;
        double ih = h * 0.6;
        g.setColor(new Color(255, 190, 70));
        Polygon core = new Polygon();
        core.addPoint((int) cx, (int) (top + h * 0.30));
        core.addPoint((int) (cx + iw / 2.0), (int) (top + h * 0.62));
        core.addPoint((int) cx, (int) (top + h * 0.92));
        core.addPoint((int) (cx - iw / 2.0), (int) (top + h * 0.62));
        g.fillPolygon(core);
    }
}
