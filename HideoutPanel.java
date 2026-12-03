package swg_eng_rpg;

import java.awt.*;
import java.awt.geom.Path2D;
import javax.swing.*;

/**
 * 은신처 화면. 왼쪽은 은신처 장면과 해커, 오른쪽은 인벤토리다.
 * 체력 회복과 복구 프로그램 사용은 GameFrame을 거쳐 GameManager가 처리한다.
 */
public final class HideoutPanel extends JPanel {
    private static final Color PANEL = new Color(7, 9, 7);
    private static final Color DIM = new Color(90, 100, 90);
    private static final Color SLOT = new Color(14, 17, 14);

    private final JLabel status = new JLabel("", SwingConstants.CENTER);
    private final JButton rest = GameFrame.button("은신처 정비");
    private final InventoryBox inventory;

    public HideoutPanel(GameFrame frame, ImageManager images) {
        setLayout(new BorderLayout(0, 12));
        setBackground(GameFrame.BG);
        setBorder(BorderFactory.createEmptyBorder(20, 28, 20, 28));
        inventory = new InventoryBox(frame);

        add(buildTitle(), BorderLayout.NORTH);
        JPanel center = new JPanel(new GridLayout(1, 2, 18, 0));
        center.setOpaque(false);
        center.add(new Scene(images));
        center.add(inventory);
        add(center, BorderLayout.CENTER);
        add(buildBottom(frame), BorderLayout.SOUTH);
    }

