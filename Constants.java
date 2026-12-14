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
    public static final double PLAYER_SPEED = 6.5;

    /** Default player bounding-box width and height in pixels. */
    public static final int PLAYER_SIZE = 50;

    /**
     * Number of pixels by which the player's collision hitbox is shrunk on each
     * side relative to its drawn sprite. A small inset makes grazes against
     * enemies feel fairer (the sprite can slightly overlap without dying) while
     * still keeping the hitbox essentially true to the player's body.
     */
    public static final int PLAYER_HITBOX_INSET = 9;

    /**
     * How long, in milliseconds, the player must remain continuously overlapping
     * an enemy before the run actually ends. A brief grace window means a single
     * lucky frame of contact does not instantly kill; the player only dies if the
     * collision is sustained for at least this long.
     */
    public static final int PLAYER_DEATH_GRACE_MS = 35;

    /**
     * Master switch for the debug invincibility cheat. When {@code true}, the
     * player can press the {@code I} key to toggle invincibility on and off in
     * any level (an invincible player never dies from enemy contact). When
     * {@code false}, the {@code I} key does nothing and the cheat is fully
     * disabled regardless of any prior toggle state.
     */
    public static final boolean ENABLE_INVINCIBILITY = true;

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
    // Spawn-edge indicator (telegraph of the NEXT enemy)
    // ---------------------------------------------------------------

    /**
     * Inset, in pixels, from the panel edge at which the incoming-spawn
     * indicator (a small chevron) is drawn. Keeping it slightly inside the
     * visible border makes the marker legible without covering the arena edge.
     */
    public static final int SPAWN_INDICATOR_INSET = 22;

    /**
     * Overall size, in pixels, of the incoming-spawn indicator chevron (its
     * width measured across the edge and its depth pointing into the arena).
     */
    public static final int SPAWN_INDICATOR_SIZE = 26;

    /**
     * Pulse frequency, in cycles per second, of the incoming-spawn indicator.
     * The chevron throbs in brightness at this rate to draw the eye toward the
     * edge the next enemy will enter from.
     */
    public static final double SPAWN_INDICATOR_PULSE_HZ = 2.5;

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

    // ---------------------------------------------------------------
    // DvdEnemy (purple, non-rotating, DVD-screensaver bouncer)
    // ---------------------------------------------------------------

    /**
     * Delay, in milliseconds, after a run begins before the first purple
     * "DVD" enemy spawns. Unlike {@link #ENEMY_SPAWN_INTERVAL_MS} enemies, the
     * DVD bouncer does not appear immediately; it waits out this warmup so early
     * runs stay focused on the chasing red enemies.
     */
    public static final int DVD_SPAWN_START_DELAY_MS = 29000;

    /** Interval, in milliseconds, between DVD-enemy spawns once they begin. */
    public static final int DVD_SPAWN_INTERVAL_MS = 4000;

    /**
     * Movement speed, in pixels per tick, of a DVD enemy. Because it bounces
     * elastically off the arena walls its speed stays constant forever; only its
     * direction changes on each wall hit.
     */
    public static final double DVD_ENEMY_SPEED = 3.5;

    /**
     * Launch angle, in degrees, of a DVD enemy relative to the horizontal axis.
     * The magnitude of this angle fixes the diagonal slope of the bounce path;
     * {@link GamePanel} picks the component signs so the enemy always enters the
     * arena from whichever edge it spawned behind.
     */
    public static final double DVD_ENEMY_ANGLE_DEG = 30.0;

    // ---------------------------------------------------------------
    // Burnination: explosions and gold tokens
    // ---------------------------------------------------------------

    /**
     * How long, in milliseconds, the fiery explosion plays after Trogdor destroys
     * an enemy. Kept short so the burst reads as a quick "pop" rather than a lingering
     * fireball.
     */
    public static final int EXPLOSION_DURATION_MS = 320;

    /** Maximum radius (in pixels) the explosion circle expands to before fading out. */
    public static final int EXPLOSION_MAX_RADIUS = 42;

    /** Bounding-box width and height in pixels of a dropped gold token. */
    public static final int TOKEN_SIZE = 22;

    /**
     * Vertical bob amplitude (in pixels) applied to a resting token so dropped
     * coins shimmer slightly and read as collectible pickups.
     */
    public static final int TOKEN_BOB_AMPLITUDE = 3;

    /**
     * Total lifetime, in milliseconds, that an uncollected token lingers before
     * {@link GamePanel} automatically removes it. The token's white flash speeds
     * up as it approaches this deadline, giving the player a visual countdown.
     */
    public static final int TOKEN_LIFETIME_MS = 6000;

    /**
     * White-flash frequency (cycles per second) at the moment a token spawns.
     * Kept low so the early flash reads as a slow, gentle pulse.
     */
    public static final double TOKEN_FLASH_START_HZ = 1.0;

    // ---------------------------------------------------------------
    // Dash
    // ---------------------------------------------------------------

    /**
     * Number of {@link Token}s the player must collect to fill the dash meter.
     * Each collected token adds one charge; once the count reaches this value the
     * meter is full and the player can press SPACE to dash. The meter empties on
     * each dash, so the player must collect {@code DASH_TOKENS_TO_FILL} more
     * tokens to dash again.
     */
    public static final int DASH_TOKENS_TO_FILL = 5;

    /**
     * How long, in milliseconds, the glowing trail left behind by a dash lingers
     * and fades out. Kept very short so the dash reads as a quick, snappy streak
     * rather than a slow comet tail.
     */
    public static final int DASH_TRAIL_DURATION_MS = 220;

    /**
     * White-flash frequency (cycles per second) at the instant a token expires.
     * Much higher than {@link #TOKEN_FLASH_START_HZ}; the frequency ramps
     * linearly across {@link #TOKEN_LIFETIME_MS} so the blink accelerates from a
     * slow pulse into a rapid strobe right before the token disappears.
     */
    public static final double TOKEN_FLASH_END_HZ = 12.0;
}
