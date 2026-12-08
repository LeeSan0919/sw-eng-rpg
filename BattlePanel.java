package swg_eng_rpg;

import java.awt.*;
import java.util.EnumMap;
import javax.swing.*;

/** 전투 계산은 GameManager에 위임하고 반환된 시점별 결과만 표시한다. */
public final class BattlePanel extends JPanel {
    /** 이벤트 한 개를 화면에 보여 주는 연출. 이벤트 종류마다 하나씩 있다. */
    private interface EventPresenter {
        void show(ActionResult.BattleEvent event);
    }

    private static final int IMAGE_WIDTH = 370, IMAGE_HEIGHT = 310;
    /** 보스(중앙 보안 시스템)만 더 크게 그린다. 최소 창 크기(960x720)에서도 잘리지 않는 높이다. */
    private static final int BOSS_WIDTH = 460, BOSS_HEIGHT = 420;
    private static final String BOSS_KEY = "core_guard";
    /** 번쩍임 한 단계의 길이(ms). 피격 → 평상시 → 피격 → 평상시 순으로 바뀐다. */
    private static final int FLASH_MS = 120;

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
    private final JLabel hacker = new JLabel();
    private final JLabel enemy = new JLabel();
    private final JLabel title = new JLabel();
    private final JLabel stats = new JLabel();
    private final JTextArea log = new JTextArea();
    private final EnumMap<BattleAction, JButton> actions = new EnumMap<>(BattleAction.class);
    private final EnumMap<ActionResult.EventType, EventPresenter> presenters = new EnumMap<>(ActionResult.EventType.class);
    private final JButton inventory = GameFrame.button("인벤토리");
    private Timer timer;
    private Timer flashTimer;
    private int flashStep;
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

    private JPanel buildTop() {
        JPanel top = new JPanel(new GridLayout(2, 1));
        top.setOpaque(false);
        title.setForeground(GameFrame.ACCENT);
        stats.setForeground(Color.WHITE);
        top.add(title);
        top.add(stats);
        return top;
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
        log.setLineWrap(true);
        log.setWrapStyleWord(true);
        log.setRows(6);
        log.setBackground(new Color(22, 25, 29));
        log.setForeground(Color.WHITE);
        bottom.add(new JScrollPane(log), BorderLayout.CENTER);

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
        button.addActionListener(e -> perform(action));
        actions.put(action, button);
        panel.add(button);
    }

    /** 이벤트 종류별 연출 표(SOW 10.3). 새 연출이 필요하면 여기에 한 줄 추가한다. */
    private void registerPresenters() {
        presenters.put(ActionResult.EventType.PLAYER_ATTACK, e -> {
            reset();
            hacker.setIcon(icon("hacker.attack"));
            flashEnemy();
        });
        presenters.put(ActionResult.EventType.AI_AGENT, e -> {
            reset();
            hacker.setIcon(icon("hacker.ultimate"));
            flashEnemy();
        });
        presenters.put(ActionResult.EventType.DEFEND, e -> {
            reset();
            defending = true;
            hacker.setBorder(border(GameFrame.ACCENT));
        });
        presenters.put(ActionResult.EventType.RECOVERY, e -> {
            reset();
            hacker.setBorder(border(GameFrame.ACCENT));
        });
        presenters.put(ActionResult.EventType.ENEMY_ATTACK, e -> {
            reset();
            // ENEMY_ATTACK에는 방어 여부가 없어서, 같은 결과 앞쪽에 DEFEND가 있었는지로 판단한다.
            hacker.setBorder(border(defending ? GameFrame.ACCENT : Color.PINK));
        });
        presenters.put(ActionResult.EventType.VICTORY, e -> {
            reset();
            flashEnemy();
        });
        presenters.put(ActionResult.EventType.DEFEAT, e -> {
            reset();
            hacker.setBorder(border(Color.GRAY));
        });
        // REWARD는 화면을 바꾸지 않아 승리 장면이 그대로 남는다.
        presenters.put(ActionResult.EventType.REWARD, e -> { });
    }

