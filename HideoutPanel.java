package swg_eng_rpg;

import java.awt.*;
import java.awt.geom.Path2D;
import java.awt.image.BufferedImage;
import javax.swing.*;

/**
 * 은신처 화면. 왼쪽 위에 스테이터스, 그 아래 왼쪽 아래에 줄인 은신처 그림, 오른쪽에 인벤토리를 둔다.
 * 체력 회복과 복구 프로그램 사용은 GameFrame을 거쳐 GameManager가 처리한다.
 */
public final class HideoutPanel extends JPanel {
    private static final Color PANEL = new Color(7, 9, 7);
    private static final Color DIM = new Color(90, 100, 90);
    private static final Color SLOT = new Color(14, 17, 14);
    /** 왼쪽 열(스테이터스와 은신처 그림)의 너비. 그림 비율이 3:2라 그림 높이는 이 값의 3분의 2다. */
    private static final int LEFT_WIDTH = 420;

    private final JButton rest = GameFrame.button("정비");
    private final StatusBox status = new StatusBox();
    private final InventoryBox inventory;

    public HideoutPanel(GameFrame frame, ImageManager images) {
        setLayout(new BorderLayout(0, 12));
        setBackground(GameFrame.BG);
        setBorder(BorderFactory.createEmptyBorder(20, 28, 20, 28));
        inventory = new InventoryBox(frame);

        add(buildTitle(), BorderLayout.NORTH);
        add(buildCenter(images), BorderLayout.CENTER);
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

    /** 왼쪽 열은 위에 스테이터스, 아래에 줄인 은신처 그림. 오른쪽은 인벤토리. */
    private JPanel buildCenter(ImageManager images) {
        JPanel center = new JPanel(new BorderLayout(20, 0));
        center.setOpaque(false);

        // 스테이터스가 그림 바로 위에 붙도록 둘을 묶어 왼쪽 아래에 둔다.
        JPanel stack = new JPanel(new BorderLayout(0, 14));
        stack.setOpaque(false);
        stack.add(status, BorderLayout.NORTH);
        stack.add(new Picture(images.original("hideout.bg")), BorderLayout.CENTER);
        JPanel left = new JPanel(new BorderLayout());
        left.setOpaque(false);
        left.add(stack, BorderLayout.SOUTH);
        center.add(left, BorderLayout.WEST);

        JPanel east = new JPanel(new GridBagLayout());
        east.setOpaque(false);
        east.add(inventory);
        center.add(east, BorderLayout.EAST);
        return center;
    }

    /** 왼쪽 아래: 정비, 오른쪽 아래: 탐험 시작 */
    private JPanel buildBottom(GameFrame frame) {
        JPanel bottom = new JPanel(new BorderLayout(20, 0));
        bottom.setOpaque(false);

        JPanel restRow = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 0));
        restRow.setOpaque(false);
        rest.addActionListener(e -> frame.rest());
        restRow.add(rest);
        bottom.add(restRow, BorderLayout.WEST);

