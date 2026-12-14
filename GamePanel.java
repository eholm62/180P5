import javax.swing.*;
import java.awt.*;
import java.awt.event.ActionEvent;
import java.awt.event.KeyEvent;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import java.util.function.Consumer;

/**
 * GamePanel class
 * A class that extends JPanel
 * Constructor sets background color, initializes the sprite array, and starts an animation timer
 *
 * <p>Beyond rendering and advancing every {@link Entity}, this panel owns the
 * collision rules: enemies push one another apart so they never occupy the same
 * space, and any enemy touching the player ends the game (firing the optional
 * {@link #setOnGameOver(Consumer) game-over callback} so the host can switch to
 * a game-over screen).</p>
 *
 * @author Purdue CS
 * @version December 12, 2026
 */

class GamePanel extends JPanel {
    // A list that contains the sprites to be animated
    private final ArrayList<Sprite> sprites;

    // Reference to the player, used as the spawn reference for enemies
    private Player player;

    // Source of randomness for enemy spawn placement
    private final Random random = new Random();

    // Timer that periodically spawns enemies in infinite mode
    private Timer spawnTimer;

    // One-shot timer that summons Trogdor a fixed delay after a run begins
    private Timer trogdorSpawnTimer;

    // True once Trogdor has appeared during the current run (he spawns only once)
    private boolean trogdorSpawned;

    // Short-lived fiery bursts left where Trogdor destroys an enemy. These are
    // purely cosmetic and live outside the main sprite list.
    private final ArrayList<Explosion> explosions = new ArrayList<>();

    // Short-lived glowing streaks left along the path of a player dash. Like the
    // explosions, these are purely cosmetic and live outside the main sprite list.
    private final ArrayList<DashTrail> dashTrails = new ArrayList<>();

    // Gold collectible tokens dropped by destroyed enemies. Tracked separately
    // from {@code sprites} so the enemy-removal and collision logic is untouched.
    private final ArrayList<Token> tokens = new ArrayList<>();

    // Running total of Burnination Tokens collected; shown in the HUD.
    private int tokenCount = 0;

    // Timestamp (ms) when the player began a sustained overlap with an enemy, or
    // -1 when not currently colliding. Used to implement a brief death grace period.
    private long playerHitStart = -1L;

    // When true, newly spawned enemies are added; toggled off to stop spawning
    private boolean spawningEnabled;

    // The pre-generated spawn plan for the NEXT enemy to appear (edge + position
    // along that edge). Because it is decided one interval ahead of time, the
    // edge indicator can telegraph where that enemy will arrive from.
    private SpawnIndicator pendingSpawn;

    // True once the previously spawned enemy has crossed into the arena and the
    // indicator for the next (pending) enemy should become visible.
    private boolean indicatorRevealed;

    // Most recently spawned ordinary enemy; the indicator for the next enemy
    // only reveals itself after this one has entered the visible arena.
    private Enemy lastSpawnedEnemy;

    // One-shot timer that delays the start of the DVD-bouncer spawner until
    // {@link Constants#DVD_SPAWN_START_DELAY_MS} after a run begins.
    private Timer dvdStartTimer;

    // Repeating timer that spawns DVD bouncers once {@link #dvdStartTimer} fires.
    private Timer dvdSpawnTimer;

    // Pre-generated spawn plan (edge + along-edge position) for the NEXT DVD
    // bouncer, so its edge indicator can telegraph the arrival one interval ahead.
    private SpawnIndicator pendingDvdSpawn;

    // True once the previously spawned DVD bouncer has entered the arena and the
    // indicator for the next one should become visible.
    private boolean indicatorDvdRevealed;

    // Most recently spawned DVD bouncer; the indicator for the next one reveals
    // itself only after this one has entered the visible arena.
    private DvdEnemy lastSpawnedDvd;

    // True once the player has collided with an enemy; freezes the simulation
    private boolean gameOver;

    // True once the player has collected the level's required tokens; freezes the
    // simulation. Remains false in endless modes that have no win threshold.
    private boolean won;

    // The active level's tunable spawn/win parameters. Defaults to endless
    // infinite mode so a panel that never receives an explicit startLevel call
    // still behaves as it did before levels existed.
    private LevelConfig config = LevelConfig.INFINITE;

    // Optional callback notified exactly once when the game ends
    private Consumer<GamePanel> onGameOver;

    // Optional callback notified exactly once when the player wins a level
    private Consumer<GamePanel> onWin;

