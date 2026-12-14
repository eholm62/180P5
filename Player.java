import javax.imageio.ImageIO;
import java.awt.*;
import java.awt.event.KeyEvent;
import java.awt.geom.AffineTransform;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;
import java.awt.geom.Rectangle2D;
import java.util.HashSet;
import java.util.Set;

/**
 * Player class
 * Represents the user-controlled player entity. Handles WASD keyboard input,
 * normalizes diagonal movement, and constrains the player to stay within the
 * screen bounds. Renders its sprite upright, ignoring the inherited angle field.
 *
 * @author Elliot Holmes + Qwen3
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

    // --- Mouse-follow control state ---

    /** True while the left mouse button is held down over the panel. */
    private boolean mouseDown;

    /** Current mouse x coordinate, in panel coordinates. */
    private int mouseX;

    /** Current mouse y coordinate, in panel coordinates. */
    private int mouseY;

    /**
     * Distance, in pixels, within which the player stops nudging toward the mouse
     * (a dead zone so it does not jitter once it reaches the cursor).
     */
    private static final double MOUSE_DEAD_ZONE = 4.0;

    // --- Dash control state ---

    /**
     * Current dash charge, measured in collected tokens. Rises by one each time
     * the player picks up a {@link Token} (capped at
     * {@link Constants#DASH_TOKENS_TO_FILL}) and resets to zero on a successful
     * dash. When it reaches the cap the dash is "ready" and SPACE can be pressed.
     */
    private int dashCharge;

    // --- Invincibility (debug) state ---

    /**
     * When {@code true}, the player is invincible and cannot die from enemy
     * contact. Toggled with the {@code I} key (see {@link GamePanel}); its effect
     * is gated by {@link Constants#ENABLE_INVINCIBILITY}. Defaults to {@code false}.
     */
    private boolean invincible;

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
     * Forgets every currently-held movement key. Used when the run is reset so a
     * key that was physically held down at the moment of death (whose release may
     * have been missed) cannot leave the player drifting after a retry.
     */
    public void clearHeldKeys() {
        keysDown.clear();
    }

    /**
     * Handles a mouse press. Call from the game panel's MouseListener. While the
     * left button is held, the player follows the cursor (see {@link #update()}).
     *
     * @param x the mouse x coordinate in panel space
     * @param y the mouse y coordinate in panel space
     */
    public void mousePressed(int x, int y) {
        this.mouseDown = true;
        this.mouseX = x;
        this.mouseY = y;
    }

    /**
     * Handles mouse motion while a button is held. Call from the panel's
     * MouseMotionListener so the follow target tracks the cursor.
     *
     * @param x the mouse x coordinate in panel space
     * @param y the mouse y coordinate in panel space
     */
    public void mouseDragged(int x, int y) {
        this.mouseX = x;
        this.mouseY = y;
    }

    /**
     * Handles a plain mouse move (no button held). Always records the latest
     * cursor position so that, when the left button is pressed, the player
     * chases wherever the mouse currently is rather than the spot that was
     * originally clicked. Following itself still only happens while the button
     * is held (see {@link #update()}); this just keeps the target fresh.
     *
     * @param x the mouse x coordinate in panel space
     * @param y the mouse y coordinate in panel space
     */
    public void mouseMoved(int x, int y) {
        this.mouseX = x;
        this.mouseY = y;
    }

    /**
     * Handles a mouse release. Call from the game panel's MouseListener. Stops the
     * mouse-follow behavior. Any plain mouse move (no button held) is intentionally
     * ignored so the player only follows while the button is clicked.
     *
     * @param x the mouse x coordinate in panel space
     * @param y the mouse y coordinate in panel space
     */
    public void mouseReleased(int x, int y) {
        this.mouseDown = false;
    }

    /**
     * Forgets the mouse-follow state. Used when the run is reset so a button that
     * was held down at the moment of death cannot leave the player chasing a stale
     * cursor position after a retry.
     */
    public void clearMouse() {
        this.mouseDown = false;
    }

    // ---------------------------------------------------------------
    // Dash
    // ---------------------------------------------------------------

    /**
     * Adds one charge to the dash meter, representing a freshly collected
     * {@link Token}. The charge never exceeds {@link Constants#DASH_TOKENS_TO_FILL},
     * so extra tokens collected while already full are simply ignored.
     */
    public void addDashCharge() {
        this.dashCharge = Math.min(Constants.DASH_TOKENS_TO_FILL, this.dashCharge + 1);
    }

    /**
     * Current dash charge, in tokens, clamped to {@code [0, }{@link
     * Constants#DASH_TOKENS_TO_FILL}{@code ]}. Used by the HUD to draw the
     * fill-level of the dash bar.
     *
     * @return the number of tokens currently stored in the dash meter
     */
    public int getDashCharge() {
        return this.dashCharge;
    }

    /**
     * Reports whether the dash meter is full and a dash can be triggered.
     *
     * @return {@code true} when {@link #getDashCharge()} has reached
     *         {@link Constants#DASH_TOKENS_TO_FILL}
     */
    public boolean isDashReady() {
        return this.dashCharge >= Constants.DASH_TOKENS_TO_FILL;
    }

    /**
     * Empties the dash meter. Used when the run is reset so a new run starts with
     * no charge banked.
     */
    public void resetDash() {
        this.dashCharge = 0;
    }

    // ---------------------------------------------------------------
    // Invincibility (debug)
    // ---------------------------------------------------------------

    /**
     * Flips the player's invincibility state. Has no effect when
     * {@link Constants#ENABLE_INVINCIBILITY} is {@code false}, so the cheat can be
     * disabled entirely from the constants file.
     */
    public void toggleInvincibility() {
        if (!Constants.ENABLE_INVINCIBILITY) {
            return;
        }
        this.invincible = !this.invincible;
    }

    /**
     * Reports whether the player is currently invincible. An invincible player is
     * not killed by enemy contact (see {@link GamePanel}).
     *
     * @return {@code true} while invincibility is active
     */
    public boolean isInvincible() {
        return this.invincible;
    }

    /**
     * Attempts to perform a dash: if the meter is full, teleports the player
     * directly to wherever the mouse currently is and returns a {@link DashTrail}
     * describing the traveled path. Because the relocation is instantaneous, the
     * player never occupies the points between its old and new positions, so it
     * cannot be struck by any enemy along the way. The target is clamped to keep
     * the player fully on screen. On success the meter is emptied.
     *
     * <p>If the meter is not full (or the player is not on a sized panel yet), this
     * does nothing and returns {@code null}.</p>
     *
     * @return a {@link DashTrail} for the caller to animate, or {@code null} if no
     *         dash occurred
     */
    public DashTrail tryDash() {
        if (!isDashReady()) {
            return null;
        }
        // Target center is the current mouse position, clamped so the whole sprite
        // lands on screen rather than hanging off an edge.
        double targetCenterX = Math.max(getWidth() / 2.0,
                Math.min(mouseX, panelWidth - getWidth() / 2.0));
        double targetCenterY = Math.max(getHeight() / 2.0,
                Math.min(mouseY, panelHeight - getHeight() / 2.0));

        double oldCenterX = getCenterX();
        double oldCenterY = getCenterY();

        // Snap instantly to the destination (no intermediate positions).
        setPosition(targetCenterX - getWidth() / 2.0, targetCenterY - getHeight() / 2.0);
        stopMoving();

        // Consume the charge.
        this.dashCharge = 0;

        return new DashTrail(oldCenterX, oldCenterY, targetCenterX, targetCenterY,
                Constants.DASH_TRAIL_DURATION_MS);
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

        boolean usingKeyboard = (dx != 0 || dy != 0);

        // If no keyboard keys are held but the mouse button is down, steer toward
        // the cursor instead (mouse-follow control).
        if (!usingKeyboard && mouseDown) {
            double mdx = mouseX - getCenterX();
            double mdy = mouseY - getCenterY();
            double mdist = Math.sqrt(mdx * mdx + mdy * mdy);
            if (mdist > MOUSE_DEAD_ZONE) {
                dx = (mdx / mdist) * SPEED;
                dy = (mdy / mdist) * SPEED;
            }
        }

        // Normalize diagonals so total speed is consistent. Keyboard input is
        // already unit-scaled; the mouse branch above supplies pre-scaled velocity.
        double magnitude = Math.sqrt(dx * dx + dy * dy);
        if (usingKeyboard && magnitude > 0) {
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
     * Returns a slightly smaller collision box than the drawn sprite, making the
     * player's hitbox more forgiving: the visible ducky can graze an enemy's edge
     * without an immediate hit, while the box still tracks the player's body. The
     * inset is {@link Constants#PLAYER_HITBOX_INSET} on every side.
     *
     * @return the inset player bounding box
     */
    @Override
    public Rectangle2D getBounds() {
        int inset = Math.max(0, Constants.PLAYER_HITBOX_INSET);
        int size = Math.max(1, getWidth() - inset * 2);
        return new Rectangle2D.Double(
                getX() + inset, getY() + inset, size, size);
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
