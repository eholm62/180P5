import javax.swing.*;
import java.awt.*;
import java.awt.event.ActionEvent;
import java.awt.event.KeyEvent;
import java.util.ArrayList;

/**
 * GamePanel class
 * A class that extends JPanel
 * Constructor sets background color, initializes the sprite array, and starts an animation timer
 *
 * @author Purdue CS
 * @version April 10, 2026
 */

class GamePanel extends JPanel {
    // A list that contains the sprites to be animated
    private final ArrayList<Sprite> sprites;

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

        // Sets a basic timer that updates entities then repaints on a set interval
        new Timer(16, e -> {
            // Advance simulation for any Entity sprites (handles movement + bounds)
            for (Sprite s : sprites) {
                if (s instanceof Entity) {
                    ((Entity) s).update();
                }
            }
            repaint();
        }).start();
    }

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