    public GamePanel(Color color) {
        sprites = new ArrayList<>();
        setFocusable(true);
        setBackground(color);

        // Use key bindings tied to the focused window rather than a KeyListener.
        // A KeyListener only fires when this panel itself has keyboard focus, which
        // is lost when the user clicks the "Infinite" MenuButton. Bindings registered
        // under WHEN_IN_FOCUSED_WINDOW keep movement working regardless of which
        // component currently holds focus.
        bindKey(KeyEvent.VK_W, "W", true);
        bindKey(KeyEvent.VK_A, "A", true);
        bindKey(KeyEvent.VK_S, "S", true);
        bindKey(KeyEvent.VK_D, "D", true);
        bindKey(KeyEvent.VK_W, "W", false);
        bindKey(KeyEvent.VK_A, "A", false);
        bindKey(KeyEvent.VK_S, "S", false);
        bindKey(KeyEvent.VK_D, "D", false);

        // SPACE triggers a dash when the meter is full. Bound directly (rather than
        // via bindKey) because pressing it should attempt a teleport, not add to the
        // player's held-movement-key set.
        getInputMap(JComponent.WHEN_IN_FOCUSED_WINDOW)
                .put(KeyStroke.getKeyStroke(KeyEvent.VK_SPACE, 0), "DashPressed");
        getActionMap().put("DashPressed", new AbstractAction() {
            @Override
            public void actionPerformed(ActionEvent e) {
                performDash();
            }
        });

        // I toggles the debug invincibility cheat in any level. The toggle itself
        // is a no-op when Constants.ENABLE_INVINCIBILITY is false (handled inside
        // Player.toggleInvincibility), so binding it unconditionally is harmless.
        getInputMap(JComponent.WHEN_IN_FOCUSED_WINDOW)
                .put(KeyStroke.getKeyStroke(KeyEvent.VK_I, 0), "InvincibilityPressed");
        getActionMap().put("InvincibilityPressed", new AbstractAction() {
            @Override
            public void actionPerformed(ActionEvent e) {
                toggleInvincibility();
            }
        });

        // Mouse control: while the left button is held over the panel, the player
        // follows the cursor. Press/drag update the target point; release stops it.
        MouseAdapter mouseHandler = new MouseAdapter() {
            @Override
            public void mousePressed(MouseEvent e) {
                if (e.getButton() != MouseEvent.BUTTON1 || gameOver) {
                    return;
                }
                for (Sprite s : sprites) {
                    if (s instanceof Player) {
                        ((Player) s).mousePressed(e.getX(), e.getY());
                    }
                }
            }

            @Override
            public void mouseDragged(MouseEvent e) {
                // NOTE: MouseEvent.getButton() reports NOBUTTON during drag
                // events on most platforms, so we must not filter drags by the
                // button here. The player already tracks whether the left button
                // is held (mouseDown), so forwarding every drag is safe.
                for (Sprite s : sprites) {
                    if (s instanceof Player) {
                        ((Player) s).mouseDragged(e.getX(), e.getY());
                    }
                }
            }

            @Override
            public void mouseMoved(MouseEvent e) {
                // Keep the follow target on the current cursor position even for
                // plain moves, so a press-and-hold tracks the mouse wherever it
                // goes instead of staying on the originally clicked point.
                for (Sprite s : sprites) {
                    if (s instanceof Player) {
                        ((Player) s).mouseMoved(e.getX(), e.getY());
                    }
                }
            }

            @Override
            public void mouseReleased(MouseEvent e) {
                if (e.getButton() != MouseEvent.BUTTON1) {
                    return;
                }
                for (Sprite s : sprites) {
                    if (s instanceof Player) {
                        ((Player) s).mouseReleased(e.getX(), e.getY());
                    }
                }
            }
        };
        addMouseListener(mouseHandler);
        // Drag events are delivered to MouseMotionListeners, not MouseListeners.
        addMouseMotionListener(mouseHandler);

        // Sets a basic timer that updates entities then repaints on a set interval
        new Timer(16, e -> {
            if (gameOver || won) {
                // Simulation is frozen once the player has been caught or has won,
                // but let any in-flight explosions finish bursting so none freezes
                // mid-animation.
                updateExplosions();
                updateDashTrails();
                repaint();
                return;
            }
            // Advance simulation for any Entity sprites (handles movement + bounds)
            for (Sprite s : sprites) {
                // Keep DVD bouncers reflecting against the current arena size.
                if (s instanceof DvdEnemy) {
                    ((DvdEnemy) s).setArenaBounds(getWidth(), getHeight());
                }
                if (s instanceof Entity) {
                    ((Entity) s).update();
                }
            }
            // Reveal the next-enemy edge indicator once the previous enemy is in
            // the arena (the spawn location was decided one interval ahead).
            updateSpawnIndicator();
            // Likewise for the DVD bouncer's incoming-spawn indicator.
            updateDvdSpawnIndicator();
            // Resolve overlaps so enemies never share space with one another
            separateEnemies();
            // Let Trogdor destroy any ordinary enemies he comes into contact with
            resolveTrogdor();
            // Drop entities (enemies) that were destroyed this tick
            sprites.removeIf(s -> (s instanceof Entity) && ((Entity) s).isRemoved());
            // Advance cosmetic explosions and drop the ones that have finished
            updateExplosions();
            // Advance cosmetic dash trails and drop the ones that have finished
            updateDashTrails();
            // Let the player collect any tokens it is now overlapping
            collectTokens();
            // End the run in victory if the level's token goal has been met
            checkWinCondition();
            // Remove tokens whose limited lifetime has elapsed (uncollected coins vanish)
            removeExpiredTokens();
            // Detect a sustained fatal enemy/player contact and end the run if so
            checkPlayerCollision();
            repaint();
        }).start();
    }

    /**
     * Registers a callback invoked (on the event thread) the moment the game
     * ends because an enemy reached the player. Receives this panel so the host
     * can read the final state or reset it.
     *
     * @param onGameOver the callback, or {@code null} to clear it
     */
    public void setOnGameOver(Consumer<GamePanel> onGameOver) {
        this.onGameOver = onGameOver;
    }

    /**
     * Reports whether the run has ended (player caught).
     *
     * @return {@code true} once an enemy has collided with the player
     */
    public boolean isGameOver() {
        return gameOver;
    }

