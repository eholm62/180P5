import javax.imageio.ImageIO;
import java.awt.*;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;

/**
 * Trogdor class
 * A special, one-per-run enemy. Like an ordinary {@link Enemy} he relentlessly
 * pursues the {@link Player}, but he is deliberately slower and larger, and he
 * does <em>not</em> rotate to face his direction of travel (he is always drawn
 * upright). On top of threatening the player, Trogdor is deadly to the rank-and-file
 * enemies: any regular enemy he comes into contact with is destroyed by
 * {@link GamePanel}, which owns the entity list and performs that collision check.
 *
 * <p>Because Trogdor extends {@link Enemy}, the existing run-reset and game-over
 * logic (both keyed on {@code instanceof Enemy}) naturally clear him and end the
 * run when he reaches the player.</p>
 *
 * @author Elliot Holmes + Qwen3
 * @version December 12, 2026
 */
public class Trogdor extends Enemy {

    /** The sprite image to render, or {@code null} to draw a placeholder. */
    private final BufferedImage spriteImage;

    /**
     * Constructs Trogdor at the given position who pursues {@code target}, using
     * an image sprite.
     *
     * @param x          starting x coordinate (top-left corner)
     * @param y          starting y coordinate (top-left corner)
     * @param width      bounding-box width in pixels
     * @param height     bounding-box height in pixels
     * @param target     the player to follow
     * @param spritePath path to the PNG image to use as the sprite
     */
    public Trogdor(double x, double y, int width, int height, Player target, String spritePath) {
        super(x, y, width, height, target);
        BufferedImage img = null;
        try {
            img = ImageIO.read(new File(spritePath));
        } catch (IOException e) {
            System.err.println("Could not load Trogdor sprite: " + spritePath);
            e.printStackTrace();
        }
        this.spriteImage = img;
    }

    /**
     * Constructs Trogdor at the given position who pursues {@code target}, using a
     * distinctive placeholder shape instead of an image sprite.
     *
     * @param x      starting x coordinate (top-left corner)
     * @param y      starting x coordinate (top-left corner)
     * @param width  bounding-box width in pixels
     * @param height bounding-box height in pixels
     * @param target the player to follow
     */
    public Trogdor(double x, double y, int width, int height, Player target) {
        super(x, y, width, height, target);
        this.spriteImage = null;
    }

    /**
     * Advances Trogdor one tick. Moves directly toward the target player's center
     * at {@link Constants#TROGDOR_SPEED} pixels per tick. Unlike a regular enemy,
     * he intentionally never updates his facing angle, so he stays upright.
     */
    @Override
    public void update() {
        Player target = getTarget();
        if (target != null) {
            double dx = target.getCenterX() - getCenterX();
            double dy = target.getCenterY() - getCenterY();
            double magnitude = Math.sqrt(dx * dx + dy * dy);
            if (magnitude > 0) {
                setVelocity((dx / magnitude) * Constants.TROGDOR_SPEED,
                        (dy / magnitude) * Constants.TROGDOR_SPEED);
            } else {
                stopMoving();
            }
        } else {
            stopMoving();
        }

        // Apply velocity to position via Entity.update(), deliberately skipping
        // Enemy.update()'s facing logic so Trogdor does not rotate.
        move();
    }

    /**
     * Draws Trogdor upright at its current position. No rotation is applied,
     * regardless of travel direction. When no sprite image is present, a bold
     * placeholder body is drawn so he remains clearly distinguishable.
     *
     * @param g      the graphics context
     * @param x      the x coordinate to draw at (top-left of the bounding box)
     * @param y      the y coordinate to draw at (top-left of the bounding box)
     * @param frameW the current panel width (unused)
     * @param frameH the current panel height (unused)
     */
    @Override
    public void draw(Graphics2D g, double x, double y, int frameW, int frameH) {
        if (spriteImage == null) {
            drawTrogdorPlaceholder(g, x, y);
        } else {
            g.drawImage(spriteImage, (int) x, (int) y, getWidth(), getHeight(), null);
        }
    }

    /**
     * Renders a simple dragon-like placeholder so a spriteless Trogdor is still
     * visible and unmistakably different from a regular enemy.
     *
     * @param g the graphics context
     * @param x top-left x of the bounding box
     * @param y top-left y of the bounding box
     */
    private void drawTrogdorPlaceholder(Graphics2D g, double x, double y) {
        int w = getWidth();
        int h = getHeight();
        Color prev = g.getColor();
        // Fiery orange body.
        g.setColor(new Color(220, 90, 20));
        g.fillRect((int) x, (int) y, w, h);
        // Dark outline so he reads as a distinct, larger threat.
        g.setColor(new Color(90, 20, 0));
        g.drawRect((int) x, (int) y, w, h);
        // Two simple "eyes" near the top.
        g.setColor(Color.WHITE);
        int eye = Math.max(4, w / 8);
        g.fillRect((int) (x + w * 0.25), (int) (y + h * 0.25), eye, eye);
        g.fillRect((int) (x + w * 0.60), (int) (y + h * 0.25), eye, eye);
        g.setColor(prev);
    }
}
