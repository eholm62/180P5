import java.awt.*;
import java.awt.geom.Rectangle2D;

/**
 * Entity abstract class
 * Base class for all moving, collidable game objects (e.g. Player, Enemy).
 * Stores position, velocity, size, and facing direction, and provides
 * axis-aligned bounding box (AABB) collision helpers. Implements {@link Sprite}
 * so any Entity can be added directly to a {@link GamePanel}.
 *
 * Concrete subclasses must supply rendering by implementing {@link #draw} and
 * typically override {@link #update} to add custom behavior each tick.
 *
 * @author Elliot Holmes + Qwen3
 * @version April 10, 2026
 */
public abstract class Entity implements Sprite {

    // --- Position (top-left corner of the entity in panel coordinates) ---
    private double x;
    private double y;

    // --- Per-tick velocity ---
    private double velX;
    private double velY;

    // --- Size / collision hitbox dimensions ---
    private int width;
    private int height;

    // --- Facing direction, in degrees (0 = right, increases clockwise) ---
    private double angle;

    // --- Lifecycle flag, set by destroy() ---
    private boolean removed;

    /**
     * Constructs an Entity at the given position with the given size.
     *
     * @param x      starting x coordinate (top-left corner)
     * @param y      starting y coordinate (top-left corner)
     * @param width  bounding-box width in pixels
     * @param height bounding-box height in pixels
     */
    public Entity(double x, double y, int width, int height) {
        this.x = x;
        this.y = y;
        this.width = width;
        this.height = height;
        this.velX = 0;
        this.velY = 0;
        this.angle = 90;
        this.removed = false;
    }

    /**
     * Advances the entity one tick by applying its velocity to its position.
     * Subclasses should override this to add behavior and call {@code super.update()}
     * to keep movement working.
     */
    public void update() {
        move();
    }

    /**
     * Applies the entity's current velocity to its position. Split out from
     * {@link #update()} so subclasses (e.g. {@link Trogdor}) that customize their
     * movement can integrate position without running a parent's extra per-tick
     * behavior such as facing/rotation.
     */
    protected void move() {
        this.x += this.velX;
        this.y += this.velY;
    }

    /**
     * Marks this entity for removal from the game. The game loop should stop
     * updating/drawing entities once {@link #isRemoved()} returns {@code true}.
     */
    public void destroy() {
        this.removed = true;
    }

    // ---------------------------------------------------------------
    // Collision (axis-aligned bounding box)
    // ---------------------------------------------------------------

    /**
     * Returns this entity's collision rectangle in panel coordinates.
     * Override to provide a smaller/offset hitbox than the visual bounds.
     *
     * @return the current bounding box as a {@link Rectangle2D}
     */
    public Rectangle2D getBounds() {
        return new Rectangle2D.Double(this.x, this.y, this.width, this.height);
    }

    /**
     * Reports whether this entity's bounding box overlaps another entity's.
     *
     * @param other the entity to test against (may be {@code null})
     * @return {@code true} if the two bounding boxes intersect
     */
    public boolean collidesWith(Entity other) {
        if (other == null) {
            return false;
        }
        return this.getBounds().intersects(other.getBounds());
    }

    /**
     * Reports whether a point lies inside this entity's bounding box.
     *
     * @param px the x coordinate to test
     * @param py the y coordinate to test
     * @return {@code true} if the point is within the bounds
     */
    public boolean contains(double px, double py) {
        return this.getBounds().contains(px, py);
    }

    // ---------------------------------------------------------------
    // Position getters / setters
    // ---------------------------------------------------------------

    @Override
    public double getX() {
        return this.x;
    }

    @Override
    public double getY() {
        return this.y;
    }

    public void setX(double x) {
        this.x = x;
    }

    public void setY(double y) {
        this.y = y;
    }

    /**
     * Moves the entity to an absolute position in a single call.
     *
     * @param x the new x coordinate
     * @param y the new y coordinate
     */
    public void setPosition(double x, double y) {
        this.x = x;
        this.y = y;
    }