    /**
     * Resets the panel to a fresh playable state: removes every enemy, re-centers
     * the player, clears the game-over and win flags, and (if spawning was used)
     * restarts the timers according to the current {@link #config}. Intended to be
     * called when the player returns to a level from its game-over or win screen.
     */
    public void resetGame() {
        // Drop all enemies (including Trogdor) but keep only the player sprite.
        sprites.removeIf(s -> s instanceof Enemy);
        // Clear any lingering bursts and uncollected tokens from the previous run.
        explosions.clear();
        dashTrails.clear();
        tokens.clear();
        tokenCount = 0;
        // Forget the previous run's pre-generated spawn plan and indicator state.
        pendingSpawn = null;
        lastSpawnedEnemy = null;
        indicatorRevealed = false;
        pendingDvdSpawn = null;
        lastSpawnedDvd = null;
        indicatorDvdRevealed = false;
        // Clear any in-progress player-grace measurement from the previous run.
        playerHitStart = -1L;
        // Return the player to its starting position and stop any motion. Clear
        // held keys too, so a key that was physically down at the moment of
        // death cannot leave the player drifting after a retry.
        if (player != null) {
            player.clearHeldKeys();
            player.clearMouse();
            player.resetDash();
            player.stopMoving();
            player.setPosition(PLAYER_START_X, PLAYER_START_Y);
        }
        gameOver = false;
        won = false;
        // Re-arm spawning (if enabled) with a fresh appearance of each spawner.
        restartSpawning();
        repaint();
    }

    /**
     * (Re)starts the basic-enemy, Trogdor, and DVD spawners according to the
     * active {@link #config}, stopping any timers left over from a prior run. A
     * no-op when spawning is disabled. Each timer is (re)created if missing, so
     * the very first call from {@link #startLevel} sets everything up.
     */
    private void restartSpawning() {
        if (!spawningEnabled) {
            return;
        }
        // Basic chasing enemies.
        if (spawnTimer == null) {
            spawnTimer = new Timer(config.getEnemySpawnIntervalMs(), this::spawnEnemy);
        } else {
            spawnTimer.stop();
            spawnTimer.setDelay(config.getEnemySpawnIntervalMs());
        }
        spawnTimer.start();
        // Trogdor's single delayed appearance (skipped when the level disables him).
        scheduleTrogdor();
        // The delayed DVD-bouncer spawner (skipped when the level disables it).
        scheduleDvd();
    }

    // Default spawn position for the player (kept in sync with Main's setup).
    private static final double PLAYER_START_X = 375;
    private static final double PLAYER_START_Y = 275;

    /**
     * Registers a press or release key binding on this panel that forwards the
     * event to any Player sprites.
     *
     * @param keyCode the {@link KeyEvent} code to bind
     * @param name    the logical name (W/A/S/D) used to build the action name
     * @param pressed true to bind the key press, false to bind the key release
     */
    private void bindKey(int keyCode, String name, boolean pressed) {
        String actionName = name + (pressed ? "Pressed" : "Released");
        InputMap im = getInputMap(JComponent.WHEN_IN_FOCUSED_WINDOW);
        ActionMap am = getActionMap();
        im.put(KeyStroke.getKeyStroke(keyCode, 0, !pressed), actionName);
        am.put(actionName, new AbstractAction() {
            @Override
            public void actionPerformed(ActionEvent e) {
                // Block *presses* while the run is over so the player cannot move
                // once caught, but always forward *releases*. Swallowing releases
                // during game-over would leave a key stuck in the player's held
                // set, causing it to drift in that direction after a retry.
                if (pressed && (gameOver || won)) {
                    return;
                }
                for (Sprite s : sprites) {
                    if (s instanceof Player) {
                        Player p = (Player) s;
                        if (pressed) {
                            p.keyPressed(keyCode);
                        } else {
                            p.keyReleased(keyCode);
                        }
                    }
                }
            }
        });
    }

    // Method to add sprites to the game panel
    public void addSprite(Sprite s) {
        this.sprites.add(s);
        // Track the player so the spawner can use it as a spawn reference
        if (s instanceof Player) {
            this.player = (Player) s;
        }
    }

    /**
     * Begins a run of the given level. Stores the level's {@link LevelConfig},
     * enables spawning, and resets all state so the run starts clean: enemies
     * cleared, player re-centered, counters reset, and the basic-enemy, Trogdor,
     * and DVD spawners armed according to the configuration. Each basic enemy
     * appears just off a random edge of the arena and walks inward, so enemies
     * never pop into view inside the play field.
     *
     * @param level the level configuration to start
     */
    public void startLevel(LevelConfig level) {
        this.config = level;
        this.spawningEnabled = true;
        // Reuse the full reset path so a level starts from the same clean state as
        // a retry, then (re)create/start each spawner to this level's timings.
        resetGame();
    }

