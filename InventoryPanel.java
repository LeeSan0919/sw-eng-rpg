package swg_eng_rpg;

import java.awt.*;
import java.awt.event.*;
import java.awt.geom.Path2D;
import javax.swing.*;

/**
 * 인벤토리(SOW 7.4, 10.1). 두 부분으로 나뉜다.
 * <ul>
 *   <li>{@link InventoryBox}: 시안 모양의 인벤토리 본체. 은신처 화면은 이것만 붙여 쓴다.</li>
 *   <li>InventoryPanel: 지도·전투 화면 위에 덮는 막. 반투명 막 가운데에 InventoryBox를 띄운다.
 *       닫기 버튼, Esc, 막(바깥) 클릭으로 닫는다.</li>
 * </ul>
 * 게임 데이터는 GameView로 읽기만 하고, 복구 프로그램 사용은 GameFrame을 거쳐 GameManager가 처리한다.
 */
public final class InventoryPanel extends JPanel {
    private static final Color DIM = new Color(90, 100, 90);
    private static final Color SLOT = new Color(14, 17, 14);

    public InventoryPanel(GameFrame frame, GameManager.GameView view, boolean usable) {
        setOpaque(false);
        setFocusable(true);
        setFocusCycleRoot(true);
        setLayout(new GridBagLayout());

        // 사용하기 전에 막부터 닫는다. 전투 중이면 바로 회복 연출이 보이고, 전투 밖이면 바뀐 수량이 뒤 화면에 반영된다.
        InventoryBox box = new InventoryBox(() -> { frame.closeOverlay(); frame.useRecoveryItem(); }, frame::closeOverlay);
        box.update(view.recoveryCount, usable);
        add(box);

        // 막이 클릭을 받으므로 뒤 화면의 버튼은 눌리지 않는다. 상자 바깥을 누르면 닫는다.
        addMouseListener(new MouseAdapter() {
            @Override
            public void mousePressed(MouseEvent e) {
                if (!box.getBounds().contains(e.getPoint())) frame.closeOverlay();
            }
        });
        getInputMap(WHEN_IN_FOCUSED_WINDOW).put(KeyStroke.getKeyStroke(KeyEvent.VK_ESCAPE, 0), "close");
        getActionMap().put("close", new AbstractAction() {
            @Override
            public void actionPerformed(ActionEvent e) {
                frame.closeOverlay();
            }
        });
    }

    /** 화면 전체를 덮는 반투명 막. */
    @Override
    protected void paintComponent(Graphics g) {
        g.setColor(new Color(0, 0, 0, 190));
        g.fillRect(0, 0, getWidth(), getHeight());
    }

    /**
     * 인벤토리 시안 모양: 초록 테두리, 제목 양쪽 줄, 왼쪽에 칸 8개, 오른쪽에 선택한 도구 설명.
     * 지금 도구는 복구 프로그램 하나다.
     */
    static final class InventoryBox extends JPanel {
        private final Slot recoverySlot = new Slot(true);
        private final JLabel ownedLabel = new JLabel();
        private final JButton useButton = GameFrame.button("사용");

        /**
         * @param onUse   사용 버튼을 눌렀을 때 할 일
         * @param onClose 닫기 버튼을 눌렀을 때 할 일. null이면 닫기 버튼을 두지 않는다(은신처처럼 화면에 붙박이일 때).
         */
        InventoryBox(Runnable onUse, Runnable onClose) {
            setOpaque(false);
            setLayout(new BorderLayout(0, 10));
            setBorder(BorderFactory.createCompoundBorder(
                    BorderFactory.createLineBorder(GameFrame.ACCENT, 2),
                    BorderFactory.createEmptyBorder(8, 14, 14, 14)));
            add(new Header(), BorderLayout.NORTH);

            JPanel body = new JPanel(new GridBagLayout());
            body.setOpaque(false);
            GridBagConstraints c = new GridBagConstraints();
            c.fill = GridBagConstraints.BOTH;
            c.weighty = 1;
            c.gridx = 0;
            c.weightx = 0.58;
            c.insets = new Insets(0, 0, 0, 10);
            body.add(buildGrid(), c);
            c.gridx = 1;
            c.weightx = 0.42;
            c.insets = new Insets(0, 0, 0, 0);
            body.add(buildDetail(onUse, onClose), c);
            add(body, BorderLayout.CENTER);
            setPreferredSize(new Dimension(520, 330));
        }