    /** 지도 그림의 "> 네트워크 지도" 제목처럼 밑줄 있는 제목. */
    private JPanel buildTitle() {
        JPanel row = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 0));
        row.setOpaque(false);
        JLabel title = new JLabel("> 은신처");
        title.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 30));
        title.setForeground(GameFrame.ACCENT);
        title.setBorder(BorderFactory.createMatteBorder(0, 0, 4, 0, GameFrame.ACCENT));
        row.add(title);
        return row;
    }

    private JPanel buildBottom(GameFrame frame) {
        // 왼쪽 아래: 상태와 정비, 오른쪽 아래: 탐험 시작
        JPanel bottom = new JPanel(new BorderLayout(20, 0));
        bottom.setOpaque(false);

        JPanel left = new JPanel(new GridLayout(0, 1, 0, 8));
        left.setOpaque(false);
        status.setHorizontalAlignment(SwingConstants.LEFT);
        status.setForeground(GameFrame.ACCENT);
        left.add(status);
        JPanel restRow = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 0));
        restRow.setOpaque(false);
        rest.addActionListener(e -> frame.rest());
        restRow.add(rest);
        left.add(restRow);
        bottom.add(left, BorderLayout.WEST);

        JButton explore = GameFrame.button("탐험 시작");
        explore.setPreferredSize(new Dimension(190, 54));
        explore.addActionListener(e -> frame.explore());
        JPanel right = new JPanel(new BorderLayout());
        right.setOpaque(false);
        right.add(explore, BorderLayout.SOUTH);
        bottom.add(right, BorderLayout.EAST);
        return bottom;
    }

    public void update(GameManager.GameView v) {
        status.setText(v.playerName + "  |  레벨 " + v.level + "  |  HP " + v.hp + "/" + v.maxHp
                + "  |  공격력 " + v.strength + "  |  EXP " + v.experience + "/" + v.requiredExperience
                + "  |  복구 " + v.recoveryCount + "개");
        // 조건을 화면이 직접 계산한다. GameManager 조회로 옮기는 것은 별도 작업(SOW 8.4).
        rest.setEnabled(v.hp < v.maxHp);
        inventory.update(v.recoveryCount, v.hp > 0 && v.hp < v.maxHp && v.recoveryCount > 0);
    }

    // ---- 왼쪽: 은신처 장면 ----

    /** 지도 그림에서 오려 낸 은신처 방 위에 해커가 서 있는 장면. */
    private static final class Scene extends JPanel {
        private static final int ROOM_W = 436, ROOM_H = 173;
        private static final int HACKER_W = 170, HACKER_H = 186;
        /** 방 그림에서 바닥이 있는 높이 비율. 해커의 발을 여기에 맞춰 이름표를 가리지 않게 한다. */
        private static final double FLOOR = 0.75;
        private final ImageIcon room, hacker;

        Scene(ImageManager images) {
            room = images.get("hideout.room", ROOM_W, ROOM_H);
            hacker = images.get("hacker.idle", HACKER_W, HACKER_H);
            setBackground(PANEL);
            setBorder(BorderFactory.createLineBorder(GameFrame.ACCENT, 2));
        }

        @Override
        protected void paintComponent(Graphics g0) {
            super.paintComponent(g0);
            Graphics2D g = (Graphics2D) g0.create();
            g.setFont(new Font(Font.MONOSPACED, Font.PLAIN, 14));
            g.setColor(new Color(55, 70, 55));
            g.drawString("01001010", 18, 36);
            g.drawString("00110100", 38, 56);
            g.drawString("11010011", getWidth() - 110, 80);
            g.drawString("01101000", 24, getHeight() / 2);
            int roomX = (getWidth() - ROOM_W) / 2, roomY = getHeight() - ROOM_H - 14;
            g.drawImage(room.getImage(), roomX, roomY, null);
            g.drawImage(hacker.getImage(), roomX + 2, roomY + (int) (ROOM_H * FLOOR) - HACKER_H, null);
            g.dispose();
        }
    }

    // ---- 오른쪽: 인벤토리 ----

    /** 인벤토리 시안처럼 칸 8개와 선택한 도구의 설명을 보여 준다. 지금 도구는 복구 프로그램 하나다. */
    private static final class InventoryBox extends JPanel {
        private final Slot first = new Slot(true);
        private final JLabel owned = new JLabel();
        private final JButton use = GameFrame.button("사용");

        InventoryBox(GameFrame frame) {
            setLayout(new BorderLayout(0, 10));
            setBackground(PANEL);
            setBorder(BorderFactory.createCompoundBorder(
                    BorderFactory.createLineBorder(GameFrame.ACCENT, 2),
                    BorderFactory.createEmptyBorder(10, 14, 12, 14)));

            JLabel title = new JLabel("▪ 인벤토리 ▪", SwingConstants.CENTER);
            title.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 22));
            title.setForeground(Color.WHITE);
            add(title, BorderLayout.NORTH);

            JPanel body = new JPanel(new BorderLayout(0, 10));
            body.setOpaque(false);
            JPanel grid = new JPanel(new GridLayout(2, 4, 8, 8));
            grid.setOpaque(false);
            grid.add(first);
            for (int i = 1; i < 8; i++) grid.add(new Slot(false));
            body.add(grid, BorderLayout.NORTH);
            body.add(buildDetail(frame), BorderLayout.CENTER);
            add(body, BorderLayout.CENTER);
        }

        private JPanel buildDetail(GameFrame frame) {
            JPanel detail = new JPanel(new BorderLayout(0, 6));
            detail.setBackground(PANEL);
            detail.setBorder(BorderFactory.createLineBorder(DIM));

            JLabel name = new JLabel("  복구 프로그램");
            name.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 18));
            name.setForeground(Color.WHITE);
            name.setOpaque(true);
            name.setBackground(SLOT);
            name.setBorder(BorderFactory.createMatteBorder(0, 0, 2, 0, GameFrame.ACCENT));
            detail.add(name, BorderLayout.NORTH);

            JComponent icon = new JComponent() {
                @Override
                protected void paintComponent(Graphics g) {
                    int size = Math.min(getHeight() - 8, 110);
                    drawRecoveryIcon((Graphics2D) g, (getWidth() - size) / 2, (getHeight() - size) / 2, size);
                }
            };
            detail.add(icon, BorderLayout.CENTER);

            JPanel info = new JPanel(new GridLayout(0, 1, 0, 4));
            info.setOpaque(false);
            info.setBorder(BorderFactory.createEmptyBorder(0, 10, 10, 10));
            JLabel description = new JLabel("체력을 최대 30 회복합니다. 전투 중 사용하면 한 턴을 씁니다.");
            description.setForeground(Color.WHITE);
            info.add(description);
            owned.setForeground(GameFrame.ACCENT);
            info.add(owned);
            use.addActionListener(e -> frame.useRecovery());
            info.add(use);
            detail.add(info, BorderLayout.SOUTH);
            return detail;
        }

        void update(int recoveryCount, boolean usable) {
            first.setCount(recoveryCount);
            owned.setText("보유 수량: " + recoveryCount);
            use.setEnabled(usable);
        }
    }

    /** 인벤토리 칸 하나. 첫 칸만 복구 프로그램이 들어 있고 초록 테두리로 선택 표시한다. */
    private static final class Slot extends JComponent {
        private final boolean filled;
        private int count;

        Slot(boolean filled) {
            this.filled = filled;
            setPreferredSize(new Dimension(80, 80));
        }

        void setCount(int count) {
            this.count = count;
            repaint();
        }

        @Override
        protected void paintComponent(Graphics g0) {
            Graphics2D g = (Graphics2D) g0.create();
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            int w = getWidth(), h = getHeight();
            g.setColor(SLOT);
            g.fillRect(0, 0, w, h);
            g.setColor(filled ? GameFrame.ACCENT : DIM);
            g.setStroke(new BasicStroke(filled ? 3 : 1));
            g.drawRect(1, 1, w - 3, h - 3);
            if (filled) {
                int size = Math.min(w, h) - 36;
                drawRecoveryIcon(g, (w - size) / 2, 10, size);
                g.setColor(Color.WHITE);
                g.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 15));
                String text = "×" + count;
                g.drawString(text, w - g.getFontMetrics().stringWidth(text) - 8, h - 8);
            }
            g.dispose();
        }
    }

    /** 인벤토리 시안의 복구 프로그램 그림: 흰 문서 위에 초록 십자. */
    private static void drawRecoveryIcon(Graphics2D g0, int x, int y, int size) {
        Graphics2D g = (Graphics2D) g0.create();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        double w = size * 0.78, fold = size * 0.24;
        double left = x + (size - w) / 2;
        Path2D doc = new Path2D.Double();
        doc.moveTo(left, y);
        doc.lineTo(left + w - fold, y);
        doc.lineTo(left + w, y + fold);
        doc.lineTo(left + w, y + size);
        doc.lineTo(left, y + size);
        doc.closePath();
        g.setColor(new Color(10, 12, 10));
        g.fill(doc);
        g.setColor(Color.WHITE);
        g.setStroke(new BasicStroke(Math.max(2f, size / 28f)));
        g.draw(doc);
        double cx = left + w / 2, cy = y + size * 0.34, arm = size * 0.14;
        g.setColor(GameFrame.ACCENT);
        g.setStroke(new BasicStroke(Math.max(3f, size / 14f)));
        g.drawLine((int) (cx - arm), (int) cy, (int) (cx + arm), (int) cy);
        g.drawLine((int) cx, (int) (cy - arm), (int) cx, (int) (cy + arm));
        g.setColor(new Color(200, 200, 200));
        g.setStroke(new BasicStroke(Math.max(2f, size / 30f)));
        for (int i = 0; i < 3; i++) {
            int ly = (int) (y + size * (0.60 + i * 0.12));
            g.drawLine((int) (left + w * 0.18), ly, (int) (left + w * (i == 2 ? 0.55 : 0.82)), ly);
        }
        g.dispose();
    }
}