    /**
     * Arms (or re-arms) the DVD-bouncer spawner: it stays silent until
     * {@link Constants#DVD_SPAWN_START_DELAY_MS} after a run begins, then spawns a
     * bouncer every {@link Constants#DVD_SPAWN_INTERVAL_MS} thereafter. Calling
     * this again for a new run clears the pending/indicator state so the telegraph
     * restarts cleanly.
     */
    private void scheduleDvd() {
        // Levels without DVD bouncers simply clear any prior state and stay silent.
        if (!config.isDvdEnabled()) {
            if (dvdStartTimer != null) {
                dvdStartTimer.stop();
            }
            if (dvdSpawnTimer != null) {
                dvdSpawnTimer.stop();
            }
            pendingDvdSpawn = null;
            lastSpawnedDvd = null;
            indicatorDvdRevealed = false;
            return;
        }
        if (dvdSpawnTimer == null) {
            dvdSpawnTimer = new Timer(config.getDvdSpawnIntervalMs(), this::spawnDvdEnemy);
        } else {
            dvdSpawnTimer.stop();
            dvdSpawnTimer.setDelay(config.getDvdSpawnIntervalMs());
        }
        if (dvdStartTimer == null) {
            dvdStartTimer = new Timer(config.getDvdStartDelayMs(), this::startDvdSpawning);
            dvdStartTimer.setRepeats(false);
        } else {
            dvdStartTimer.stop();
            dvdStartTimer.setDelay(config.getDvdStartDelayMs());
        }
        pendingDvdSpawn = null;
        lastSpawnedDvd = null;
        indicatorDvdRevealed = false;
        dvdStartTimer.start();
    }

    /**
     * Fires once the DVD warmup delay has elapsed: stages the first telegraph and
     * starts the repeating bouncer spawner. Does nothing if the run already ended.
     *
     * @param e the timer event (unused)
     */
    private void startDvdSpawning(ActionEvent e) {
        if (gameOver || won) {
            return;
        }
        stagePendingDvdSpawn();
        dvdSpawnTimer.start();
    }

    /**
     * Spawns a single DVD bouncer at the pre-generated edge location, giving it an
     * inward-facing diagonal velocity at {@link Constants#DVD_ENEMY_SPEED} along
     * {@link Constants#DVD_ENEMY_ANGLE_DEG}. If the arena has no size yet, the
     * spawn is skipped until the next tick.
     *
     * @param e the timer event (unused)
     */
    private void spawnDvdEnemy(ActionEvent e) {
        if (gameOver || won) {
            return;
        }
        int w = getWidth();
        int h = getHeight();
        if (w <= 0 || h <= 0) {
            return;
        }

        int size = Constants.ENEMY_SIZE;
        SpawnIndicator plan = (pendingDvdSpawn != null) ? pendingDvdSpawn : stagePendingDvdSpawn();
        double[] pos = plan.toSpawnPoint(size, w, h);

        // Diagonal launch vector; GamePanel fixes the component signs so the
        // bouncer first travels into the arena from whichever edge it entered.
        double angleRad = Math.toRadians(Constants.DVD_ENEMY_ANGLE_DEG);
        double vx = Constants.DVD_ENEMY_SPEED * Math.cos(angleRad);
        double vy = Constants.DVD_ENEMY_SPEED * Math.sin(angleRad);
        switch (plan.getEdge()) {
            case SpawnIndicator.EDGE_TOP: // enters from top, move downward
                vy = Math.abs(vy);
                break;
            case SpawnIndicator.EDGE_BOTTOM: // enters from bottom, move upward
                vy = -Math.abs(vy);
                break;
            case SpawnIndicator.EDGE_LEFT: // enters from left, move rightward
                vx = Math.abs(vx);
                break;
            default: // EDGE_RIGHT: enters from right, move leftward
                vx = -Math.abs(vx);
                break;
        }

        DvdEnemy dvd = new DvdEnemy(pos[0], pos[1], size, size, vx, vy, w, h);
        addSprite(dvd);

        // Consume this plan and pre-generate the next bouncer's telegraph.
        stagePendingDvdSpawn();
        lastSpawnedDvd = dvd;
        indicatorDvdRevealed = false;
    }

    /**
     * Pre-generates the spawn location for the upcoming DVD bouncer and stores it
     * as the pending plan, returning the {@link SpawnIndicator} that describes it.
     *
     * @return the newly staged pending DVD spawn indicator
     */
    private SpawnIndicator stagePendingDvdSpawn() {
        pendingDvdSpawn = new SpawnIndicator(random.nextInt(4), random.nextDouble());
        return pendingDvdSpawn;
    }

    /**
     * Drives the DVD edge indicator: once the most recently spawned bouncer has
     * crossed into the visible arena, reveal the indicator pointing at the
     * pre-generated location of the <em>next</em> bouncer. Revealed at most once
     * per spawn and stays up until that next bouncer actually appears.
     */
    private void updateDvdSpawnIndicator() {
        if (!spawningEnabled || gameOver || indicatorDvdRevealed || pendingDvdSpawn == null) {
            return;
        }
        if (lastSpawnedDvd == null || lastSpawnedDvd.isRemoved()
                || enemyInArena(lastSpawnedDvd)) {
            indicatorDvdRevealed = true;
        }
    }

    /**
     * Arms (or re-arms) Trogdor's single, non-repeating appearance after
     * {@link Constants#TROGDOR_SPAWN_DELAY_MS} milliseconds. Calling this again
     * for a new run clears the "already spawned" flag so Trogdor can show up
     * once more, again exactly once.
     */
    private void scheduleTrogdor() {
        // A non-positive delay disables Trogdor for this level.
        if (config.getTrogdorDelayMs() <= 0) {
            if (trogdorSpawnTimer != null) {
                trogdorSpawnTimer.stop();
            }
            return;
        }
        trogdorSpawned = false;
        if (trogdorSpawnTimer == null) {
            trogdorSpawnTimer = new Timer(config.getTrogdorDelayMs(), this::spawnTrogdor);
            trogdorSpawnTimer.setRepeats(false);
        } else {
            trogdorSpawnTimer.stop();
            trogdorSpawnTimer.setDelay(config.getTrogdorDelayMs());
        }
        trogdorSpawnTimer.start();
    }

