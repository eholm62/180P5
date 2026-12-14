import javax.swing.*;
import java.awt.*;

/**
 * Main class
 * Entry point for the game. Sets up a CardLayout-based application with a title
 * screen, a level-select menu, the in-game panel, a game-over screen, and a
 * level-clear (win) screen. All navigation buttons are instances of MenuButton.
 *
 * <p>Progression is tracked in memory: each numbered level must be won before
 * the next unlocks, and Infinite mode unlocks only after all three levels have
 * been cleared. Locked menu options are shown but disabled until earned.</p>
 *
 * @author Purdue CS + Elliot Holmes + Qwen3
 * @version December 14, 2026
 */

public class Main {

    /** Card name for the title screen. */
    private static final String CARD_TITLE = "title";

    /** Card name for the level-select menu screen. */
    private static final String CARD_MENU = "menu";

    /** Card name for the in-game screen. */
    private static final String CARD_GAME = "game";

    /** Card name for the game-over screen. */
    private static final String CARD_GAME_OVER = "gameOver";

    /** Card name for the level-clear (win) screen. */
    private static final String CARD_WIN = "win";

    // Sentinel value for the currently selected level meaning Infinite mode.
    private static final int LEVEL_INFINITE = 0;

    // Main method for the program
    public static void main(String[] args) {
        // Run the GUI
        createGUI();
    }

