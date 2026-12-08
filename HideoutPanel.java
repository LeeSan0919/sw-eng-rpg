package swg_eng_rpg;

import java.awt.*;
import java.awt.image.BufferedImage;
import javax.swing.*;

/**
 * 은신처 화면. 은신처 그림을 화면 전체 배경으로 깔고, 그 위에 왼쪽 스테이터스와 오른쪽 인벤토리를 올린다.
 * 그림의 컴퓨터와 캐릭터는 왼쪽 아래에 있고, 스테이터스는 그 바로 위에 놓인다.
 * 체력 회복과 복구 프로그램 사용은 GameFrame을 거쳐 GameManager가 처리한다.
 */
public final class HideoutPanel extends JPanel {
    private static final Color PANEL = new Color(7, 9, 7);
    private static final Color DIM = new Color(90, 100, 90);
    private static final Color SLOT = new Color(14, 17, 14);
    /** 왼쪽 열(스테이터스)의 너비. */
    private static final int LEFT_WIDTH = 420;
    /** 스테이터스 아래에 비워 두는 높이. 배경 그림의 컴퓨터와 캐릭터가 이 자리에 보인다. */
    private static final int SCENE_HEIGHT = 281;

    private final BufferedImage background;
    private BufferedImage scaledBackground;
    private final JButton restButton = GameFrame.button("정비");
    private final StatusBox status = new StatusBox();
    private final InventoryPanel.InventoryBox inventory;

    public HideoutPanel(GameFrame frame, ImageManager images) {
        background = images.original("hideout.bg");
        setLayout(new BorderLayout(0, 12));
        setBackground(GameFrame.BG);
        setBorder(BorderFactory.createEmptyBorder(20, 28, 20, 28));
        inventory = new InventoryPanel.InventoryBox(frame::useRecoveryItem, null);

        add(buildTitle(), BorderLayout.NORTH);
        add(buildCenter(), BorderLayout.CENTER);
        add(buildBottom(frame), BorderLayout.SOUTH);
    }

    /** 은신처 그림을 화면에 가득 채운다. 컴퓨터와 캐릭터가 있는 왼쪽 아래가 잘리지 않게 왼쪽·아래 기준으로 맞춘다. */
    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);
        if (background == null || getWidth() <= 0 || getHeight() <= 0) return;
        if (scaledBackground == null || scaledBackground.getWidth() != getWidth() || scaledBackground.getHeight() != getHeight()) {
            scaledBackground = fill(background, getWidth(), getHeight());
        }
        g.drawImage(scaledBackground, 0, 0, null);
    }

    private static BufferedImage fill(BufferedImage source, int width, int height) {
        double ratio = Math.max((double) width / source.getWidth(), (double) height / source.getHeight());
        int w = (int) Math.ceil(source.getWidth() * ratio), h = (int) Math.ceil(source.getHeight() * ratio);
        BufferedImage out = new BufferedImage(width, height, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = out.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
        g.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);
        g.drawImage(source, 0, height - h, w, h, null);
        g.dispose();
        return out;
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

    /** 왼쪽 열은 스테이터스와 그 아래의 빈 자리(배경 그림의 장면이 보인다). 오른쪽은 인벤토리. */
    private JPanel buildCenter() {
        JPanel center = new JPanel(new BorderLayout(20, 0));
        center.setOpaque(false);

        // 스테이터스가 장면 바로 위에 오도록 빈 자리와 묶어 왼쪽 아래에 둔다.
        JPanel stack = new JPanel(new BorderLayout(0, 14));
        stack.setOpaque(false);
        stack.add(status, BorderLayout.NORTH);
        stack.add(Box.createRigidArea(new Dimension(LEFT_WIDTH, SCENE_HEIGHT)), BorderLayout.CENTER);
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
        restButton.addActionListener(e -> frame.restAtHideout());
        restRow.add(restButton);
        bottom.add(restRow, BorderLayout.WEST);

        JButton explore = GameFrame.button("탐험 시작");
        explore.setPreferredSize(new Dimension(190, 54));
        explore.addActionListener(e -> frame.explore());
        bottom.add(explore, BorderLayout.EAST);
        return bottom;
    }

    public void update(GameManager.GameView v) {
        status.update(v);
        // 버튼 활성화는 GameManager가 정한 값(canRest, canUseRecoveryItem)을 그대로 쓴다.
        restButton.setEnabled(v.canRest);
        inventory.update(v.recoveryCount, v.canUseRecoveryItem);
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

    /** 0~1 비율을 보여 주는 가로 막대. 굵기는 만들 때 정한다(기본 14px). */
    static final class Bar extends JComponent {
        private final int thickness;
        private double rate;
        private Color color = GameFrame.ACCENT;

        Bar() {
            this(14);
        }

        Bar(int thickness) {
            this.thickness = thickness;
            setPreferredSize(new Dimension(150, thickness + 2));
        }

        void set(double rate, Color color) {
            this.rate = Math.max(0, Math.min(1, rate));
            this.color = color;
            repaint();
        }

        @Override
        protected void paintComponent(Graphics g) {
            int w = getWidth(), h = thickness, y = (getHeight() - h) / 2;
            g.setColor(SLOT);
            g.fillRect(0, y, w, h);
            g.setColor(color);
            g.fillRect(2, y + 2, (int) Math.round((w - 4) * rate), h - 4);
            g.setColor(DIM);
            g.drawRect(0, y, w - 1, h - 1);
        }
    }
}
