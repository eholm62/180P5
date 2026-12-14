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
 * @author Elliot Holmes + Qwen3
 * @version December 12, 2026
 */
public class Enemy extends Entity {

    /** The player this enemy chases. */
    private final Player target;

    /**
     * Returns the player this enemy pursues. Exposed to subclasses (e.g.
     * {@link Trogdor}) that reimplement {@link #update()} and need the target.
     *
     * @return the chased player (may be {@code null})
     */
    protected Player getTarget() {
        return this.target;
    }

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
     * Draws the enemy sprite at its current position, rotated so that its bottom
     * edge always points toward the player (i.e. along its current direction of
     * travel). The facing angle maintained by {@link #updateFacingFromVelocity}
     * aligns the sprite's right edge with the direction of travel, so we apply an
     * additional 90-degree counterclockwise offset to bring the bottom edge to
     * face the player instead. The rotation is performed about the sprite's
     * center. When no sprite image is present, a placeholder square is drawn.
     *
     * @param g      the graphics context
     * @param x      the x coordinate to draw at (top-left of the bounding box)
     * @param y      the y coordinate to draw at (top-left of the bounding box)
     * @param frameW the current panel width (unused)
     * @param frameH the current panel height (unused)
     */
    @Override
    public void draw(Graphics2D g, double x, double y, int frameW, int frameH) {
        AffineTransform original = g.getTransform();

        // Rotate about the sprite's center. The facing angle points the sprite's
        // right edge toward the player; subtracting 90 degrees rotates the sprite
        // counterclockwise so its bottom edge faces the player instead.
        double cx = x + getWidth() / 2.0;
        double cy = y + getHeight() / 2.0;
        g.rotate(Math.toRadians(getAngle() - 90), cx, cy);

        if (spriteImage == null) {
            // Fallback placeholder so imageless enemies remain visible.
            drawPlaceholder(g, x, y);
        } else {
            g.drawImage(spriteImage, (int) x, (int) y, getWidth(), getHeight(), null);
        }

        g.setTransform(original);
    }

    /**
     * Renders a placeholder enemy that is visually identical to {@link Trogdor}'s
     * simple face — a fiery orange square body with a dark outline and two white
     * square eyes near the top — with one addition: an angry mouth built entirely
     * from rectangles. Everything is drawn with plain rectangles (no rounded
     * corners, ovals, or antialiasing) so the enemy stays stylistically consistent
     * with Trogdor.
     *
     * @param g the graphics context (already rotated to the facing angle)
     * @param x top-left x of the bounding box
     * @param y top-left y of the bounding box
     */
    protected void drawPlaceholder(Graphics2D g, double x, double y) {
        int w = getWidth();
        int h = getHeight();
        Color prev = g.getColor();
        // Fiery red square body (overridable so subclasses can recolor it).
        g.setColor(getPlaceholderBodyColor());
        g.fillRect((int) x, (int) y, w, h);
        // Dark outline so it reads as a distinct, hostile square.
        g.setColor(new Color(90, 20, 0));
        g.drawRect((int) x, (int) y, w, h);
        // Two simple square eyes near the top, identical to Trogdor.
        g.setColor(Color.WHITE);
        int eye = Math.max(4, w / 8);
        g.fillRect((int) (x + w * 0.25), (int) (y + h * 0.25), eye, eye);
        g.fillRect((int) (x + w * 0.60), (int) (y + h * 0.25), eye, eye);

        // The one simple addition: an angry, gritted-teeth mouth, made only of
        // rectangles. A dark rectangle forms the open snarl and small white
        // squares hang from it like bared teeth.
        int mouthW = Math.max(6, (int) (w * 0.40));
        int mouthH = Math.max(3, h / 12);
        int mouthX = (int) (x + w * 0.5 - mouthW / 2.0);
        int mouthY = (int) (y + h * 0.58);
        g.setColor(new Color(20, 20, 20));
        g.fillRect(mouthX, mouthY, mouthW, mouthH);
        // Bared teeth: a row of small white squares along the top of the mouth.
        g.setColor(Color.WHITE);
        int toothW = Math.max(2, mouthW / 5);
        int toothH = Math.max(2, mouthH / 2);
        for (int tx = mouthX; tx + toothW <= mouthX + mouthW; tx += toothW * 2) {
            g.fillRect(tx, mouthY, toothW, toothH);
        }

        g.setColor(prev);
    }

    /**
     * Returns the fill color of the placeholder square's body. The base enemy is
     * fiery red; subclasses (e.g. {@link DvdEnemy}) override this to recolor just
     * the body while keeping the identical outline, eyes, and mouth so every
     * placeholder reads as the same creature in a different hue.
     *
     * @return the body fill color
     */
    protected Color getPlaceholderBodyColor() {
        return new Color(200, 20, 20);
    }
}
