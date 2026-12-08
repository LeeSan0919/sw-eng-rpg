package swg_eng_rpg;

import java.awt.*;
import java.awt.geom.Path2D;
import java.util.EnumMap;
import java.util.function.IntConsumer;
import javax.swing.*;
import javax.swing.text.BadLocationException;
import javax.swing.text.SimpleAttributeSet;
import javax.swing.text.StyleConstants;

/** 전투 계산은 GameManager에 위임하고 반환된 시점별 결과만 표시한다. */
public final class BattlePanel extends JPanel {
    /** 이벤트 한 개를 화면에 보여 주는 연출. 이벤트 종류마다 하나씩 있다. */
    private interface EventPresenter {
        void show(ActionResult.BattleEvent event);
    }

    private static final int IMAGE_WIDTH = 370, IMAGE_HEIGHT = 310;
    /** 일반 적 칸. 세로로 긴 그림(백신·인증)도 칸 높이를 채우도록 해 해커 칸보다 크게 잡는다. */
    private static final int ENEMY_WIDTH = 460, ENEMY_HEIGHT = 400;
    /** 보스(중앙 보안 시스템)는 가장 크게 그린다. 최소 창(1040x760)의 적 칸 높이(520)를 넘지 않는 값이다. */
    private static final int BOSS_WIDTH = 460, BOSS_HEIGHT = 500;
    private static final String BOSS_KEY = "core_guard";
    /** 필살기 그림은 검은 바탕의 세로 포스터라 해커 칸 높이(최소 520)를 거의 다 채우도록 크게 그린다. */
    private static final int ULTIMATE_WIDTH = 460, ULTIMATE_HEIGHT = 520;
    private static final Color ENEMY_COLOR = new Color(255, 80, 170);
    private static final Color LOW_HP = new Color(255, 90, 70);
    private static final Color LOG_BG = new Color(8, 10, 8);
    /** 전투 로그의 말하는 쪽. 접두사와 색으로 해커·적·시스템을 구분한다. */
    private enum Side {
        HACKER("> ", GameFrame.ACCENT), ENEMY("< ", ENEMY_COLOR), SYSTEM("# ", new Color(150, 160, 150));

        final String prefix;
        final Color color;

        Side(String prefix, Color color) {
            this.prefix = prefix;
            this.color = color;
        }
    }
    /** 번쩍임·흔들림 한 단계의 길이(ms). 피격 → 평상시 → 피격 → 평상시 순으로 바뀐다. */
    private static final int FLASH_MS = 120;
    /** 해커가 맞았을 때 그림이 좌우로 흔들리는 거리(px). */
    private static final int SHAKE_PX = 8;
    /** 체력 막대 굵기(px). 은신처 막대(14px)보다 얇게 해 전투 상단을 덜 무겁게 한다. */
    private static final int BAR_THICKNESS = 12;
    /** 해커와 적의 체력 막대 사이 간격(px). 두 막대가 붙어 보이지 않도록 넓게 둔다. */
    private static final int BAR_GAP = 56;
    /** 방어막 단계별 퍼짐(0~1)과 진하기(0~255). 가운데에서 퍼졌다가 흐려지고 사라진다. */
    private static final double[] GUARD_REACH = {0.5, 1, 1, 0};
    private static final int[] GUARD_ALPHA = {255, 255, 110, 0};

    /** 이벤트 한 개를 보여 주는 시간(ms). 화면을 보며 조정할 때는 여기만 바꾼다. */
    private static final EnumMap<ActionResult.EventType, Integer> DELAY_MS = new EnumMap<>(ActionResult.EventType.class);
    static {
        for (ActionResult.EventType type : ActionResult.EventType.values()) DELAY_MS.put(type, 600);
        DELAY_MS.put(ActionResult.EventType.AI_AGENT, 1500);
        DELAY_MS.put(ActionResult.EventType.VICTORY, 1000);
        DELAY_MS.put(ActionResult.EventType.DEFEAT, 1000);
        DELAY_MS.put(ActionResult.EventType.REWARD, 1000);
    }

