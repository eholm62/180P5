import javax.swing.*;
import java.awt.*;

/**
 * MenuButton class
 * A reusable button component for navigating between screens using CardLayout.
 * When clicked, it switches the visible card in the target container to the
 * card identified by {@code targetCard}.
 *
 * @author Elliot Holmes + Qwen3
 * @version December 12, 2026
 */
public class MenuButton extends JButton {

    /**
     * Constructs a MenuButton that navigates to a specific card in a CardLayout.
     *
     * @param text       the button label
     * @param targetCard the name of the card to show when this button is clicked
     * @param container  the container whose CardLayout will be used to switch cards
     */
    public MenuButton(String text, String targetCard, Container container) {
        super(text);
        this.addActionListener(e -> {
            CardLayout cl = (CardLayout) container.getLayout();
            cl.show(container, targetCard);
        });
    }

    /**
     * Constructs a placeholder MenuButton that performs no navigation when
     * clicked. Useful for options that are not yet implemented (e.g. levels
     * and the shop) while still sharing the same button class.
     *
     * @param text the button label
     */
    public MenuButton(String text) {
        super(text);
    }
}