    /*
     * Declares the invokeLater()
     * Builds the CardLayout container with title, menu, game, game-over, and win
     * screens and wires all navigation buttons.
     */
    private static void createGUI() {
        SwingUtilities.invokeLater(() -> {
            // Initialize JFrame
            JFrame frame = new JFrame("Thanks, Trogdor!");

            // Master container that holds all screens via CardLayout
            JPanel cardContainer = new JPanel(new CardLayout());
            CardLayout cards = (CardLayout) cardContainer.getLayout();

            // --- Progression state (kept in memory for the session) ---
            // Which numbered level is currently being played (0 == Infinite).
            final int[] currentLevel = { LEVEL_INFINITE };
            final boolean[] level1Cleared = { false };
            final boolean[] level2Cleared = { false };
            final boolean[] level3Cleared = { false };

            // --- Title Screen ---
            JPanel titlePanel = new JPanel();
            titlePanel.setLayout(new BoxLayout(titlePanel, BoxLayout.Y_AXIS));
            titlePanel.setBackground(Color.decode("#1a1a2e"));

            JLabel titleLabel = new JLabel("Thanks, Trogdor!");
            titleLabel.setFont(new Font("SansSerif", Font.BOLD, 48));
            titleLabel.setForeground(Color.WHITE);
            titleLabel.setAlignmentX(Component.CENTER_ALIGNMENT);

            JLabel startSpacer = new JLabel(" ");
            startSpacer.setPreferredSize(new Dimension(1, 40));
            startSpacer.setMaximumSize(new Dimension(Integer.MAX_VALUE, 40));
            startSpacer.setAlignmentX(Component.CENTER_ALIGNMENT);

            MenuButton startButton = new MenuButton("Start", CARD_MENU, cardContainer);
            startButton.setAlignmentX(Component.CENTER_ALIGNMENT);
            startButton.setMaximumSize(new Dimension(200, 50));

            titlePanel.add(Box.createVerticalGlue());
            titlePanel.add(titleLabel);
            titlePanel.add(startSpacer);
            titlePanel.add(startButton);
            titlePanel.add(Box.createVerticalGlue());

            // --- Game Screen ---
            GamePanel gamePanel = new GamePanel(Color.decode("#2f7a30"));
            Player player = new Player(375, 275, 50, 50, "yellow_ducky.png");
            gamePanel.addSprite(player);

            // Helper that swaps the visible card in the shared CardLayout.
            Runnable showGame = () -> cards.show(cardContainer, CARD_GAME);
            Runnable showMenu = () -> cards.show(cardContainer, CARD_MENU);
            Runnable showGameOver = () -> cards.show(cardContainer, CARD_GAME_OVER);
            Runnable showWin = () -> cards.show(cardContainer, CARD_WIN);

            // --- Level Select / Menu Screen ---
            JPanel menuPanel = new JPanel();
            menuPanel.setLayout(new BoxLayout(menuPanel, BoxLayout.Y_AXIS));
            menuPanel.setBackground(Color.decode("#16213e"));

            JLabel menuTitle = new JLabel("Select Mode");
            menuTitle.setFont(new Font("SansSerif", Font.BOLD, 36));
            menuTitle.setForeground(Color.WHITE);
            menuTitle.setAlignmentX(Component.CENTER_ALIGNMENT);

            MenuButton level1Button = new MenuButton("Level 1");
            level1Button.setAlignmentX(Component.CENTER_ALIGNMENT);
            level1Button.setMaximumSize(new Dimension(200, 45));

            MenuButton level2Button = new MenuButton("Level 2");
            level2Button.setAlignmentX(Component.CENTER_ALIGNMENT);
            level2Button.setMaximumSize(new Dimension(200, 45));

            MenuButton level3Button = new MenuButton("Level 3");
            level3Button.setAlignmentX(Component.CENTER_ALIGNMENT);
            level3Button.setMaximumSize(new Dimension(200, 45));

            MenuButton infiniteButton = new MenuButton("Infinite");
            infiniteButton.setAlignmentX(Component.CENTER_ALIGNMENT);
            infiniteButton.setMaximumSize(new Dimension(200, 45));

            // MenuButton shopButton = new MenuButton("Shop");
            // shopButton.setAlignmentX(Component.CENTER_ALIGNMENT);
            // shopButton.setMaximumSize(new Dimension(200, 45));

            // Selecting a level starts its run and switches to the game screen.
            Runnable startLevel1 = () -> {
                currentLevel[0] = 1;
                gamePanel.startLevel(LevelConfig.LEVEL_1);
                showGame.run();
            };
            Runnable startLevel2 = () -> {
                currentLevel[0] = 2;
                gamePanel.startLevel(LevelConfig.LEVEL_2);
                showGame.run();
            };
            Runnable startLevel3 = () -> {
                currentLevel[0] = 3;
                gamePanel.startLevel(LevelConfig.LEVEL_3);
                showGame.run();
            };
            Runnable startInfinite = () -> {
                currentLevel[0] = LEVEL_INFINITE;
                gamePanel.startLevel(LevelConfig.INFINITE);
                showGame.run();
            };
            level1Button.addActionListener(e -> startLevel1.run());
            level2Button.addActionListener(e -> startLevel2.run());
            level3Button.addActionListener(e -> startLevel3.run());
            infiniteButton.addActionListener(e -> startInfinite.run());

            // Re-enables/disables menu options to reflect progress each time the
            // menu becomes visible (a level may have just been cleared).
            Runnable refreshMenu = () -> {
                level1Button.setEnabled(true);
                level2Button.setEnabled(level1Cleared[0]);
                level3Button.setEnabled(level2Cleared[0]);
                infiniteButton.setEnabled(level1Cleared[0] && level2Cleared[0] && level3Cleared[0]);
                lockLabel(level2Button, "Level 2", level1Cleared[0]);
                lockLabel(level3Button, "Level 3", level2Cleared[0]);
                lockLabel(infiniteButton, "Infinite",
                        level1Cleared[0] && level2Cleared[0] && level3Cleared[0]);
            };
            menuPanel.addComponentListener(new java.awt.event.ComponentAdapter() {
                @Override
                public void componentShown(java.awt.event.ComponentEvent e) {
                    refreshMenu.run();
                }
            });

            // Exactly five options: Level 1, Level 2, Level 3, Infinite, Shop.
            menuPanel.add(Box.createVerticalGlue());
            menuPanel.add(menuTitle);
            menuPanel.add(Box.createVerticalStrut(20));
            menuPanel.add(level1Button);
            menuPanel.add(Box.createVerticalStrut(10));
            menuPanel.add(level2Button);
            menuPanel.add(Box.createVerticalStrut(10));
            menuPanel.add(level3Button);
            menuPanel.add(Box.createVerticalStrut(10));
            menuPanel.add(infiniteButton);
            menuPanel.add(Box.createVerticalStrut(10));
            // menuPanel.add(shopButton);
            menuPanel.add(Box.createVerticalGlue());

            // CardLayout hides/shows screens, so re-claim keyboard focus each
            // time the game becomes visible to keep player movement responsive.
            gamePanel.addComponentListener(new java.awt.event.ComponentAdapter() {
                @Override
                public void componentShown(java.awt.event.ComponentEvent e) {
                    gamePanel.requestFocusInWindow();
                }
            });

            // When an enemy reaches the player, switch to the game-over screen.
            gamePanel.setOnGameOver(panel -> showGameOver.run());

            // Overlay panel (reserved for in-game controls) above the arena.
            JPanel gameOverlay = new JPanel(new BorderLayout());
            gameOverlay.setOpaque(false);

            JPanel gameScreen = new JPanel(new BorderLayout());
            gameScreen.add(gamePanel, BorderLayout.CENTER);
            gameScreen.add(gameOverlay, BorderLayout.NORTH);

            // --- Game Over Screen ---
            JPanel gameOverPanel = new JPanel();
            gameOverPanel.setLayout(new BoxLayout(gameOverPanel, BoxLayout.Y_AXIS));
            gameOverPanel.setBackground(Color.decode("#2b0a0a"));

            JLabel gameOverTitle = new JLabel("Game Over");
            gameOverTitle.setFont(new Font("SansSerif", Font.BOLD, 48));
            gameOverTitle.setForeground(Color.WHITE);
            gameOverTitle.setAlignmentX(Component.CENTER_ALIGNMENT);

            JLabel gameOverSubtitle = new JLabel("You got got!");
            gameOverSubtitle.setFont(new Font("SansSerif", Font.PLAIN, 20));
            gameOverSubtitle.setForeground(Color.decode("#f0c0c0"));
            gameOverSubtitle.setAlignmentX(Component.CENTER_ALIGNMENT);

            MenuButton retryButton = new MenuButton("Retry");
            retryButton.setAlignmentX(Component.CENTER_ALIGNMENT);
            retryButton.setMaximumSize(new Dimension(200, 50));
            retryButton.addActionListener(e -> {
                // Restart whichever level is currently selected, preserving its rules.
                restartCurrentLevel(currentLevel[0], gamePanel);
                showGame.run();
            });

            MenuButton gameOverMenuButton = new MenuButton("Return to Menu");
            gameOverMenuButton.setAlignmentX(Component.CENTER_ALIGNMENT);
            gameOverMenuButton.setMaximumSize(new Dimension(200, 50));
            gameOverMenuButton.addActionListener(e -> {
                gamePanel.resetGame();
                showMenu.run();
            });

            gameOverPanel.add(Box.createVerticalGlue());
            gameOverPanel.add(gameOverTitle);
            gameOverPanel.add(Box.createVerticalStrut(10));
            gameOverPanel.add(gameOverSubtitle);
            gameOverPanel.add(Box.createVerticalStrut(40));
            gameOverPanel.add(retryButton);
            gameOverPanel.add(Box.createVerticalStrut(10));
            gameOverPanel.add(gameOverMenuButton);
            gameOverPanel.add(Box.createVerticalGlue());

            // --- Level Clear (Win) Screen ---
            JPanel winPanel = new JPanel();
            winPanel.setLayout(new BoxLayout(winPanel, BoxLayout.Y_AXIS));
            winPanel.setBackground(Color.decode("#0a2b14"));

            JLabel winTitle = new JLabel("Level Clear!");
            winTitle.setFont(new Font("SansSerif", Font.BOLD, 48));
            winTitle.setForeground(Color.WHITE);
            winTitle.setAlignmentX(Component.CENTER_ALIGNMENT);

            JLabel winSubtitle = new JLabel("Burnination complete.");
            winSubtitle.setFont(new Font("SansSerif", Font.PLAIN, 20));
            winSubtitle.setForeground(Color.decode("#c0f0cc"));
            winSubtitle.setAlignmentX(Component.CENTER_ALIGNMENT);

            MenuButton nextLevelButton = new MenuButton("Next Level");
            nextLevelButton.setAlignmentX(Component.CENTER_ALIGNMENT);
            nextLevelButton.setMaximumSize(new Dimension(200, 50));
            nextLevelButton.addActionListener(e -> {
                // Advance to the following level if one exists.
                if (currentLevel[0] == 1) {
                    startLevel2.run();
                } else if (currentLevel[0] == 2) {
                    startLevel3.run();
                } else if (currentLevel[0] == 3) {
                    startInfinite.run();
                } else {
                    showMenu.run();
                }
            });

            MenuButton winMenuButton = new MenuButton("Return to Menu");
            winMenuButton.setAlignmentX(Component.CENTER_ALIGNMENT);
            winMenuButton.setMaximumSize(new Dimension(200, 50));
            winMenuButton.addActionListener(e -> {
                gamePanel.resetGame();
                showMenu.run();
            });

            winPanel.add(Box.createVerticalGlue());
            winPanel.add(winTitle);
            winPanel.add(Box.createVerticalStrut(10));
            winPanel.add(winSubtitle);
            winPanel.add(Box.createVerticalStrut(40));
            winPanel.add(nextLevelButton);
            winPanel.add(Box.createVerticalStrut(10));
            winPanel.add(winMenuButton);
            winPanel.add(Box.createVerticalGlue());

            // On a win, record progression and show the level-clear screen. The
            // "Next Level" button is hidden after Level 3 unless Infinite is next.
            gamePanel.setOnWin(panel -> {
                if (currentLevel[0] == 1) {
                    level1Cleared[0] = true;
                } else if (currentLevel[0] == 2) {
                    level2Cleared[0] = true;
                } else if (currentLevel[0] == 3) {
                    level3Cleared[0] = true;
                }
                nextLevelButton.setVisible(currentLevel[0] >= 1 && currentLevel[0] <= 3);
                showWin.run();
            });

            // --- Add all screens to the CardLayout container ---
            cardContainer.add(titlePanel, CARD_TITLE);
            cardContainer.add(menuPanel, CARD_MENU);
            cardContainer.add(gameScreen, CARD_GAME);
            cardContainer.add(gameOverPanel, CARD_GAME_OVER);
            cardContainer.add(winPanel, CARD_WIN);

            // Show title screen first
            cards.show(cardContainer, CARD_TITLE);

            // Set up the frame parameters and make visible
            frame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
            frame.setSize(800, 600);
            frame.setLocationRelativeTo(null);
            frame.add(cardContainer);
            frame.setVisible(true);
        });
    }

    /**
     * Restarts the currently selected level so a Retry replays the same rules the
     * player was just running.
     *
     * @param level     the active level number, or {@link #LEVEL_INFINITE}
     * @param gamePanel the panel to (re)start
     */
    private static void restartCurrentLevel(int level, GamePanel gamePanel) {
        switch (level) {
            case 1:
                gamePanel.startLevel(LevelConfig.LEVEL_1);
                break;
            case 2:
                gamePanel.startLevel(LevelConfig.LEVEL_2);
                break;
            case 3:
                gamePanel.startLevel(LevelConfig.LEVEL_3);
                break;
            default:
                gamePanel.startLevel(LevelConfig.INFINITE);
                break;
        }
    }

    /**
     * Updates a menu button's label to reflect its locked/unlocked state, so a
     * disabled option clearly reads as still locked.
     *
     * @param button   the button to relabel
     * @param baseName the unlocked label text (e.g. "Level 2")
     * @param unlocked whether the option is currently unlocked
     */
    private static void lockLabel(MenuButton button, String baseName, boolean unlocked) {
        button.setText(unlocked ? baseName : baseName + " (Locked)");
    }
}
