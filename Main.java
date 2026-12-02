package swg_eng_rpg;

import javax.swing.SwingUtilities;

/** GUI 실행 진입점. */
public class Main {
    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> new GameFrame().setVisible(true));
    }
}
