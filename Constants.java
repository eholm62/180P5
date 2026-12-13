/**
 * Constants class
 * Central store for tunable gameplay values shared across the game (player
 * speed, enemy speed, spawn behavior, sizes). Keeping these in one place makes
 * balancing the game straightforward and avoids magic numbers scattered through
 * the entity classes.
 *
 * @author Elliot Holmes + Qwen3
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
    public static final double PLAYER_SPEED = 6.0;

    /** Default player bounding-box width and height in pixels. */
    public static final int PLAYER_SIZE = 50;

    /**
     * Number of pixels by which the player's collision hitbox is shrunk on each
     * side relative to its drawn sprite. A small inset makes grazes against
     * enemies feel fairer (the sprite can slightly overlap without dying) while
     * still keeping the hitbox essentially true to the player's body.
     */
    public static final int PLAYER_HITBOX_INSET = 6;

    /**
     * How long, in milliseconds, the player must remain continuously overlapping
     * an enemy before the run actually ends. A brief grace window means a single
     * lucky frame of contact does not instantly kill; the player only dies if the
     * collision is sustained for at least this long.
     */
    public static final int PLAYER_DEATH_GRACE_MS = 50;

    // ---------------------------------------------------------------
    // Enemy
    // ---------------------------------------------------------------

    /**
     * Enemy movement speed in pixels per tick. Deliberately a bit slower than
     * {@link #PLAYER_SPEED} so the player can outrun pursuers.
     */
    public static final double ENEMY_SPEED = 3.0;

    /** Default enemy bounding-box width and height in pixels. */
    public static final int ENEMY_SIZE = 50;

    /** Interval, in milliseconds, between enemy spawns in infinite mode. */
    public static final int ENEMY_SPAWN_INTERVAL_MS = 2000;

    /**
     * Distance, in pixels, beyond each panel edge at which a newly spawned
     * enemy is placed (added to the enemy's own size) so it begins fully off
     * screen and walks into the arena.
     */
    public static final double ENEMY_SPAWN_MARGIN = 20.0;

    // ---------------------------------------------------------------
    // Trogdor (special one-time enemy)
    // ---------------------------------------------------------------

    /**
     * Delay, in milliseconds, after a run begins before Trogdor makes his single
     * appearance. He spawns only once per run (and is re-armed on reset), never
     * on a recurring interval.
     */
    public static final int TROGDOR_SPAWN_DELAY_MS = 15000;

    /**
     * Trogdor's movement speed in pixels per tick. Deliberately slower than
     * {@link #ENEMY_SPEED} so he lumbers toward the player rather than sprinting.
     */
    public static final double TROGDOR_SPEED = 2.5;

    /** Default Trogdor bounding-box width and height in pixels. */
    public static final int TROGDOR_SIZE = 80;
}
