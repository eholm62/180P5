/**
 * LevelConfig class
 * Immutable bundle of the tunable spawn and win parameters that define a single
 * game mode. The base game previously hard-coded infinite-mode timings in
 * {@link Constants}; introducing a per-level configuration lets {@link GamePanel}
 * drive basic-enemy cadence, Trogdor's arrival, the optional DVD-bouncer
 * spawner, and a win threshold purely from data.
 *
 * <p>A configuration with {@code tokensToWin == 0} never ends in victory, which
 * is how endless {@link #INFINITE} mode behaves.</p>
 *
 * @author Purdue CS
 * @version December 14, 2026
 */
public final class LevelConfig {

    /** Interval, in milliseconds, between ordinary (chasing) enemy spawns. */
    private final int enemySpawnIntervalMs;

    /**
     * Delay, in milliseconds, after the run begins before Trogdor appears. A
     * value of {@code 0} means Trogdor never spawns for this level.
     */
    private final int trogdorDelayMs;

    /** When true, the delayed DVD-bouncer spawner is armed for this level. */
    private final boolean dvdEnabled;

    /** Delay, in milliseconds, after the run begins before the first DVD bouncer. */
    private final int dvdStartDelayMs;

    /** Interval, in milliseconds, between DVD-bouncer spawns once they begin. */
    private final int dvdSpawnIntervalMs;

    /**
     * Number of Burnination Tokens that must be collected to win the level. A
     * value of {@code 0} disables the win condition (endless mode).
     */
    private final int tokensToWin;

    /**
     * Constructs a level configuration.
     *
     * @param enemySpawnIntervalMs ordinary enemy spawn interval in milliseconds
     * @param trogdorDelayMs       Trogdor arrival delay (0 to disable)
     * @param dvdEnabled           whether the DVD-bouncer spawner is active
     * @param dvdStartDelayMs      DVD warmup delay before the first bouncer
     * @param dvdSpawnIntervalMs   DVD spawn interval once spawning begins
     * @param tokensToWin          tokens required to win (0 for endless)
     */
    public LevelConfig(int enemySpawnIntervalMs, int trogdorDelayMs, boolean dvdEnabled,
                       int dvdStartDelayMs, int dvdSpawnIntervalMs, int tokensToWin) {
        this.enemySpawnIntervalMs = enemySpawnIntervalMs;
        this.trogdorDelayMs = trogdorDelayMs;
        this.dvdEnabled = dvdEnabled;
        this.dvdStartDelayMs = dvdStartDelayMs;
        this.dvdSpawnIntervalMs = dvdSpawnIntervalMs;
        this.tokensToWin = tokensToWin;
    }

    /**
     * Level 1: slow basics (every 3s), a quick Trogdor (after 5s), no DVD
     * bouncers; collect 15 tokens to win.
     */
    public static final LevelConfig LEVEL_1 =
            new LevelConfig(3000, 5000, false, 0, 0, 15);

    /**
     * Level 2: faster basics (every 2s), Trogdor after 10s, no DVD bouncers;
     * collect 20 tokens to win.
     */
    public static final LevelConfig LEVEL_2 =
            new LevelConfig(2000, 10000, false, 0, 0, 20);

    /**
     * Level 3: basics every 2s, Trogdor after 15s, DVD bouncers every 4s
     * beginning after 29s (matching infinite mode); collect 40 tokens to win.
     */
    public static final LevelConfig LEVEL_3 =
            new LevelConfig(2000, 15000, true, 29000, 4000, 40);

    /**
     * Endless mode: basics every 2s, Trogdor after 15s, DVD bouncers every 4s
     * beginning after 29s; there is no win threshold. Timings mirror the
     * original hard-coded infinite behavior.
     */
    public static final LevelConfig INFINITE =
            new LevelConfig(Constants.ENEMY_SPAWN_INTERVAL_MS, Constants.TROGDOR_SPAWN_DELAY_MS,
                    true, Constants.DVD_SPAWN_START_DELAY_MS, Constants.DVD_SPAWN_INTERVAL_MS, 0);

    /** @return the ordinary enemy spawn interval in milliseconds */
    public int getEnemySpawnIntervalMs() {
        return enemySpawnIntervalMs;
    }

    /** @return the Trogdor arrival delay (0 to disable) in milliseconds */
    public int getTrogdorDelayMs() {
        return trogdorDelayMs;
    }

    /** @return true when the DVD-bouncer spawner should be armed */
    public boolean isDvdEnabled() {
        return dvdEnabled;
    }

    /** @return the DVD warmup delay before the first bouncer, in milliseconds */
    public int getDvdStartDelayMs() {
        return dvdStartDelayMs;
    }

    /** @return the DVD spawn interval, in milliseconds */
    public int getDvdSpawnIntervalMs() {
        return dvdSpawnIntervalMs;
    }

    /** @return tokens required to win (0 for endless) */
    public int getTokensToWin() {
        return tokensToWin;
    }
}
