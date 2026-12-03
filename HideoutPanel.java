package swg_eng_rpg;

import java.awt.*;
import javax.swing.*;

/** 은신처 화면. 체력 회복과 인벤토리 확인을 하고 탐험(지도)으로 나간다. 규칙은 GameManager가 처리한다. */
public final class HideoutPanel extends JPanel {
    private static final int IMAGE_WIDTH = 370, IMAGE_HEIGHT = 310;

    private final JLabel status = new JLabel("", SwingConstants.CENTER);
    private final JButton rest = GameFrame.button("은신처 정비");

    public HideoutPanel(GameFrame frame, ImageManager images) {
        setLayout(new BorderLayout(12, 12));
        setBackground(GameFrame.BG);
        setBorder(BorderFactory.createEmptyBorder(24, 28, 24, 28));

        JLabel title = new JLabel("은신처", SwingConstants.CENTER);
        title.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 30));
        title.setForeground(GameFrame.ACCENT);
        add(title, BorderLayout.NORTH);

        JLabel hacker = new JLabel(images.get("hacker.idle", IMAGE_WIDTH, IMAGE_HEIGHT));
        hacker.setHorizontalAlignment(SwingConstants.CENTER);
        add(hacker, BorderLayout.CENTER);

        add(buildBottom(frame), BorderLayout.SOUTH);
    }

    private JPanel buildBottom(GameFrame frame) {
        JPanel bottom = new JPanel(new GridLayout(0, 1, 0, 12));
        bottom.setOpaque(false);
        status.setForeground(GameFrame.ACCENT);
        bottom.add(status);
        JLabel description = new JLabel("정비하면 체력이 최대까지 회복됩니다. 복구 프로그램 수량은 그대로입니다.", SwingConstants.CENTER);
        description.setForeground(Color.WHITE);
        bottom.add(description);

        JPanel buttons = new JPanel(new FlowLayout());
        buttons.setOpaque(false);
        rest.addActionListener(e -> frame.rest());
        buttons.add(rest);
        JButton inventory = GameFrame.button("인벤토리");
        inventory.addActionListener(e -> frame.openInventory());
        buttons.add(inventory);
        JButton explore = GameFrame.button("탐험 시작");
        explore.addActionListener(e -> frame.explore());
        buttons.add(explore);
        bottom.add(buttons);
        return bottom;
    }

    public void update(GameManager.GameView v) {
        status.setText(v.playerName + "  |  레벨 " + v.level + "  |  HP " + v.hp + "/" + v.maxHp
                + "  |  공격력 " + v.strength + "  |  EXP " + v.experience + "/" + v.requiredExperience
                + "  |  복구 " + v.recoveryCount + "개");
        // 지도 화면과 같은 방식으로 화면이 조건을 계산한다. GameManager 조회로 옮기는 것은 별도 작업(SOW 8.4).
        rest.setEnabled(v.hp < v.maxHp);
    }
}
