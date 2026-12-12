import javax.imageio.ImageIO;
import java.awt.*;
import java.awt.event.KeyEvent;
import java.awt.geom.AffineTransform;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;
import java.util.HashSet;
import java.util.Set;

/**
 * Player class
 * Represents the user-controlled player entity. Handles WASD keyboard input,
 * normalizes diagonal movement, and constrains the player to stay within the
 * screen bounds. Renders its sprite upright, ignoring the inherited angle field.
 *
 * @author Elliot Holmes + Qwen3.0
 * @version December 12, 2026
 */
public class Player extends Entity {

    /** Movement speed in pixels per tick, sourced from {@link Constants}. */
    private static final double SPEED = Constants.PLAYER_SPEED;

    /** Set of currently-held key codes for movement. */
    private final Set<Integer> keysDown;

    /** The sprite image to render. */
    private final BufferedImage spriteImage;

    /** Cached panel dimensions for bounds clamping. */
    private int panelWidth;
    private int panelHeight;

    /**
     * Constructs a Player at the given position.
     *
     * @param x       starting x coordinate (top-left corner)
     * @param y       starting y coordinate (top-left corner)
     * @param width   bounding-box width in pixels
     * @param height  bounding-box height in pixels
     * @param spritePath path to the PNG image to use as the player's sprite
     */
    public Player(double x, double y, int width, int height, String spritePath) {
        super(x, y, width, height);
        this.keysDown = new HashSet<>();
        this.panelWidth = (int) (x + width + 800);
        this.panelHeight = (int) (y + height + 600);

        BufferedImage img = null;
        try {
            img = ImageIO.read(new File(spritePath));
        } catch (IOException e) {
            System.err.println("Could not load player sprite: " + spritePath);
            e.printStackTrace();
        }
        this.spriteImage = img;
    }

    /**
     * Handles a key press event. Call from the game panel's KeyListener.
     *
     * @param keyCode the KeyEvent code of the pressed key
     */
    public void keyPressed(int keyCode) {
        if (keyCode == KeyEvent.VK_W || keyCode == KeyEvent.VK_A
                || keyCode == KeyEvent.VK_S || keyCode == KeyEvent.VK_D) {
            keysDown.add(keyCode);
        }
    }

    /**
     * Handles a key release event. Call from the game panel's KeyListener.
     *
     * @param keyCode the KeyEvent code of the released key
     */
    public void keyReleased(int keyCode) {
        keysDown.remove(keyCode);
    }

    /**
     * Advances the player one tick. Reads held keys to compute a velocity
     * direction (normalized for diagonals), applies it, and clamps the
     * position so the player stays on screen.
     */
    @Override
    public void update() {
        // Determine raw input direction
        double dx = 0;
        double dy = 0;

        if (keysDown.contains(KeyEvent.VK_W)) {
            dy -= 1;
        }
        if (keysDown.contains(KeyEvent.VK_S)) {
            dy += 1;
        }
        if (keysDown.contains(KeyEvent.VK_A)) {
            dx -= 1;
        }
        if (keysDown.contains(KeyEvent.VK_D)) {
            dx += 1;
        }

        // Normalize diagonals so total speed is consistent
        double magnitude = Math.sqrt(dx * dx + dy * dy);
        if (magnitude > 0) {
            dx = (dx / magnitude) * SPEED;
            dy = (dy / magnitude) * SPEED;
        }

        setVelocity(dx, dy);

        // Call parent to apply velocity to position
        super.update();

        // Clamp to screen bounds so the player cannot move off screen
        double clampedX = Math.max(0, Math.min(getX(), panelWidth - getWidth()));
        double clampedY = Math.max(0, Math.min(getY(), panelHeight - getHeight()));
        setPosition(clampedX, clampedY);
    }

    /**
     * Draws the player sprite at its current position. The sprite is always
     * rendered upright — the inherited angle/orientation is intentionally ignored.
     *
     * @param g      the graphics context
     * @param x      the x coordinate to draw at
     * @param y      the y coordinate to draw at
     * @param frameW the current panel width (used for bounds clamping)
     * @param frameH the current panel height (used for bounds clamping)
     */
    @Override
    public void draw(Graphics2D g, double x, double y, int frameW, int frameH) {
        // Cache panel dimensions for use in update()
        this.panelWidth = frameW;
        this.panelHeight = frameH;

        if (spriteImage == null) {
            return;
        }

        // Save the current transform, draw upright (no rotation), restore
        AffineTransform original = g.getTransform();
        g.drawImage(spriteImage, (int) x, (int) y, getWidth(), getHeight(), null);
        g.setTransform(original);
    }
}