    /**
     * Spawns Trogdor exactly once per run, entering from a random off-screen edge
     * just like ordinary enemies. If he has already appeared, the game is over, or
     * the arena has no size yet, this does nothing.
     *
     * @param e the timer event (unused)
     */
    private void spawnTrogdor(ActionEvent e) {
        if (gameOver || won || trogdorSpawned || player == null) {
            return;
        }
        if (getWidth() <= 0 || getHeight() <= 0) {
            return;
        }
        trogdorSpawned = true;
        int size = Constants.TROGDOR_SIZE;
        double[] pos = offscreenSpawnPoint(size);
        Trogdor trogdor = new Trogdor(pos[0], pos[1], size, size, player);
        addSprite(trogdor);
    }

    /**
     * Spawns a single enemy just outside a randomly chosen edge of the panel so
     * it enters the arena by walking in from off screen. The position along that
     * edge is randomized. If the panel size is not known yet, the spawn is
     * skipped until the next tick.
     *
     * @param e the timer event (unused)
     */
    private void spawnEnemy(ActionEvent e) {
        if (gameOver || won) {
            return;
        }
        int w = getWidth();
        int h = getHeight();
        // Panel not laid out yet, or no player to reference; try again later.
        if (w <= 0 || h <= 0 || player == null) {
            return;
        }

        int size = Constants.ENEMY_SIZE;
        // Spawn the enemy at the location we pre-generated for it. On the very
        // first spawn there is nothing staged yet, so stage it now (there is no
        // previous enemy whose arena entry could have telegraphed it anyway).
        SpawnIndicator plan = (pendingSpawn != null) ? pendingSpawn : stagePendingSpawn();
        double[] pos = plan.toSpawnPoint(size, w, h);
        Enemy enemy = new Enemy(pos[0], pos[1], size, size, player);
        addSprite(enemy);

        // This enemy's plan is now consumed. Immediately pre-generate the NEXT
        // enemy's spawn so its edge indicator can appear as soon as this one
        // crosses into the arena.
        stagePendingSpawn();
        lastSpawnedEnemy = enemy;
        indicatorRevealed = false;
    }

    /**
     * Pre-generates the spawn location for the upcoming enemy and stores it as
     * the pending plan, returning the {@link SpawnIndicator} that describes it.
     * The location is chosen exactly like {@link #offscreenSpawnPoint} (a random
     * edge at a random position along it) but is recorded a full spawn interval
     * before the enemy actually appears, so the edge indicator can telegraph it.
     *
     * @return the newly staged pending spawn indicator
     */
    private SpawnIndicator stagePendingSpawn() {
        double alongFraction = random.nextDouble();
        int edge = random.nextInt(4);
        pendingSpawn = new SpawnIndicator(edge, alongFraction);
        return pendingSpawn;
    }

    /**
     * Drives the edge indicator: once the most recently spawned enemy has crossed
     * from off screen into the visible arena, reveal the indicator pointing at the
     * pre-generated location of the <em>next</em> enemy. The reveal happens at
     * most once per spawn (guarded by {@link #indicatorRevealed}) and stays up
     * until that next enemy is actually spawned.
     */
    private void updateSpawnIndicator() {
        if (!spawningEnabled || gameOver || indicatorRevealed || pendingSpawn == null) {
            return;
        }
        // No enemy spawned yet, or the last one was destroyed before entering:
        // reveal immediately so the player is never left without a telegraph.
        if (lastSpawnedEnemy == null || lastSpawnedEnemy.isRemoved()
                || enemyInArena(lastSpawnedEnemy)) {
            indicatorRevealed = true;
        }
    }

    /**
     * Reports whether any part of {@code enemy}'s bounding box currently overlaps
     * the visible panel rectangle (i.e. it has entered the arena from off screen).
     *
     * @param enemy the enemy to test
     * @return {@code true} once the enemy is at least partly on screen
     */
    private boolean enemyInArena(Enemy enemy) {
        int w = getWidth();
        int h = getHeight();
        return enemy.getBounds().intersects(new Rectangle(0, 0, w, h));
    }

    /**
     * Chooses a random edge of the panel and returns a start position just outside
     * it, fully off screen, for an entity of the given {@code size}. The entity's
     * near side is placed {@link Constants#ENEMY_SPAWN_MARGIN} pixels beyond the
     * edge (plus its own size) so it walks into the arena rather than popping in.
     *
     * @param size the spawning entity's bounding-box width/height in pixels
     * @return a two-element array {@code {x, y}} for the entity's top-left corner
     */
    private double[] offscreenSpawnPoint(int size) {
        int w = getWidth();
        int h = getHeight();
        // Distance beyond the visible edge to place the entity's near side, so it
        // is fully off screen before it starts chasing the player.
        double margin = size + Constants.ENEMY_SPAWN_MARGIN;

        double ex;
        double ey;
        switch (random.nextInt(4)) {
            case 0: // top edge, moving downward
                ex = random.nextDouble() * Math.max(0, w - size);
                ey = -margin;
                break;
            case 1: // bottom edge, moving upward
                ex = random.nextDouble() * Math.max(0, w - size);
                ey = h + margin - size;
                break;
            case 2: // left edge, moving rightward
                ex = -margin;
                ey = random.nextDouble() * Math.max(0, h - size);
                break;
            default: // right edge, moving leftward
                ex = w + margin - size;
                ey = random.nextDouble() * Math.max(0, h - size);
                break;
        }
        return new double[] { ex, ey };
    }

