import javax.imageio.ImageIO;
import java.awt.*;
import java.awt.geom.AffineTransform;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;

/**
 * Enemy class
 * Represents an AI-controlled hostile entity that relentlessly pursues the
 * {@link Player}. Each tick it recomputes a direct line toward the player's
 * center and moves along it at {@link Constants#ENEMY_SPEED} pixels per tick,
 * with no momentum or prediction. It performs no special behavior on collision
 * yet; the parent {@link Entity} already exposes {@code collidesWith} helpers.
 *
 * @author Elliot Holmes + Qwen3.0
 * @version December 12, 2026
 */
public class Enemy extends Entity {

    /** The player this enemy chases. */
    private final Player target;

    /** The sprite image to render. */
    private final BufferedImage spriteImage;

    /**
     * Constructs an Enemy at the given position that pursues {@code target}.
     *
     * @param x          starting x coordinate (top-left corner)
     * @param y          starting y coordinate (top-left corner)
     * @param width      bounding-box width in pixels
     * @param height     bounding-box height in pixels
     * @param target     the player to follow
     * @param spritePath path to the PNG image to use as the enemy's sprite
     */
    public Enemy(double x, double y, int width, int height, Player target, String spritePath) {
        super(x, y, width, height);
        this.target = target;

        BufferedImage img = null;
        try {
            img = ImageIO.read(new File(spritePath));
        } catch (IOException e) {
            System.err.println("Could not load enemy sprite: " + spritePath);
            e.printStackTrace();
        }
        this.spriteImage = img;
    }

    /**
     * Constructs an Enemy at the given position that pursues {@code target},
     * using a simple placeholder shape instead of an image sprite.
     *
     * @param x      starting x coordinate (top-left corner)
     * @param y      starting y coordinate (top-left corner)
     * @param width  bounding-box width in pixels
     * @param height bounding-box height in pixels
     * @param target the player to follow
     */
    public Enemy(double x, double y, int width, int height, Player target) {
        super(x, y, width, height);
        this.target = target;
        this.spriteImage = null;
    }

    /**
     * Advances the enemy one tick. Moves directly toward the target player's
     * center at a constant speed (no acceleration, momentum, or prediction),
     * then defers to {@link Entity#update()} to apply the velocity.
     */
    @Override
    public void update() {
        if (target != null) {
            double dx = target.getCenterX() - getCenterX();
            double dy = target.getCenterY() - getCenterY();
            double magnitude = Math.sqrt(dx * dx + dy * dy);
            if (magnitude > 0) {
                double vx = (dx / magnitude) * Constants.ENEMY_SPEED;
                double vy = (dy / magnitude) * Constants.ENEMY_SPEED;
                setVelocity(vx, vy);
                updateFacingFromVelocity(vx, vy);
            } else {
                stopMoving();
            }
        } else {
            stopMoving();
        }

        super.update();
    }

    /**
     * Draws the enemy sprite at its current position. The sprite is rendered
     * upright; the inherited facing angle is intentionally ignored for now.
     *
     * @param g      the graphics context
     * @param x      the x coordinate to draw at
     * @param y      the y coordinate to draw at
     * @param frameW the current panel width (unused)
     * @param frameH the current panel height (unused)
     */
    @Override
    public void draw(Graphics2D g, double x, double y, int frameW, int frameH) {
        if (spriteImage == null) {
            // Fallback placeholder so imageless enemies remain visible.
            g.setColor(new Color(180, 40, 40));
            g.fillRect((int) x, (int) y, getWidth(), getHeight());
            return;
        }

        AffineTransform original = g.getTransform();
        g.drawImage(spriteImage, (int) x, (int) y, getWidth(), getHeight(), null);
        g.setTransform(original);
    }
}
