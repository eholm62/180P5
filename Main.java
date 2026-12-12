import javax.swing.*;
import java.awt.*;

/**
 * Main class
 * Entry point for the game. Sets up a CardLayout-based application with three
 * screens: a title screen, a level-select menu, and the in-game panel.
 * All navigation buttons are instances of MenuButton.
 *
 * @author Purdue CS
 * @version December 12, 2026
 */

public class Main {

    /** Card name for the title screen. */
    private static final String CARD_TITLE = "title";

    /** Card name for the level-select menu screen. */
    private static final String CARD_MENU = "menu";

    /** Card name for the in-game screen. */
    private static final String CARD_GAME = "game";

    // Main method for the program
    public static void main(String[] args) {
        // Run the GUI
        createGUI();
    }

    /*
     * Declares the invokeLater()
     * Builds the CardLayout container with title, menu, and game screens
     * and wires all navigation buttons.
     */
    private static void createGUI() {
        SwingUtilities.invokeLater(() -> {
            // Initialize JFrame
            JFrame frame = new JFrame("Thanks, Trogdor!");

            // Master container that holds all screens via CardLayout
            JPanel cardContainer = new JPanel(new CardLayout());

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

            // --- Level Select / Menu Screen ---
            JPanel menuPanel = new JPanel();
            menuPanel.setLayout(new BoxLayout(menuPanel, BoxLayout.Y_AXIS));
            menuPanel.setBackground(Color.decode("#16213e"));

            JLabel menuTitle = new JLabel("Select Mode");
            menuTitle.setFont(new Font("SansSerif", Font.BOLD, 36));
            menuTitle.setForeground(Color.WHITE);
            menuTitle.setAlignmentX(Component.CENTER_ALIGNMENT);

            // Only "Infinite" is wired to a screen for now; the other options
            // are placeholders that share the same MenuButton class but do
            // nothing yet.
            MenuButton level1Button = new MenuButton("Level 1");
            level1Button.setAlignmentX(Component.CENTER_ALIGNMENT);
            level1Button.setMaximumSize(new Dimension(200, 45));

            MenuButton level2Button = new MenuButton("Level 2");
            level2Button.setAlignmentX(Component.CENTER_ALIGNMENT);
            level2Button.setMaximumSize(new Dimension(200, 45));

            MenuButton level3Button = new MenuButton("Level 3");
            level3Button.setAlignmentX(Component.CENTER_ALIGNMENT);
            level3Button.setMaximumSize(new Dimension(200, 45));

            MenuButton infiniteButton = new MenuButton("Infinite", CARD_GAME, cardContainer);
            infiniteButton.setAlignmentX(Component.CENTER_ALIGNMENT);
            infiniteButton.setMaximumSize(new Dimension(200, 45));

            MenuButton shopButton = new MenuButton("Shop");
            shopButton.setAlignmentX(Component.CENTER_ALIGNMENT);
            shopButton.setMaximumSize(new Dimension(200, 45));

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
            menuPanel.add(shopButton);
            menuPanel.add(Box.createVerticalGlue());

            // --- Game Screen (existing player preview) ---
            GamePanel gamePanel = new GamePanel(Color.decode("#2f7a30"));

            Player player = new Player(375, 275, 50, 50, "yellow_ducky.png");
            gamePanel.addSprite(player);

            // Infinite mode: spawn a pursuing enemy every few seconds.
            gamePanel.enableInfiniteSpawning();

            // CardLayout hides/shows screens, so re-claim keyboard focus each
            // time the game becomes visible to keep player movement responsive.
            gamePanel.addComponentListener(new java.awt.event.ComponentAdapter() {
                @Override
                public void componentShown(java.awt.event.ComponentEvent e) {
                    gamePanel.requestFocusInWindow();
                }
            });

            // Overlay panel with a back button so the player can return to menu
            JPanel gameOverlay = new JPanel(new BorderLayout());
            gameOverlay.setOpaque(false);
            MenuButton backToMenuButton = new MenuButton("Back to Menu", CARD_MENU, cardContainer);
            JPanel topBar = new JPanel(new FlowLayout(FlowLayout.LEFT));
            topBar.setOpaque(false);
            topBar.add(backToMenuButton);
            gameOverlay.add(topBar, BorderLayout.NORTH);

            JPanel gameScreen = new JPanel(new BorderLayout());
            gameScreen.add(gamePanel, BorderLayout.CENTER);
            gameScreen.add(gameOverlay, BorderLayout.NORTH);

            // --- Add all screens to the CardLayout container ---
            cardContainer.add(titlePanel, CARD_TITLE);
            cardContainer.add(menuPanel, CARD_MENU);
            cardContainer.add(gameScreen, CARD_GAME);

            // Show title screen first
            ((CardLayout) cardContainer.getLayout()).show(cardContainer, CARD_TITLE);

            // Set up the frame parameters and make visible
            frame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
            frame.setSize(800, 600);
            frame.setLocationRelativeTo(null);
            frame.add(cardContainer);
            frame.setVisible(true);
        });
    }
}