    /**
     * Pushes apart any pair of enemies whose bounding boxes overlap so they never
     * occupy the same space. The separation is applied symmetrically (each enemy
     * in a colliding pair is nudged half the overlap distance along the line
     * joining their centers). Enemies are intentionally left free to sit outside
     * the panel bounds so newly spawned ones can walk in from off screen.
     */
    private void separateEnemies() {
        List<Enemy> enemies = new ArrayList<>();
        for (Sprite s : sprites) {
            // Trogdor is intentionally excluded: he must be free to overlap and
            // destroy ordinary enemies, so he neither pushes nor is pushed.
            if (s instanceof Enemy && !(s instanceof Trogdor)) {
                enemies.add((Enemy) s);
            }
        }

        // Pairwise positional separation between enemies.
        for (int i = 0; i < enemies.size(); i++) {
            for (int j = i + 1; j < enemies.size(); j++) {
                resolveEnemyOverlap(enemies.get(i), enemies.get(j));
            }
        }
    }

    /**
     * If two enemies overlap, moves each one half of the overlap distance apart
     * along the axis of least penetration (separating-axis, AABB), so they stop
     * occupying the same space without teleporting far from where they were.
     *
     * @param a first enemy
     * @param b second enemy
     */
    private void resolveEnemyOverlap(Enemy a, Enemy b) {
        Rectangle ra = a.getBounds().getBounds();
        Rectangle rb = b.getBounds().getBounds();
        if (!ra.intersects(rb)) {
            return;
        }

        // Overlap depth on each axis.
        double overlapX = Math.min(ra.getMaxX(), rb.getMaxX()) - Math.max(ra.getMinX(), rb.getMinX());
        double overlapY = Math.min(ra.getMaxY(), rb.getMaxY()) - Math.max(ra.getMinY(), rb.getMinY());

        // Push along the axis with the smallest penetration; split half to each.
        if (overlapX <= overlapY) {
            double sign = (a.getCenterX() <= b.getCenterX()) ? -1 : 1;
            double shift = overlapX / 2.0;
            a.setX(a.getX() + sign * shift);
            b.setX(b.getX() - sign * shift);
        } else {
            double sign = (a.getCenterY() <= b.getCenterY()) ? -1 : 1;
            double shift = overlapY / 2.0;
            a.setY(a.getY() + sign * shift);
            b.setY(b.getY() - sign * shift);
        }
    }

    /**
     * If a Trogdor is on the field, destroys every ordinary {@link Enemy} whose
     * bounding box overlaps his. Destroyed enemies are flagged and removed from
     * the sprite list by the caller.
     */
    private void resolveTrogdor() {
        Trogdor trogdor = null;
        for (Sprite s : sprites) {
            if (s instanceof Trogdor) {
                trogdor = (Trogdor) s;
                break;
            }
        }
        if (trogdor == null || trogdor.isRemoved()) {
            return;
        }
        for (Sprite s : sprites) {
            if (s instanceof Enemy && !(s instanceof Trogdor) && ((Enemy) s).collidesWith(trogdor)) {
                Enemy victim = (Enemy) s;
                // Remember where it died so we can leave a burst and drop a token.
                double cx = victim.getCenterX();
                double cy = victim.getCenterY();
                victim.destroy();
                spawnBurninationEffects(cx, cy);
            }
        }
    }

    /**
     * Spawns the fiery explosion and a dropped gold token at the given point.
     * Called the instant Trogdor destroys an ordinary enemy.
     *
     * @param cx center x of the destroyed enemy
     * @param cy center y of the destroyed enemy
     */
    private void spawnBurninationEffects(double cx, double cy) {
        explosions.add(new Explosion(cx, cy));
        int size = Constants.TOKEN_SIZE;
        tokens.add(new Token(cx - size / 2.0, cy - size / 2.0, size, size));
    }

    /**
     * Advances every active explosion and removes the ones that have finished
     * playing.
     */
    private void updateExplosions() {
        explosions.removeIf(Explosion::isFinished);
    }

    /**
     * Removes any token the player is currently overlapping and increments the
     * Burnination Token counter for each one collected. Each collected token also
     * adds one charge to the player's dash meter (capped at
     * {@link Constants#DASH_TOKENS_TO_FILL}), so collecting tokens gradually fills
     * the dash bar shown in the top-right corner of the HUD.
     */
    private void collectTokens() {
        if (player == null || tokens.isEmpty()) {
            return;
        }
        tokens.removeIf(t -> {
            if (t.collidesWith(player)) {
                tokenCount++;
                player.addDashCharge();
                return true;
            }
            return false;
        });
    }

    /**
     * Attempts to execute a dash: if the player's dash meter is full, this
     * teleports the player to the current mouse position (handled inside
     * {@link Player#tryDash()}) and spawns a {@link DashTrail} so the traveled
     * path flashes briefly. Does nothing while the run is over or when the meter
     * is not yet full.
     */
    private void performDash() {
        if (gameOver || player == null) {
            return;
        }
        DashTrail trail = player.tryDash();
        if (trail != null) {
            dashTrails.add(trail);
        }
    }

