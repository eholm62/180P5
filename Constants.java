/**
 * Constants class
 * Central store for tunable gameplay values shared across the game (player
 * speed, enemy speed, spawn behavior, sizes). Keeping these in one place makes
 * balancing the game straightforward and avoids magic numbers scattered through
 * the entity classes.
 *
 * @author Elliot Holmes + Qwen3.0
 * @version December 12, 2026
 */
public final class Constants {

    /** Private constructor prevents instantiation of this utility class. */
    private Constants() {
    }

    // ---------------------------------------------------------------
    // Player
    // ---------------------------------------------------------------

    /** Player movement speed in pixels per tick. */
    public static final double PLAYER_SPEED = 5.5;

    /** Default player bounding-box width and height in pixels. */
    public static final int PLAYER_SIZE = 50;

    // ---------------------------------------------------------------
    // Enemy
    // ---------------------------------------------------------------

    /**
     * Enemy movement speed in pixels per tick. Deliberately a bit slower than
     * {@link #PLAYER_SPEED} so the player can outrun pursuers.
     */
    public static final double ENEMY_SPEED = 3.5;

    /** Default enemy bounding-box width and height in pixels. */
    public static final int ENEMY_SIZE = 50;

    /** Interval, in milliseconds, between enemy spawns in infinite mode. */
    public static final int ENEMY_SPAWN_INTERVAL_MS = 2000;

    /**
     * Minimum distance, in pixels, an enemy must spawn from the player's
     * center. Prevents enemies appearing on top of the player.
     */
    public static final double MIN_SPAWN_RADIUS = 150.0;
}