        private JPanel buildGrid() {
            JPanel grid = new JPanel(new GridLayout(2, 4, 6, 6));
            grid.setBackground(new Color(10, 12, 10, 235));
            grid.setBorder(BorderFactory.createCompoundBorder(
                    BorderFactory.createLineBorder(DIM),
                    BorderFactory.createEmptyBorder(8, 8, 8, 8)));
            grid.add(recoverySlot);
            for (int i = 1; i < 8; i++) grid.add(new Slot(false));
            return grid;
        }

        private JPanel buildDetail(Runnable onUse, Runnable onClose) {
            JPanel detail = new JPanel(new BorderLayout(0, 4));
            detail.setBackground(new Color(10, 12, 10, 235));
            detail.setBorder(BorderFactory.createLineBorder(GameFrame.ACCENT, 2));

            JLabel name = new JLabel("  복구 프로그램");
            name.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 15));
            name.setForeground(Color.WHITE);
            name.setOpaque(true);
            name.setBackground(SLOT);
            name.setBorder(BorderFactory.createMatteBorder(0, 0, 2, 0, GameFrame.ACCENT));
            name.setPreferredSize(new Dimension(10, 30));
            detail.add(name, BorderLayout.NORTH);

            detail.add(new RecoveryIcon(), BorderLayout.CENTER);

