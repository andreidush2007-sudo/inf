package infection;

import infection.gui.UIBuilder;

import javax.swing.*;

public class Main {

    public static void main(String[] args) {
        SwingUtilities.invokeLater(UIBuilder::buildUI);
    }
}