    // ---------------------------------------------------------------
    // Velocity getters / setters
    // ---------------------------------------------------------------

    public double getVelX() {
        return this.velX;
    }

    public double getVelY() {
        return this.velY;
    }

    public void setVelX(double velX) {
        this.velX = velX;
    }

    public void setVelY(double velY) {
        this.velY = velY;
    }

    public void setVelocity(double velX, double velY) {
        this.velX = velX;
        this.velY = velY;
    }

    /**
     * Adds to the current velocity, useful for accumulating input or forces.
     *
     * @param dvx change in x velocity
     * @param dvy change in y velocity
     */
    public void addVelocity(double dvx, double dvy) {
        this.velX += dvx;
        this.velY += dvy;
    }

    /**
     * Instantly stops all movement by zeroing both velocity components.
     */
    public void stopMoving() {
        this.velX = 0;
        this.velY = 0;
    }

    // ---------------------------------------------------------------
    // Size getters / setters
    // ---------------------------------------------------------------

    public int getWidth() {
        return this.width;
    }

    public int getHeight() {
        return this.height;
    }

    public void setSize(int width, int height) {
        this.width = width;
        this.height = height;
    }

    // ---------------------------------------------------------------
    // State getters / setters
    // ---------------------------------------------------------------

    /**
     * Reports whether this entity has been destroyed and should be removed
     * from the game loop.
     *
     * @return {@code true} once {@link #destroy()} has been called
     */
    public boolean isRemoved() {
        return this.removed;
    }

    /**
     * Returns the direction this entity is facing, in degrees where 0 points to
     * the right (positive x) and values increase clockwise.
     *
     * @return the facing angle in degrees
     */
    public double getAngle() {
        return this.angle;
    }

    /**
     * Sets the facing angle. The value is normalized to the range [0, 360).
     *
     * @param angle the facing angle in degrees (0 = right, increases clockwise)
     */
    public void setAngle(double angle) {
        double normalized = angle % 360;
        if (normalized < 0) {
            normalized += 360;
        }
        this.angle = normalized;
    }

    /**
     * Convenience that points the entity's facing angle along a velocity vector.
     * If the vector has zero length the facing is left unchanged.
     *
     * @param vx x component of movement
     * @param vy y component of movement
     */
    public void updateFacingFromVelocity(double vx, double vy) {
        if (vx == 0 && vy == 0) {
            return;
        }
        setAngle(Math.toDegrees(Math.atan2(vy, vx)));
    }

    /**
     * Returns the horizontal center of the entity's bounding box.
     *
     * @return center x coordinate
     */
    public double getCenterX() {
        return this.x + this.width / 2.0;
    }

    /**
     * Returns the vertical center of the entity's bounding box.
     *
     * @return center y coordinate
     */
    public double getCenterY() {
        return this.y + this.height / 2.0;
    }

    /**
     * Returns the straight-line distance from this entity's center to another's.
     * Handy for AI such as "follow the player" or aggro ranges.
     *
     * @param other the entity to measure to (may be {@code null})
     * @return the Euclidean distance between centers, or {@link Double#MAX_VALUE}
     *         if {@code other} is {@code null}
     */
    public double distanceTo(Entity other) {
        if (other == null) {
            return Double.MAX_VALUE;
        }
        double dx = this.getCenterX() - other.getCenterX();
        double dy = this.getCenterY() - other.getCenterY();
        return Math.sqrt(dx * dx + dy * dy);
    }

    /**
     * Renders the entity. Subclasses implement this using their own {@link Sprite}
     * or drawing logic, typically honoring {@link #getX()} and {@link #getY()}.
     *
     * @param g       the graphics context to draw on
     * @param x       the x coordinate to draw at
     * @param y       the y coordinate to draw at
     * @param frameW  the width of the current frame/panel
     * @param frameH  the height of the current frame/panel
     */
    @Override
    public abstract void draw(Graphics2D g, double x, double y, int frameW, int frameH);
}