    /**
     * Advances every active dash trail and removes the ones that have finished
     * animating.
     */
    private void updateDashTrails() {
        dashTrails.removeIf(DashTrail::isFinished);
    }

    /**
     * Toggles the player's debug invincibility. Bound to the {@code I} key (see
     * the constructor). The underlying toggle is itself gated by
     * {@link Constants#ENABLE_INVINCIBILITY}, so this simply forwards the request
     * whenever a player exists and the run is active.
     */
    private void toggleInvincibility() {
        if (gameOver || won || player == null) {
            return;
        }
        player.toggleInvincibility();
    }

    /**
     * Automatically removes any token that has outlived
     * {@link Constants#TOKEN_LIFETIME_MS}. Dropped coins are only collectible for
     * a limited window; once a token reports {@link Token#isExpired()} it is
     * discarded so the arena does not accumulate stale pickups.
     */
    private void removeExpiredTokens() {
        tokens.removeIf(Token::isExpired);
    }

    /**
     * Ends the game when an enemy's bounding box stays in contact with the
     * player's for at least {@link Constants#PLAYER_DEATH_GRACE_MS} milliseconds.
     * This short grace period means a momentary graze does not instantly kill; the
     * overlap must be sustained. Fires the {@link #setOnGameOver(Consumer)
     * game-over callback} exactly once.
     */
    private void checkPlayerCollision() {
        if (gameOver || player == null) {
            return;
        }
        // While the debug invincibility cheat is on, the player cannot die:
        // clear any in-progress grace timer and skip the fatal-collision check.
        if (player.isInvincible()) {
            playerHitStart = -1L;
            return;
        }
        boolean colliding = false;
        for (Sprite s : sprites) {
            if (s instanceof Enemy && ((Enemy) s).collidesWith(player)) {
                colliding = true;
                break;
            }
        }
        if (!colliding) {
            // Break in contact resets the grace timer.
            playerHitStart = -1L;
            return;
        }
        long now = System.currentTimeMillis();
        if (playerHitStart < 0) {
            // First frame of a new sustained contact: start the grace window.
            playerHitStart = now;
            return;
        }
        if (now - playerHitStart >= Constants.PLAYER_DEATH_GRACE_MS) {
            triggerGameOver();
        }
    }

    /**
     * Marks the game as over, halts spawning, and notifies the host callback.
     */
    private void triggerGameOver() {
        gameOver = true;
        stopSpawning();
        if (player != null) {
            player.stopMoving();
        }
        if (onGameOver != null) {
            onGameOver.accept(this);
        }
    }

    /**
     * Stops every spawn timer (basic enemies, Trogdor, and DVD bouncers). Shared
     * by both the game-over and win paths so a finished run never spawns more.
     */
    private void stopSpawning() {
        if (spawnTimer != null) {
            spawnTimer.stop();
        }
        if (trogdorSpawnTimer != null) {
            trogdorSpawnTimer.stop();
        }
        if (dvdStartTimer != null) {
            dvdStartTimer.stop();
        }
        if (dvdSpawnTimer != null) {
            dvdSpawnTimer.stop();
        }
    }

    /**
     * Registers a callback invoked (on the event thread) the moment the player
     * wins a level by collecting the required number of tokens. Receives this
     * panel so the host can read the final state or advance progression.
     *
     * @param onWin the callback, or {@code null} to clear it
     */
    public void setOnWin(Consumer<GamePanel> onWin) {
        this.onWin = onWin;
    }

    /**
     * Reports whether the run has ended in victory.
     *
     * @return {@code true} once the level's token goal has been met
     */
    public boolean hasWon() {
        return won;
    }

    /**
     * Ends the run in victory when the player has collected at least
     * {@link LevelConfig#getTokensToWin()} tokens. Levels without a win
     * threshold (a goal of {@code 0}) are never won.
     */
    private void checkWinCondition() {
        if (config.getTokensToWin() > 0 && tokenCount >= config.getTokensToWin()) {
            triggerWin();
        }
    }

    /**
     * Marks the level as won, halts spawning, and notifies the host callback.
     */
    private void triggerWin() {
        won = true;
        stopSpawning();
        if (player != null) {
            player.stopMoving();
        }
        if (onWin != null) {
            onWin.accept(this);
        }
    }

    // Method that loops through all sprites and draws them every time repaint is called by the timer
    protected void paintComponent(Graphics g) {
        // This super call is required!
        super.paintComponent(g);
        Graphics2D g2 = (Graphics2D) g;

        // Tokens first so they sit on the ground beneath entities.
        for (Token t : tokens) {
            t.draw(g2, t.getX(), t.getY(), getWidth(), getHeight());
        }
        // Loop through sprites and call draw on each.
        for (Sprite s : sprites) {
            s.draw(g2, s.getX(), s.getY(), getWidth(), getHeight());
        }
        // Explosions on top so the burst is clearly visible.
        for (Explosion e : explosions) {
            e.draw(g2, e.getX(), e.getY(), getWidth(), getHeight());
        }
        // Dash trails on top so the snappy streak reads clearly over the arena.
        for (DashTrail d : dashTrails) {
            d.draw(g2, d.getX(), d.getY(), getWidth(), getHeight());
        }
        // Edge indicator telegraphing the next enemy's incoming spawn location.
        if (indicatorRevealed && pendingSpawn != null && !gameOver) {
            pendingSpawn.draw(g2, getWidth(), getHeight());
        }
        // Edge indicator telegraphing the next DVD bouncer's incoming location.
        if (indicatorDvdRevealed && pendingDvdSpawn != null && !gameOver) {
            pendingDvdSpawn.draw(g2, getWidth(), getHeight());
        }
        // HUD text on top of everything.
        drawHud(g2);
    }

