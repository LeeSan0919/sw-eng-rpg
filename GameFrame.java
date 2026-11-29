package swg_eng_rpg;

import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.awt.FlowLayout;
import java.awt.Font;
import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.SwingConstants;
import javax.swing.SwingUtilities;

/**
 * 게임 창 하나. CardLayout으로 화면(카드)을 겹쳐 두고 이름으로 하나만 보여 준다.
 * 지금은 뼈대 단계라 각 화면은 이름표와 이동 버튼만 있는 빈 패널이다.
 */
public class GameFrame extends JFrame {
    // 화면 이름. SOW 10.1 상태도의 화면과 같다.
    public static final String START = "START";
    public static final String HIDEOUT = "HIDEOUT";
    public static final String MAP = "MAP";
    public static final String BATTLE = "BATTLE";
    public static final String RESULT = "RESULT";
    public static final String CLEAR = "CLEAR";

    private static final String[] SCREENS = {START, HIDEOUT, MAP, BATTLE, RESULT, CLEAR};

    private final CardLayout cards = new CardLayout();
    private final JPanel root = new JPanel(cards);

    public GameFrame() {
        super("보안 RPG");
        for (String name : SCREENS) {
            root.add(placeholder(name), name); // 이름으로 카드를 등록
        }
        add(root);
        setDefaultCloseOperation(EXIT_ON_CLOSE);
        setSize(960, 640);
        setLocationRelativeTo(null);
    }

    /** 화면을 이름으로 바꾼다. 다른 패널들은 이 메서드로만 화면을 전환한다. */
    public void showScreen(String name) {
        cards.show(root, name);
    }

    // 뼈대용 임시 화면: 큰 이름표 + 다른 모든 화면으로 가는 버튼
    private JPanel placeholder(String name) {
        JPanel p = new JPanel(new BorderLayout());
        JLabel title = new JLabel(name, SwingConstants.CENTER);
        title.setFont(title.getFont().deriveFont(Font.BOLD, 32f));
        p.add(title, BorderLayout.CENTER);

        JPanel nav = new JPanel(new FlowLayout());
        for (String target : SCREENS) {
            if (!target.equals(name)) {
                JButton b = new JButton(target);
                b.addActionListener(e -> showScreen(target));
                nav.add(b);
            }
        }
        p.add(nav, BorderLayout.SOUTH);
        return p;
    }

    public static void main(String[] args) {
        // Swing 화면은 이벤트 스레드에서 만들어야 안전하다.
        SwingUtilities.invokeLater(() -> {
            GameFrame f = new GameFrame();
            f.showScreen(START);
            f.setVisible(true);
        });
    }
}