    public void start() {
        cancel();
        enemyKey = game.getEnemyTypeId();
        log.setText("");
        title.setText(game.getView().currentRegion.getDisplayName() + " · " + game.getEnemyName());
        reset();
        display(game.getBattleSnapshot());
        updateButtons();
    }

    public boolean isPresenting() {
        return presenting;
    }

    public void cancel() {
        generation++;
        if (timer != null) timer.stop();
        timer = null;
        stopFlash();
        presenting = false;
    }

    public void perform(BattleAction action) {
        if (presenting || !game.isInBattle()) return;
        ActionResult result = game.performBattleAction(action);
        if (!result.success) {
            append(result.message);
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
            finish(result);
            return;
        }
        ActionResult.BattleEvent event = result.events.get(index);
        EventPresenter presenter = presenters.get(event.type);
        if (presenter == null) reset();
        else presenter.show(event);
        display(event.state);
        append(event.message);
        timer = new Timer(DELAY_MS.get(event.type), e -> play(result, index + 1, token));
        timer.setRepeats(false);
        timer.start();
    }

    /** 마지막 이벤트까지 보여 준 뒤 백엔드에 연출 완료를 알리고, 전투가 끝났으면 결과 화면으로 넘긴다. */
    private void finish(ActionResult result) {
        reset();
        display(result.state);
        GameManager.OperationResult completed = game.completeBattlePresentation(result.state.turn);
        presenting = false;
        timer = null;
        if (!completed.success) {
            append(completed.message);
            updateButtons();
            return;
        }
        if (!game.isInBattle()) frame.finishBattle(result, completed);
        else updateButtons();
    }

    /** 적이 맞았을 때 피격 그림(없으면 붉은 색조 그림)과 평상시 그림을 번갈아 보여 번쩍이게 한다. */
    private void flashEnemy() {
        enemy.setIcon(enemyIcon(".hit"));
        flashTimer = new Timer(FLASH_MS, e -> {
            flashStep++;
            enemy.setIcon(enemyIcon(flashStep % 2 == 0 ? ".hit" : ".idle"));
            if (flashStep >= 3) stopFlash();
        });
        flashStep = 0;
        flashTimer.start();
    }

    private void stopFlash() {
        if (flashTimer != null) flashTimer.stop();
        flashTimer = null;
    }

    private void reset() {
        stopFlash();
        hacker.setIcon(icon("hacker.idle"));
        enemy.setIcon(enemyIcon(".idle"));
        hacker.setBorder(null);
        enemy.setBorder(null);
    }

    private ImageIcon icon(String key) {
        return images.get(key, IMAGE_WIDTH, IMAGE_HEIGHT);
    }

    /** 적 그림. suffix는 ".idle" 또는 ".hit"이다. */
    private ImageIcon enemyIcon(String suffix) {
        boolean boss = BOSS_KEY.equals(enemyKey);
        return images.get(enemyKey + suffix, boss ? BOSS_WIDTH : IMAGE_WIDTH, boss ? BOSS_HEIGHT : IMAGE_HEIGHT);
    }

    private static javax.swing.border.Border border(Color color) {
        return BorderFactory.createLineBorder(color, 4);
    }

    private void display(ActionResult.Snapshot s) {
        stats.setText("해커 HP " + s.playerHp + "/" + s.playerMaxHp
                + "  |  적 HP " + s.enemyHp + "/" + s.enemyMaxHp
                + "  |  레벨 " + s.playerLevel
                + "  |  AI " + s.charge + "/3"
                + "  |  복구 " + s.recoveryCount + "개"
                + "  |  " + s.turn + "턴");
    }

    private void append(String message) {
        log.append(message + "\n");
        log.setCaretPosition(log.getDocument().getLength());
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