    /**
     * Draws the Burnination Token counter in the top-left corner of the arena so
     * the player can see how many tokens they have collected this run.
     *
     * @param g2 the graphics context to draw on
     */
    private void drawHud(Graphics2D g2) {
        Object prevAA = g2.getRenderingHint(RenderingHints.KEY_ANTIALIASING);
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING,
                RenderingHints.VALUE_ANTIALIAS_ON);
        g2.setFont(new Font("SansSerif", Font.BOLD, 18));
        // Soft drop shadow for legibility over any background.
        g2.setColor(new Color(0, 0, 0, 140));
        g2.drawString("Burnination Tokens: " + tokenCount, 13, 28);
        // Main text in gold to match the tokens.
        g2.setColor(new Color(255, 210, 80));
        g2.drawString("Burnination Tokens: " + tokenCount, 12, 27);
        // Dash meter in the top-right corner.
        drawDashBar(g2);
        if (prevAA != null) {
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, prevAA);
        }
    }

    /**
     * Draws the dash meter bar in the top-right corner of the arena. The bar fills
     * proportionally to the player's stored dash charge, where
     * {@link Constants#DASH_TOKENS_TO_FILL} collected tokens fill it completely.
     * While full, the meter glows and pulses with a "PRESS SPACE" hint so the
     * player knows a dash is available.
     *
     * @param g2 the graphics context to draw on (antialiasing already enabled)
     */
    private void drawDashBar(Graphics2D g2) {
        int charge = (player != null) ? player.getDashCharge() : 0;
        int total = Math.max(1, Constants.DASH_TOKENS_TO_FILL);
        double fraction = Math.min(1.0, Math.max(0.0, (double) charge / total));
        boolean ready = charge >= total;

        int margin = 16;
        int barW = 190;
        int barH = 16;
        int x = getWidth() - margin - barW;
        int y = 18;
        int arc = barH;

        // Subtle drop shadow behind the whole bar for legibility on any backdrop.
        g2.setColor(new Color(0, 0, 0, 120));
        g2.fillRoundRect(x - 2, y - 2, barW + 4, barH + 4, arc, arc);
        // Empty track.
        g2.setColor(new Color(20, 24, 34, 230));
        g2.fillRoundRect(x, y, barW, barH, arc, arc);

        // Fill portion, as a bright cyan-to-white horizontal gradient.
        int fillW = (int) Math.round((barW - 4) * fraction);
        if (fillW > 0) {
            g2.setPaint(new GradientPaint(x, y, new Color(40, 150, 255),
                    x + barW, y, new Color(120, 235, 255)));
            g2.fillRoundRect(x + 2, y + 2, fillW, barH - 4, arc - 6, arc - 6);
        }

        // Border: pulsing glow when the dash is ready, steady otherwise.
        if (ready) {
            double t = System.currentTimeMillis() / 1000.0;
            double pulse = 0.5 + 0.5 * Math.sin(t * 2.0 * Math.PI * 3.0);
            int glow = 150 + (int) (105 * pulse);
            g2.setColor(new Color(180, 240, 255, glow));
            g2.setStroke(new BasicStroke(2.5f));
        } else {
            g2.setColor(new Color(150, 160, 175, 220));
            g2.setStroke(new BasicStroke(1.5f));
        }
        g2.drawRoundRect(x, y, barW, barH, arc, arc);

        // "DASH" label to the left of the bar, right-aligned.
        g2.setFont(new Font("SansSerif", Font.BOLD, 14));
        FontMetrics fm = g2.getFontMetrics();
        String label = "DASH";
        int labelX = x - 10 - fm.stringWidth(label);
        int textY = y + (barH + fm.getAscent() - fm.getDescent()) / 2;
        g2.setColor(new Color(0, 0, 0, 150));
        g2.drawString(label, labelX + 1, textY + 1);
        g2.setColor(new Color(210, 235, 255));
        g2.drawString(label, labelX, textY);

        // Charge count centered inside the bar, or a "ready" hint below when full.
        g2.setFont(new Font("SansSerif", Font.BOLD, 12));
        FontMetrics cf = g2.getFontMetrics();
        if (ready) {
            String hint = "PRESS SPACE TO DASH";
            int hw = cf.stringWidth(hint);
            int hx = x + (barW - hw) / 2;
            int hy = y + barH + 14;
            double t = System.currentTimeMillis() / 1000.0;
            double pulse = 0.6 + 0.4 * Math.sin(t * 2.0 * Math.PI * 3.0);
            g2.setColor(new Color(0, 0, 0, 160));
            g2.drawString(hint, hx + 1, hy + 1);
            g2.setColor(new Color(180, 245, 255, (int) (255 * pulse)));
            g2.drawString(hint, hx, hy);
        } else {
            String count = charge + "/" + total;
            int cw = cf.stringWidth(count);
            int cx = x + (barW - cw) / 2;
            int cy = y + (barH + cf.getAscent() - cf.getDescent()) / 2;
            g2.setColor(new Color(235, 245, 255, 235));
            g2.drawString(count, cx, cy);
        }
    }

}
