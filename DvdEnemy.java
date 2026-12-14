import java.awt.*;

/**
 * DvdEnemy class
 * A special hostile entity that looks exactly like an ordinary {@link Enemy}
 * placeholder — same square body, outline, eyes, and gritted-teeth mouth — but
 * colored purple instead of red. Rather than chasing the {@link Player}, it
 * bounces around the arena like a DVD-logo screensaver: it travels in a straight
 * diagonal line at {@link Constants#DVD_ENEMY_SPEED} pixels per tick and
 * reflects elastically off the arena walls, never losing speed.
 *
 * <p>The bouncer never rotates; it is always drawn upright (its body, eyes, and
 * mouth keep the same orientation no matter which way it is moving). Because it
 * extends {@link Enemy}, the existing game-over, run-reset, and player-collision
 * logic (all keyed on {@code instanceof Enemy}) apply to it unchanged.</p>
 *
 * <p>The bouncing needs to know the arena's current size, which {@link GamePanel}
 * supplies via {@link #setArenaBounds} at spawn time. {@link GamePanel} is also
 * responsible for choosing the sign of the velocity components so the enemy first
 * travels <em>into</em> the arena after entering from an off-screen edge.</p>
 *
 * @author Elliot Holmes + Qwen3
 * @version December 13, 2026
 */
public class DvdEnemy extends Enemy {

    /** Horizontal extent of the arena the bouncer reflects inside of. */
    private int arenaWidth;

    /** Vertical extent of the arena the bouncer reflects inside of. */
    private int arenaHeight;

    /**
     * Constructs a DVD bouncer at the given position traveling at the supplied
     * velocity, inside an arena of {@code (arenaWidth, arenaHeight)} pixels.
     * It does not chase a player, so no target is needed.
     *
     * @param x           starting x coordinate (top-left corner)
     * @param y           starting y coordinate (top-left corner)
     * @param width       bounding-box width in pixels
     * @param height      bounding-box height in pixels
     * @param velX        x velocity in pixels per tick (sign sets travel direction)
     * @param velY        y velocity in pixels per tick (sign sets travel direction)
     * @param arenaWidth  current arena width for wall reflection
     * @param arenaHeight current arena height for wall reflection
     */
    public DvdEnemy(double x, double y, int width, int height,
            double velX, double velY, int arenaWidth, int arenaHeight) {
        // No target: the bouncer does not pursue the player.
        super(x, y, width, height, null);
        setVelocity(velX, velY);
        this.arenaWidth = arenaWidth;
        this.arenaHeight = arenaHeight;
        // The enemy is always drawn upright, so it never rotates to face travel.
        setAngle(90);
    }

    /**
     * Updates the arena dimensions used for wall reflection. Called by
     * {@link GamePanel} so a bouncer created before the panel was laid out (or
     * when the panel is resized) reflects against the correct bounds.
     *
     * @param arenaWidth  the arena width in pixels
     * @param arenaHeight the arena height in pixels
     */
    public void setArenaBounds(int arenaWidth, int arenaHeight) {
        this.arenaWidth = arenaWidth;
        this.arenaHeight = arenaHeight;
    }

    /**
     * Advances the bouncer one tick: reflects its velocity off the arena walls,
     * then integrates position. Unlike a chasing {@link Enemy}, it does not aim
     * at the player and never updates its facing angle, so it stays upright.
     */
    @Override
    public void update() {
        // Reflect off vertical walls (preserving speed magnitude). The check is
        // written so an enemy still off-screen on entry keeps moving inward:
        // past the left wall the x-velocity is forced positive, past the right
        // wall it is forced negative, and likewise on the top/bottom walls.
        double x = getX();
        double y = getY();
        double vx = getVelX();
        double vy = getVelY();

        if (x <= 0 && vx < 0) {
            vx = -vx;
        } else if (x + getWidth() >= arenaWidth && vx > 0) {
            vx = -vx;
        }
        if (y <= 0 && vy < 0) {
            vy = -vy;
        } else if (y + getHeight() >= arenaHeight && vy > 0) {
            vy = -vy;
        }
        setVelocity(vx, vy);

        // Integrate position only (no facing update, no parent chase logic).
        move();
    }

    /**
     * Draws the bouncer upright (never rotated). When no sprite is present — the
     * placeholder case used by default — this is identical to the base enemy
     * placeholder except that the body is purple.
     *
     * @param g      the graphics context
     * @param x      the x coordinate to draw at (top-left of the bounding box)
     * @param y      the y coordinate to draw at (top-left of the bounding box)
     * @param frameW the current panel width (unused)
     * @param frameH the current panel height (unused)
     */
    @Override
    public void draw(Graphics2D g, double x, double y, int frameW, int frameH) {
        // No rotation transform: always drawn upright.
        drawPlaceholder(g, x, y);
    }

    /**
     * Recolors the shared placeholder body to purple, leaving the outline, eyes,
     * and mouth identical to the basic enemy.
     *
     * @return a purple body color
     */
    @Override
    protected Color getPlaceholderBodyColor() {
        return new Color(130, 30, 190);
    }
}