    private final GameFrame frame;
    private final GameManager game;
    private final ImageManager images;
    private final Portrait hacker = new Portrait();
    private final JLabel enemy = new JLabel();
    private final JLabel title = new JLabel();
    private final JLabel stats = new JLabel();
    private final JLabel hackerHp = label(Color.WHITE);
    private final JLabel enemyHp = label(Color.WHITE);
    private final HideoutPanel.Bar hackerBar = new HideoutPanel.Bar(BAR_THICKNESS);
    private final HideoutPanel.Bar enemyBar = new HideoutPanel.Bar(BAR_THICKNESS);
    private final JTextPane log = new JTextPane();
    private final EnumMap<BattleAction, JButton> actions = new EnumMap<>(BattleAction.class);
    private final EnumMap<ActionResult.EventType, EventPresenter> presenters = new EnumMap<>(ActionResult.EventType.class);
    private final JButton inventory = GameFrame.button("인벤토리");
    private Timer timer;
    /** 적과 해커의 연출 타이머. resetScene()이 이전 연출을 멈추고, 새 연출이 이어서 시작한다. */
    private Timer enemyMotion, hackerMotion;
    private boolean presenting;
    private int generation;
    private String enemyKey;
    private boolean defending;

    public BattlePanel(GameFrame frame, GameManager game, ImageManager images) {
        this.frame = frame;
        this.game = game;
        this.images = images;
        setLayout(new BorderLayout(10, 10));
        setBackground(GameFrame.BG);
        setBorder(BorderFactory.createEmptyBorder(15, 20, 15, 20));
        add(buildTop(), BorderLayout.NORTH);
        add(buildPortraits(), BorderLayout.CENTER);
        add(buildBottom(), BorderLayout.SOUTH);
        registerPresenters();
    }

    /** 첫 줄: 지역·적 이름(왼쪽)과 레벨·AI·복구·턴(오른쪽). 둘째 줄: 해커와 적의 체력 막대를 칸 너비에 맞춰 나란히 둔다. */
    private JPanel buildTop() {
        JPanel top = new JPanel(new GridLayout(2, 1));
        top.setOpaque(false);
        title.setForeground(GameFrame.ACCENT);
        stats.setForeground(Color.WHITE);
        JPanel head = new JPanel(new BorderLayout());
        head.setOpaque(false);
        head.add(title, BorderLayout.WEST);
        head.add(stats, BorderLayout.EAST);
        JPanel bars = new JPanel(new GridLayout(1, 2, BAR_GAP, 0));
        bars.setOpaque(false);
        bars.add(hpRow(hackerHp, hackerBar));
        bars.add(hpRow(enemyHp, enemyBar));
        top.add(head);
        top.add(bars);
        return top;
    }

    private static JPanel hpRow(JLabel text, JComponent bar) {
        JPanel row = new JPanel(new BorderLayout(10, 0));
        row.setOpaque(false);
        row.add(text, BorderLayout.WEST);
        row.add(bar, BorderLayout.CENTER);
        return row;
    }