            JPanel info = new JPanel(new BorderLayout(0, 4));
            info.setOpaque(false);
            info.setBorder(BorderFactory.createEmptyBorder(0, 8, 8, 8));
            info.add(buildDescription(), BorderLayout.NORTH);
            info.add(buildFooter(onUse, onClose), BorderLayout.SOUTH);
            detail.add(info, BorderLayout.SOUTH);
            return detail;
        }

        /** 도구 설명 글상자. */
        private static JTextArea buildDescription() {
            JTextArea description = new JTextArea("체력을 최대 30 회복합니다. 전투 중 사용하면 한 턴을 씁니다.");
            description.setEditable(false);
            description.setFocusable(false);
            description.setLineWrap(true);
            description.setWrapStyleWord(true);
            // 줄바꿈 글상자는 첫 배치 때 너비를 몰라 한 줄 높이만 잡는다. 덮는 인벤토리는 한 번만 배치되므로 세 줄을 미리 확보한다.
            description.setRows(3);
            description.setOpaque(true);
            description.setBackground(new Color(10, 12, 10));
            description.setForeground(Color.WHITE);
            description.setFont(new Font(Font.SANS_SERIF, Font.PLAIN, 12));
            return description;
        }

        /** 보유 수량과 버튼. 시안처럼 [사용][닫기]를 한 줄에 두고, 닫기가 없으면 [사용]만 둔다. */
        private JPanel buildFooter(Runnable onUse, Runnable onClose) {
            JPanel low = new JPanel(new GridLayout(0, 1, 0, 6));
            low.setOpaque(false);
            low.setBorder(BorderFactory.createMatteBorder(1, 0, 0, 0, GameFrame.ACCENT));
            ownedLabel.setForeground(GameFrame.ACCENT);
            ownedLabel.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 13));
            low.add(ownedLabel);
            useButton.setBorder(BorderFactory.createLineBorder(GameFrame.ACCENT, 2));
            useButton.addActionListener(e -> onUse.run());
            if (onClose == null) {
                low.add(useButton);
            } else {
                JButton close = GameFrame.button("닫기");
                close.setForeground(Color.WHITE);
                close.setBorder(BorderFactory.createLineBorder(DIM, 2));
                close.addActionListener(e -> onClose.run());
                JPanel buttons = new JPanel(new GridLayout(1, 2, 6, 0));
                buttons.setOpaque(false);
                buttons.add(useButton);
                buttons.add(close);
                low.add(buttons);
            }
            return low;
        }

        @Override
        protected void paintComponent(Graphics g0) {
            Graphics2D g = (Graphics2D) g0.create();
            g.setColor(new Color(7, 9, 7, 225));
            g.fillRect(0, 0, getWidth(), getHeight());
            // 시안의 네 모서리 이진수 장식
            g.setFont(new Font(Font.MONOSPACED, Font.PLAIN, 10));
            g.setColor(new Color(70, 110, 40));
            String[] code = {"01011001", "00100110", "01001011"};
            for (int i = 0; i < code.length; i++) {
                g.drawString(code[i], 8, 20 + i * 11);
                g.drawString(code[(i + 1) % 3], getWidth() - 58, 20 + i * 11);
            }
            g.dispose();
            super.paintComponent(g0);
        }

        /** 보유 수량과 사용 가능 여부를 화면에 반영한다. 가능 여부는 호출하는 쪽(GameFrame·HideoutPanel)이 정해 넘긴다. */
        void update(int recoveryCount, boolean usable) {
            recoverySlot.setCount(recoveryCount);
            ownedLabel.setText("보유 수량: " + recoveryCount);
            useButton.setEnabled(usable);
        }
    }

    /** 상세 칸의 큰 복구 프로그램 그림. 칸 높이에 맞춰 최대 84px로 그린다. */
    private static final class RecoveryIcon extends JComponent {
        @Override
        protected void paintComponent(Graphics g) {
            int size = Math.min(getHeight() - 8, 84);
            drawRecoveryIcon((Graphics2D) g, (getWidth() - size) / 2, (getHeight() - size) / 2, size);
        }
    }

    /** 제목: 양쪽 줄과 가운데 "▪ 인벤토리 ▪". */
    private static final class Header extends JComponent {
        Header() {
            setPreferredSize(new Dimension(10, 40));
        }

        @Override
        protected void paintComponent(Graphics g0) {
            Graphics2D g = (Graphics2D) g0.create();
            g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
            g.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 22));
            String text = "인벤토리";
            int textWidth = g.getFontMetrics().stringWidth(text);
            int cx = getWidth() / 2, cy = getHeight() / 2;
            g.setColor(Color.WHITE);
            g.drawString(text, cx - textWidth / 2, cy + 8);
            g.setColor(GameFrame.ACCENT);
            g.fillRect(cx - textWidth / 2 - 16, cy - 2, 5, 5);
            g.fillRect(cx + textWidth / 2 + 11, cy - 2, 5, 5);
            g.drawLine(60, cy, cx - textWidth / 2 - 28, cy);
            g.drawLine(cx + textWidth / 2 + 28, cy, getWidth() - 60, cy);
            g.dispose();
        }
    }

    /** 인벤토리 칸 하나. 첫 칸만 복구 프로그램이 들어 있고 초록 테두리와 모서리 표시로 선택돼 있다. */
    private static final class Slot extends JComponent {
        private final boolean filled;
        private int count;

        Slot(boolean filled) {
            this.filled = filled;
            setPreferredSize(new Dimension(58, 72));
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
                g.setStroke(new BasicStroke(2));
                int m = 6, len = 8;
                g.drawLine(m, m, m + len, m);
                g.drawLine(m, m, m, m + len);
                g.drawLine(w - m, m, w - m - len, m);
                g.drawLine(w - m, m, w - m, m + len);
                g.drawLine(m, h - m, m + len, h - m);
                g.drawLine(m, h - m, m, h - m - len);
                g.drawLine(w - m, h - m, w - m - len, h - m);
                g.drawLine(w - m, h - m, w - m, h - m - len);
                int size = Math.min(w - 20, h - 34);
                drawRecoveryIcon(g, (w - size) / 2, 12, size);
                g.setColor(Color.WHITE);
                g.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 13));
                String text = "×" + count;
                g.drawString(text, w - g.getFontMetrics().stringWidth(text) - 9, h - 10);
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