        JButton explore = GameFrame.button("탐험 시작");
        explore.setPreferredSize(new Dimension(190, 54));
        explore.addActionListener(e -> frame.explore());
        bottom.add(explore, BorderLayout.EAST);
        return bottom;
    }

    public void update(GameManager.GameView v) {
        status.update(v);
        // 조건을 화면이 직접 계산한다. GameManager 조회로 옮기는 것은 별도 작업(SOW 8.4).
        rest.setEnabled(v.hp < v.maxHp);
        inventory.update(v.recoveryCount, v.hp > 0 && v.hp < v.maxHp && v.recoveryCount > 0);
    }

    // ---- 스테이터스 ----

    /** 이름과 레벨, HP·경험치 막대, 공격력, 복구 수량. 글자는 JLabel이고 막대만 직접 그린다. */
    private static final class StatusBox extends JPanel {
        private final JLabel name = label(20, GameFrame.ACCENT);
        private final JLabel hp = label(14, Color.WHITE);
        private final JLabel exp = label(14, Color.WHITE);
        private final JLabel attack = label(14, Color.WHITE);
        private final JLabel items = label(14, GameFrame.ACCENT);
        private final Bar hpBar = new Bar();
        private final Bar expBar = new Bar();

        StatusBox() {
            setOpaque(false);
            setLayout(new GridBagLayout());
            setBorder(BorderFactory.createCompoundBorder(
                    BorderFactory.createLineBorder(GameFrame.ACCENT, 2),
                    BorderFactory.createEmptyBorder(8, 14, 10, 14)));
            setPreferredSize(new Dimension(LEFT_WIDTH, 150));
            GridBagConstraints c = new GridBagConstraints();
            c.fill = GridBagConstraints.HORIZONTAL;
            c.insets = new Insets(3, 0, 3, 10);
            c.gridx = 0;
            c.gridy = 0;
            c.gridwidth = 2;
            add(name, c);
            c.gridwidth = 1;
            c.gridy = 1;
            add(hp, c);
            c.gridy = 2;
            add(exp, c);
            c.gridy = 3;
            add(attack, c);
            c.gridx = 1;
            c.weightx = 1;
            c.insets = new Insets(3, 0, 3, 0);
            c.gridy = 1;
            add(hpBar, c);
            c.gridy = 2;
            add(expBar, c);
            c.gridy = 3;
            add(items, c);
        }

        private static JLabel label(int size, Color color) {
            JLabel l = new JLabel();
            l.setFont(new Font(Font.SANS_SERIF, Font.BOLD, size));
            l.setForeground(color);
            return l;
        }

        void update(GameManager.GameView v) {
            name.setText(v.playerName + "  ·  레벨 " + v.level);
            hp.setText("HP " + v.hp + "/" + v.maxHp);
            exp.setText("EXP " + v.experience + "/" + v.requiredExperience);
            attack.setText("공격력 " + v.strength);
            items.setText("복구 " + v.recoveryCount + "개");
            double hpRate = (double) v.hp / v.maxHp;
            hpBar.set(hpRate, hpRate < 0.3 ? new Color(255, 90, 70) : GameFrame.ACCENT);
            expBar.set((double) v.experience / v.requiredExperience, new Color(60, 200, 170));
        }

        @Override
        protected void paintComponent(Graphics g) {
            g.setColor(new Color(7, 9, 7, 225));
            g.fillRect(0, 0, getWidth(), getHeight());
            super.paintComponent(g);
        }
    }

    /** 0~1 비율을 보여 주는 가로 막대. */
    private static final class Bar extends JComponent {
        private double rate;
        private Color color = GameFrame.ACCENT;

        Bar() {
            setPreferredSize(new Dimension(150, 16));
        }

        void set(double rate, Color color) {
            this.rate = Math.max(0, Math.min(1, rate));
            this.color = color;
            repaint();
        }

        @Override
        protected void paintComponent(Graphics g) {
            int w = getWidth(), h = 14, y = (getHeight() - h) / 2;
            g.setColor(SLOT);
            g.fillRect(0, y, w, h);
            g.setColor(color);
            g.fillRect(2, y + 2, (int) Math.round((w - 4) * rate), h - 4);
            g.setColor(DIM);
            g.drawRect(0, y, w - 1, h - 1);
        }
    }

    // ---- 줄인 은신처 그림 ----

    /** 은신처 그림을 줄여서 왼쪽 아래에 맞춰 그린다. 크기가 같으면 다시 줄이지 않는다. */
    private static final class Picture extends JComponent {
        private final BufferedImage source;
        private BufferedImage scaled;

        Picture(BufferedImage source) {
            this.source = source;
            setBorder(BorderFactory.createLineBorder(GameFrame.ACCENT, 2));
            int inner = LEFT_WIDTH - 4;
            setPreferredSize(new Dimension(LEFT_WIDTH, inner * 2 / 3 + 4));
        }

        @Override
        protected void paintComponent(Graphics g) {
            Insets in = getInsets();
            int w = getWidth() - in.left - in.right, h = getHeight() - in.top - in.bottom;
            g.setColor(PANEL);
            g.fillRect(in.left, in.top, w, h);
            if (source == null || w <= 0 || h <= 0) return;
            double ratio = Math.min((double) w / source.getWidth(), (double) h / source.getHeight());
            int tw = Math.max(1, (int) Math.round(source.getWidth() * ratio));
            int th = Math.max(1, (int) Math.round(source.getHeight() * ratio));
            if (scaled == null || scaled.getWidth() != tw || scaled.getHeight() != th) scaled = shrink(source, tw, th);
            g.drawImage(scaled, in.left, in.top + h - th, null);
        }
    }

    /** 큰 그림을 한 번에 확 줄이면 거칠어지므로 절반씩 줄여 가며 목표 크기에 맞춘다. */
    private static BufferedImage shrink(BufferedImage source, int width, int height) {
        BufferedImage current = source;
        int w = source.getWidth(), h = source.getHeight();
        while (w / 2 >= width && h / 2 >= height) {
            w /= 2;
            h /= 2;
            current = resize(current, w, h);
        }
        return resize(current, width, height);
    }

    private static BufferedImage resize(BufferedImage source, int width, int height) {
        BufferedImage out = new BufferedImage(width, height, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = out.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
        g.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);
        g.drawImage(source, 0, 0, width, height, null);
        g.dispose();
        return out;
    }

    // ---- 인벤토리 ----

    /** 인벤토리 시안 모양: 초록 테두리, 제목 양쪽 줄, 왼쪽에 칸 8개, 오른쪽에 선택한 도구 설명. 지금 도구는 복구 프로그램 하나다. */
    private static final class InventoryBox extends JPanel {
        private final Slot first = new Slot(true);
        private final JLabel owned = new JLabel();
        private final JButton use = GameFrame.button("사용");

        InventoryBox(GameFrame frame) {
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
            body.add(buildDetail(frame), c);
            add(body, BorderLayout.CENTER);
            setPreferredSize(new Dimension(520, 330));
        }

        private JPanel buildGrid() {
            JPanel grid = new JPanel(new GridLayout(2, 4, 6, 6));
            grid.setBackground(new Color(10, 12, 10, 235));
            grid.setBorder(BorderFactory.createCompoundBorder(
                    BorderFactory.createLineBorder(DIM),
                    BorderFactory.createEmptyBorder(8, 8, 8, 8)));
            grid.add(first);
            for (int i = 1; i < 8; i++) grid.add(new Slot(false));
            return grid;
        }

        private JPanel buildDetail(GameFrame frame) {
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

            JComponent icon = new JComponent() {
                @Override
                protected void paintComponent(Graphics g) {
                    int size = Math.min(getHeight() - 8, 84);
                    drawRecoveryIcon((Graphics2D) g, (getWidth() - size) / 2, (getHeight() - size) / 2, size);
                }
            };
            detail.add(icon, BorderLayout.CENTER);

            JPanel info = new JPanel(new BorderLayout(0, 4));
            info.setOpaque(false);
            info.setBorder(BorderFactory.createEmptyBorder(0, 8, 8, 8));
            JTextArea description = new JTextArea("체력을 최대 30 회복합니다. 전투 중 사용하면 한 턴을 씁니다.");
            description.setEditable(false);
            description.setFocusable(false);
            description.setLineWrap(true);
            description.setWrapStyleWord(true);
            description.setOpaque(true);
            description.setBackground(new Color(10, 12, 10));
            description.setForeground(Color.WHITE);
            description.setFont(new Font(Font.SANS_SERIF, Font.PLAIN, 12));
            info.add(description, BorderLayout.NORTH);

            JPanel low = new JPanel(new GridLayout(0, 1, 0, 6));
            low.setOpaque(false);
            low.setBorder(BorderFactory.createMatteBorder(1, 0, 0, 0, GameFrame.ACCENT));
            owned.setForeground(GameFrame.ACCENT);
            owned.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 13));
            low.add(owned);
            use.setBorder(BorderFactory.createLineBorder(GameFrame.ACCENT, 2));
            use.addActionListener(e -> frame.useRecovery());
            low.add(use);
            info.add(low, BorderLayout.SOUTH);
            detail.add(info, BorderLayout.SOUTH);
            return detail;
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

        void update(int recoveryCount, boolean usable) {
            first.setCount(recoveryCount);
            owned.setText("보유 수량: " + recoveryCount);
            use.setEnabled(usable);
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