    private static JLabel label(Color color) {
        JLabel l = new JLabel();
        l.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 14));
        l.setForeground(color);
        return l;
    }

    private JPanel buildPortraits() {
        JPanel portraits = new JPanel(new GridLayout(1, 2, 15, 0));
        portraits.setOpaque(false);
        hacker.setHorizontalAlignment(SwingConstants.CENTER);
        enemy.setHorizontalAlignment(SwingConstants.CENTER);
        portraits.add(hacker);
        portraits.add(enemy);
        return portraits;
    }

    private JPanel buildBottom() {
        JPanel bottom = new JPanel(new BorderLayout());
        bottom.setOpaque(false);
        log.setEditable(false);
        log.setBackground(LOG_BG);
        JScrollPane logView = new JScrollPane(log);
        logView.setBorder(BorderFactory.createLineBorder(new Color(180, 255, 65, 110), 1));
        logView.setPreferredSize(new Dimension(0, 110));
        bottom.add(logView, BorderLayout.CENTER);

        JPanel buttons = new JPanel(new FlowLayout());
        buttons.setOpaque(false);
        addButton(buttons, BattleAction.ATTACK, "공격");
        addButton(buttons, BattleAction.DEFEND, "방어");
        addButton(buttons, BattleAction.CALL_AI_AGENT, "AI 에이전트");
        addButton(buttons, BattleAction.USE_RECOVERY, "복구");
        inventory.addActionListener(e -> frame.openInventory());
        buttons.add(inventory);
        bottom.add(buttons, BorderLayout.SOUTH);
        return bottom;
    }

    private void addButton(JPanel panel, BattleAction action, String label) {
        JButton button = GameFrame.button(label);
        button.addActionListener(e -> performBattleAction(action));
        actions.put(action, button);
        panel.add(button);
    }

    /** 이벤트 종류별 연출 표(SOW 10.3). 새 연출이 필요하면 여기에 한 줄 추가한다. */
    private void registerPresenters() {
        presenters.put(ActionResult.EventType.PLAYER_ATTACK, e -> {
            resetScene();
            hacker.setIcon(hackerIcon("hacker.attack"));
            flashEnemy();
        });
        presenters.put(ActionResult.EventType.AI_AGENT, e -> {
            resetScene();
            hacker.setIcon(images.get("hacker.ultimate", ULTIMATE_WIDTH, ULTIMATE_HEIGHT));
            flashEnemy();
        });
        presenters.put(ActionResult.EventType.DEFEND, e -> {
            resetScene();
            defending = true;
            hacker.setBorder(frameBorder(GameFrame.ACCENT));
            hackerGuard();
        });
        presenters.put(ActionResult.EventType.RECOVERY, e -> {
            resetScene();
            hacker.setBorder(frameBorder(GameFrame.ACCENT));
        });
        presenters.put(ActionResult.EventType.ENEMY_ATTACK, e -> {
            resetScene();
            // ENEMY_ATTACK에는 방어 여부가 없어서, 같은 결과 앞쪽에 DEFEND가 있었는지로 판단한다.
            hacker.setBorder(frameBorder(defending ? GameFrame.ACCENT : Color.PINK));
            hackerHit();
        });
        presenters.put(ActionResult.EventType.VICTORY, e -> {
            resetScene();
            flashEnemy();
        });
        presenters.put(ActionResult.EventType.DEFEAT, e -> {
            resetScene();
            hacker.setBorder(frameBorder(Color.GRAY));
        });
        // REWARD는 화면을 바꾸지 않아 승리 장면이 그대로 남는다.
        presenters.put(ActionResult.EventType.REWARD, e -> { });
    }

    public void start() {
        cancel();
        enemyKey = game.getEnemyTypeId();
        log.setText("");
        title.setText(game.getView().currentRegion.getDisplayName() + " · " + game.getEnemyName());
        resetScene();
        showSnapshot(game.getBattleSnapshot());
        updateButtons();
    }

    public boolean isPresenting() {
        return presenting;
    }

    public void cancel() {
        generation++;
        if (timer != null) timer.stop();
        timer = null;
        stopMotions();
        presenting = false;
    }

    public void performBattleAction(BattleAction action) {
        if (presenting || !game.isInBattle()) return;
        ActionResult result = game.performBattleAction(action);
        if (!result.success) {
            appendLog(result.message);
            updateButtons();
            return;
        }
        presenting = true;
        defending = false;
        updateButtons();
        play(result, 0, generation);
    }

    /** 이벤트를 하나씩 표시하고, Timer로 다음 이벤트를 예약한다(Thread.sleep 사용 금지). */
    private void play(ActionResult result, int index, int token) {
        if (token != generation || !game.isInBattle()) return;
        if (index == result.events.size()) {
            finishPresentation(result);
            return;
        }
        ActionResult.BattleEvent event = result.events.get(index);
        EventPresenter presenter = presenters.get(event.type);
        if (presenter == null) resetScene();
        else presenter.show(event);
        showSnapshot(event.state);
        appendLog(event.message, sideOf(event.type));
        timer = new Timer(DELAY_MS.get(event.type), e -> play(result, index + 1, token));
        timer.setRepeats(false);
        timer.start();
    }

    /** 마지막 이벤트까지 보여 준 뒤 백엔드에 연출 완료를 알리고, 전투가 끝났으면 결과 화면으로 넘긴다. */
    private void finishPresentation(ActionResult result) {
        resetScene();
        showSnapshot(result.state);
        GameManager.OperationResult completed = game.completeBattlePresentation(result.state.turn);
        presenting = false;
        timer = null;
        if (!completed.success) {
            appendLog(completed.message);
            updateButtons();
            return;
        }
        if (!game.isInBattle()) frame.finishBattle(result, completed);
        else updateButtons();
    }

    /** 적이 맞았을 때 피격 그림(없으면 붉은 색조 그림)과 평상시 그림을 번갈아 보여 번쩍이게 한다. */
    private void flashEnemy() {
        enemyMotion = animate(4, k -> enemy.setIcon(enemyIcon(k % 2 == 0 ? ".hit" : ".idle")));
    }

    /** 해커가 맞았을 때: 붉은 그림과 평상시 그림을 번갈아 보이며 좌우로 흔든다. 마지막 단계에서 제자리로 돌아온다. */
    private void hackerHit() {
        hackerMotion = animate(4, k -> {
            boolean hit = k % 2 == 0;
            int shake = k == 3 ? 0 : hit ? -SHAKE_PX : SHAKE_PX;
            hacker.setIcon(hackerIcon(hit ? "hacker.hit" : "hacker.idle"));
            hacker.pose(shake, 0, 0);
        });
    }

    /** 해커가 방어할 때: 육각형 방어막이 가운데에서 퍼졌다가 흐려지며 사라진다. */
    private void hackerGuard() {
        hackerMotion = animate(4, k -> hacker.pose(0, GUARD_REACH[k], GUARD_ALPHA[k]));
    }

    private void stopMotions() {
        if (enemyMotion != null) enemyMotion.stop();
        if (hackerMotion != null) hackerMotion.stop();
        enemyMotion = null;
        hackerMotion = null;
    }

    private void resetScene() {
        stopMotions();
        hacker.setIcon(hackerIcon("hacker.idle"));
        hacker.pose(0, 0, 0);
        enemy.setIcon(enemyIcon(".idle"));
        hacker.setBorder(null);
        enemy.setBorder(null);
    }

    private ImageIcon hackerIcon(String key) {
        return images.get(key, IMAGE_WIDTH, IMAGE_HEIGHT);
    }

    /** 적 그림. suffix는 ".idle" 또는 ".hit"이다. */
    private ImageIcon enemyIcon(String suffix) {
        boolean boss = BOSS_KEY.equals(enemyKey);
        return images.get(enemyKey + suffix, boss ? BOSS_WIDTH : ENEMY_WIDTH, boss ? BOSS_HEIGHT : ENEMY_HEIGHT);
    }

    private static javax.swing.border.Border frameBorder(Color color) {
        return BorderFactory.createLineBorder(color, 4);
    }

    private void showSnapshot(ActionResult.Snapshot s) {
        stats.setText("레벨 " + s.playerLevel
                + "  |  AI " + s.charge + "/3"
                + "  |  복구 " + s.recoveryCount + "개"
                + "  |  " + s.turn + "턴");
        double hackerRate = (double) s.playerHp / s.playerMaxHp;
        hackerHp.setText("해커 HP " + s.playerHp + "/" + s.playerMaxHp);
        hackerBar.set(hackerRate, hackerRate < 0.3 ? LOW_HP : GameFrame.ACCENT);
        enemyHp.setText("적 HP " + s.enemyHp + "/" + s.enemyMaxHp);
        enemyBar.set((double) s.enemyHp / s.enemyMaxHp, ENEMY_COLOR);
    }

    private void appendLog(String message) {
        appendLog(message, Side.SYSTEM);
    }

    /** 로그 한 줄. 접두사와 색으로 말하는 쪽을 보여 준다(해커 터미널 로그 느낌). */
    private void appendLog(String message, Side side) {
        SimpleAttributeSet style = new SimpleAttributeSet();
        StyleConstants.setForeground(style, side.color);
        StyleConstants.setFontFamily(style, Font.MONOSPACED);
        StyleConstants.setFontSize(style, 14);
        try {
            log.getStyledDocument().insertString(log.getDocument().getLength(), side.prefix + message + "\n", style);
        } catch (BadLocationException e) {
            throw new IllegalStateException(e); // 문서 끝에 쓰므로 일어나지 않는다
        }
        log.setCaretPosition(log.getDocument().getLength());
    }

    /** FLASH_MS 간격으로 연출 단계를 보여 준다. 첫 단계는 바로 보이고, 마지막 단계에서 멈춘 채 남는다. */
    private static Timer animate(int frames, IntConsumer show) {
        int[] step = {0};
        show.accept(0);
        Timer t = new Timer(FLASH_MS, null);
        t.addActionListener(e -> {
            step[0]++;
            show.accept(step[0]);
            if (step[0] == frames - 1) t.stop();
        });
        t.start();
        return t;
    }

    /** 해커 칸 그림. 피격 때 그림만 좌우로 흔들고, 방어 때 육각형 방어막을 그린다. 테두리는 흔들리지 않는다. */
    private static final class Portrait extends JLabel {
        private static final int GUARD_RX = 150, GUARD_RY = 185;
        /** 육각형 한 개의 반지름(px). */
        private static final double HEX = 17;
        private int shake;
        private double reach;
        private int alpha;

        /** 그림을 흔드는 거리, 방어막이 퍼진 정도(0~1), 진하기(0~255). */
        void pose(int shake, double reach, int alpha) {
            this.shake = shake;
            this.reach = reach;
            this.alpha = alpha;
            repaint();
        }

        @Override
        protected void paintComponent(Graphics g) {
            g.translate(shake, 0);
            super.paintComponent(g);
            g.translate(-shake, 0);
            if (alpha == 0) return;
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            double cx = getWidth() / 2.0, cy = getHeight() / 2.0;
            // 뾰족한 위쪽 육각형을 벌집처럼 깐다. 가로 간격 √3·HEX, 세로 간격 1.5·HEX, 홀수 줄은 반 칸 밀린다.
            double dx = Math.sqrt(3) * HEX, dy = 1.5 * HEX;
            g2.setStroke(new BasicStroke(1.5f));
            for (int row = -12; row <= 12; row++) {
                for (int col = -6; col <= 6; col++) {
                    double x = cx + (col + (row % 2 != 0 ? 0.5 : 0)) * dx;
                    double y = cy + row * dy;
                    double nx = (x - cx) / GUARD_RX, ny = (y - cy) / GUARD_RY;
                    double d = Math.sqrt(nx * nx + ny * ny);
                    if (d > 1 || d > reach) continue; // 타원 밖은 뺀다. 퍼지는 단계에서는 가운데부터 채운다.
                    Shape hex = hexagon(x, y);
                    g2.setColor(new Color(180, 255, 65, alpha / 8));
                    g2.fill(hex);
                    g2.setColor(new Color(180, 255, 65, alpha));
                    g2.draw(hex);
                }
            }
            g2.dispose();
        }

        private static Shape hexagon(double cx, double cy) {
            Path2D.Double p = new Path2D.Double();
            for (int i = 0; i < 6; i++) {
                double a = Math.PI / 3 * i - Math.PI / 2; // 위쪽 꼭짓점에서 시작한다
                double x = cx + HEX * Math.cos(a), y = cy + HEX * Math.sin(a);
                if (i == 0) p.moveTo(x, y);
                else p.lineTo(x, y);
            }
            p.closePath();
            return p;
        }
    }

    private static Side sideOf(ActionResult.EventType type) {
        switch (type) {
            case PLAYER_ATTACK: case DEFEND: case AI_AGENT: case RECOVERY: return Side.HACKER;
            case ENEMY_ATTACK: case VICTORY: return Side.ENEMY;
            default: return Side.SYSTEM;
        }
    }

    /** 버튼 활성화는 백엔드의 can… 조회 결과를 그대로 따른다. */
    private void updateButtons() {
        boolean ready = !presenting && game.canAct();
        actions.get(BattleAction.ATTACK).setEnabled(ready);
        actions.get(BattleAction.DEFEND).setEnabled(ready);
        actions.get(BattleAction.CALL_AI_AGENT).setEnabled(ready && game.canCallAiAgent());
        actions.get(BattleAction.USE_RECOVERY).setEnabled(ready && game.canUseRecovery());
        inventory.setEnabled(ready);
    }
}
