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

    // Timestamp (ms) when the player began a sustained overlap with an enemy, or
    // -1 when not currently colliding. Used to implement a brief death grace period.
    private long playerHitStart = -1L;

    // When true, newly spawned enemies are added; toggled off to stop spawning
    private boolean spawningEnabled;

    // True once the player has collided with an enemy; freezes the simulation
    private boolean gameOver;

    // Optional callback notified exactly once when the game ends
    private Consumer<GamePanel> onGameOver;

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
            if (gameOver) {
                // Simulation is frozen once the player has been caught.
                repaint();
                return;
            }
            // Advance simulation for any Entity sprites (handles movement + bounds)
            for (Sprite s : sprites) {
                if (s instanceof Entity) {
                    ((Entity) s).update();
                }
            }
            // Resolve overlaps so enemies never share space with one another
            separateEnemies();
            // Let Trogdor destroy any ordinary enemies he comes into contact with
            resolveTrogdor();
            // Drop entities (enemies) that were destroyed this tick
            sprites.removeIf(s -> (s instanceof Entity) && ((Entity) s).isRemoved());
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
     * the player, clears the game-over flag, and (if infinite spawning was used)
     * restarts the spawn timer. Intended to be called when the player returns to
     * the game from a game-over screen.
     */
    public void resetGame() {
        // Drop all enemies (including Trogdor) but keep only the player sprite.
        sprites.removeIf(s -> s instanceof Enemy);
        // Clear any in-progress player-grace measurement from the previous run.
        playerHitStart = -1L;
        // Return the player to its starting position and stop any motion. Clear
        // held keys too, so a key that was physically down at the moment of
        // death cannot leave the player drifting after a retry.
        if (player != null) {
            player.clearHeldKeys();
            player.clearMouse();
            player.stopMoving();
            player.setPosition(PLAYER_START_X, PLAYER_START_Y);
        }
        gameOver = false;
        // Re-arm infinite spawning if it had been enabled.
        if (spawningEnabled) {
            if (spawnTimer != null) {
                spawnTimer.restart();
            } else {
                spawnTimer = new Timer(Constants.ENEMY_SPAWN_INTERVAL_MS, this::spawnEnemy);
                spawnTimer.start();
            }
            // Give Trogdor a fresh one-time appearance for the new run.
            scheduleTrogdor();
        }
        repaint();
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
                if (pressed && gameOver) {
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
     * Starts spawning enemies at {@link Constants#ENEMY_SPAWN_INTERVAL_MS}
     * intervals for infinite mode. Each enemy appears just off a random edge of
     * the arena and then walks inward, so enemies never pop into view inside the
     * play field. Safe to call multiple times; spawning is started only once.
     */
    public void enableInfiniteSpawning() {
        if (spawningEnabled) {
            return;
        }
        spawningEnabled = true;
        spawnTimer = new Timer(Constants.ENEMY_SPAWN_INTERVAL_MS, this::spawnEnemy);
        spawnTimer.start();
        // Arm Trogdor's single delayed appearance for this run.
        scheduleTrogdor();
    }

    /**
     * Arms (or re-arms) Trogdor's single, non-repeating appearance after
     * {@link Constants#TROGDOR_SPAWN_DELAY_MS} milliseconds. Calling this again
     * for a new run clears the "already spawned" flag so Trogdor can show up
     * once more, again exactly once.
     */
    private void scheduleTrogdor() {
        trogdorSpawned = false;
        if (trogdorSpawnTimer == null) {
            trogdorSpawnTimer = new Timer(Constants.TROGDOR_SPAWN_DELAY_MS, this::spawnTrogdor);
            trogdorSpawnTimer.setRepeats(false);
        } else {
            trogdorSpawnTimer.stop();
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
        if (gameOver || trogdorSpawned || player == null) {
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
        if (gameOver) {
            return;
        }
        int w = getWidth();
        int h = getHeight();
        // Panel not laid out yet, or no player to reference; try again later.
        if (w <= 0 || h <= 0 || player == null) {
            return;
        }

        int size = Constants.ENEMY_SIZE;
        double[] pos = offscreenSpawnPoint(size);
        Enemy enemy = new Enemy(pos[0], pos[1], size, size, player);
        addSprite(enemy);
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
                ((Enemy) s).destroy();
            }
        }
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
        if (spawnTimer != null) {
            spawnTimer.stop();
        }
        if (trogdorSpawnTimer != null) {
            trogdorSpawnTimer.stop();
        }
        if (player != null) {
            player.stopMoving();
        }
        if (onGameOver != null) {
            onGameOver.accept(this);
        }
    }

    // Method that loops through all sprites and draws them every time repaint is called by the timer
    protected void paintComponent(Graphics g) {
        // This super call is required!
        super.paintComponent(g);
        // Loop through sprites and call draw on each
        for (Sprite s : sprites) {
            s.draw((Graphics2D) g, s.getX(), s.getY(), getWidth(), getHeight());
        }
    }

}
