package swg_eng_rpg;

import java.awt.*;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.awt.event.KeyEvent;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.geom.Area;
import java.awt.geom.Ellipse2D;
import java.awt.image.BufferedImage;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.Map;
import javax.swing.*;

/**
 * 네트워크 지도 화면. 지도 그림 위에 연결선과 이름표 버튼을 올린다.
 * 잠긴 지역은 흑백으로 어둡게, 해금된 지역은 컬러로 보이고, 연결선은 실제 게임 진행 상태를 따른다.
 * 지역은 두 단계로 연다: 먼저 고르고(클릭 또는 방향키, 화살표가 그 위에 뜬다), 확인 칸에서 접속한다
 * (접속 버튼, Enter, 더블클릭).
 */
public final class MapPanel extends JPanel {
    /** 지도 그림의 크기. 아래 좌표는 모두 이 그림의 픽셀 기준이다. */
    private static final int IMAGE_W = 1536, IMAGE_H = 1024;
    private static final int PLATE_W = 180, PLATE_H = 36;
    private static final int CARD_W = 600, CARD_H = 92;

    /** 노드 그림이 차지하는 영역 {왼쪽, 위, 오른쪽, 아래}. 그림을 바꾸면 여기만 다시 잰다. */
    private static final Map<Region, int[]> NODE = new EnumMap<>(Region.class);
    static {
        // 그림에서 초록 빛이 있는 범위를 계산한 값에 번진 빛을 덮도록 사방 16픽셀을 더했다.
        NODE.put(Region.HIDEOUT, new int[]{40, 440, 312, 600});
        NODE.put(Region.WEB, new int[]{408, 440, 648, 592});
        NODE.put(Region.FILE, new int[]{760, 264, 1008, 424});
        NODE.put(Region.AUTH, new int[]{808, 552, 1064, 720});
        NODE.put(Region.CORE, new int[]{1216, 400, 1536, 608});
    }

    /** 연결선: from 지역에서 to 지역으로. elbowX는 선이 꺾이는 세로선의 x. */
    private static final class Link {
        final Region from, to;
        final int elbowX;

        Link(Region from, Region to, int elbowX) {
            this.from = from;
            this.to = to;
            this.elbowX = elbowX;
        }
    }

    private static final Link[] LINKS = {
            new Link(Region.HIDEOUT, Region.WEB, 360),
            new Link(Region.WEB, Region.FILE, 704),
            new Link(Region.WEB, Region.AUTH, 704),
            new Link(Region.FILE, Region.CORE, 1140),
            new Link(Region.AUTH, Region.CORE, 1140),
    };

    private static final Color LINE_DIM = new Color(85, 95, 85);
    /** 흑백 덧그림을 노드 영역보다 넓히는 폭과, 가장자리에서 흐려지는 폭(화면 픽셀). */
    private static final int TILE_PAD = 28, TILE_FADE = 24, NO_FADE = 1000;
    /** 애니메이션 시간(ms): 해금 때 컬러로 번지는 시간, 고리가 퍼지는 시간, 화살표가 내려앉는 시간. */
    private static final int REVEAL_MS = 1100, RING_MS = 520, DROP_MS = 180;

    private final GameFrame frame;
    private final BufferedImage background;
    private BufferedImage scaled;
    /** 연결선을 그릴 영역(노드 그림 영역을 뺀 나머지). 창 크기가 바뀔 때 prepareImages가 다시 만든다. */
    private Area linkClip;
    private int cachedW = -1, cachedH = -1;
    /** 잠긴 노드에 덧그릴 흑백 조각. 가장자리가 투명하게 흐려져 경계선이 보이지 않는다. */
    private final EnumMap<Region, BufferedImage> grayTiles = new EnumMap<>(Region.class);
    private final EnumMap<Region, Point> tileOrigin = new EnumMap<>(Region.class);
    private final EnumMap<Region, Plate> plates = new EnumMap<>(Region.class);
    private final JLabel status = new JLabel();
    private final JLabel location = new JLabel();
    private final JPanel topBar = new JPanel(new BorderLayout());
    private final Card card = new Card();
    private GameManager.GameView view;

    // 선택과 애니메이션 상태. 시간은 System.nanoTime() 기준이다.
    private final Timer ticker = new Timer(33, e -> {
        if (isShowing()) repaint();
    });
    /** 화살표가 가리키는 지역. update 때마다 현재 위치로 맞춰지고, 클릭이나 방향키로 바뀐다. */
    private Region selected;
    private long selectStart;
    private Region ringRegion;
    private long ringStart;
    private EnumSet<Region> lastUnlocked;
    private final EnumMap<Region, Long> revealStart = new EnumMap<>(Region.class);

    public MapPanel(GameFrame frame, ImageManager images) {
        this.frame = frame;
        background = images.original("map.bg");
        setLayout(null);
        setBackground(GameFrame.BG);

        JPanel info = new JPanel(new GridLayout(2, 1, 0, 6));
        info.setOpaque(false);
        status.setForeground(GameFrame.ACCENT);
        location.setForeground(Color.WHITE);
        info.add(status);
        info.add(location);
        topBar.setOpaque(false);
        topBar.add(info, BorderLayout.WEST);
        JPanel controls = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        controls.setOpaque(false);
        controls.add(smallButton("인벤토리", e -> frame.openInventory()));
        controls.add(smallButton("저장", e -> frame.saveGame()));
        controls.add(smallButton("불러오기", e -> frame.loadGame()));
        controls.add(smallButton("새 게임", e -> frame.startNewGame()));
        topBar.add(controls, BorderLayout.EAST);
        add(topBar);
        add(card);

        for (Region r : Region.values()) {
            Plate plate = new Plate(r);
            plate.addActionListener(e -> select(r));
            plate.addMouseListener(new MouseAdapter() {
                @Override
                public void mouseClicked(MouseEvent e) {
                    if (e.getClickCount() >= 2) moveToSelected();
                }
            });
            plates.put(r, plate);
            add(plate);
        }
        // 노드 그림을 직접 눌러도 고를 수 있고, 두 번 누르면 접속한다.
        addMouseListener(new MouseAdapter() {
            @Override
            public void mousePressed(MouseEvent e) {
                Region r = regionAt(e.getPoint());
                if (r == null) return;
                select(r);
                if (e.getClickCount() >= 2) moveToSelected();
            }
        });
        bindKeys();
    }

    private static JButton smallButton(String text, ActionListener action) {
        JButton b = GameFrame.button(text);
        b.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 14));
        b.setFocusable(false); // 키보드는 지도가 받는다(버튼이 Enter를 가로채지 않게)
        b.addActionListener(action);
        return b;
    }

    // ---- 상태 갱신 ----

    public void update(GameManager.GameView v) {
        view = v;
        status.setText(v.playerName + "  |  레벨 " + v.level + "  |  HP " + v.hp + "/" + v.maxHp + "  |  공격력 " + v.strength
                + "  |  EXP " + v.experience + "/" + v.requiredExperience + "  |  복구 " + v.recoveryCount + "개");
        location.setText("현재 위치: " + v.currentRegion.getDisplayName()
                + (v.gameCleared ? "  · 모든 시스템 공략 완료" : "  · 웹 서버 → 파일·인증 서버 → 중앙 서버"));
        revealNewlyUnlocked(v);
        selected = v.currentRegion;
        selectStart = 0;
        refreshPlates(v);
        refreshCard();
        repaint();
    }

    /** 지역 이름표의 글자, 잠김·공략·현재 위치 상태를 게임 상태대로 맞춘다. */
    private void refreshPlates(GameManager.GameView v) {
        for (Region r : Region.values()) {
            boolean unlocked = v.unlockedRegions.contains(r);
            String state = v.clearedRegions.contains(r) ? "공략 완료" : unlocked ? "접근 가능" : "잠김";
            Plate plate = plates.get(r);
            plate.setText(r.getDisplayName() + "  [" + state + "]");
            plate.locked = !unlocked;
            plate.cleared = v.clearedRegions.contains(r);
            plate.current = r == v.currentRegion;
            plate.selected = r == selected;
            plate.setToolTipText(r.getUnlockCondition());
        }
    }

    /** 새로 열린 지역은 흑백에서 컬러로 번지게 한다. 처음 보여 줄 때(비교할 이전 상태가 없을 때)는 하지 않는다. */
    private void revealNewlyUnlocked(GameManager.GameView v) {
        EnumSet<Region> now = EnumSet.noneOf(Region.class);
        now.addAll(v.unlockedRegions);
        if (lastUnlocked != null) {
            for (Region r : now) if (!lastUnlocked.contains(r)) revealStart.put(r, System.nanoTime());
        }
        lastUnlocked = now;
    }

    /** 새 게임·불러오기처럼 진행 상태가 통째로 바뀌면 이전 판과 비교하지 않도록 해금 기록과 진행 중인 연출을 지운다. */
    public void resetUnlockHistory() {
        lastUnlocked = null;
        revealStart.clear();
    }

    // ---- 선택과 확인 ----

    /** 지역을 고른다. 화살표가 그 위로 바로 옮겨 오고 고리가 한 번 퍼진다. 아직 접속하지 않는다. */
    private void select(Region r) {
        if (view == null) return;
        selected = r;
        selectStart = System.nanoTime();
        ringRegion = r;
        ringStart = selectStart;
        for (Region each : Region.values()) plates.get(each).selected = each == r;
        refreshCard();
        repaint();
    }

    /** 고른 지역에 접속한다(전투 시작, 은신처 이동 등은 GameFrame과 GameManager가 처리한다). 잠긴 지역은 접속하지 않는다. */
    private void moveToSelected() {
        if (inputBlocked() || selected == null || !isUnlocked(selected)) return;
        frame.moveTo(selected);
    }

    private boolean isUnlocked(Region r) {
        return view != null && view.unlockedRegions.contains(r);
    }

    /** 지도가 안 보이거나(다른 화면이 떠 있음) 인벤토리·파일 작업 덮개가 열려 있으면 키보드 입력을 무시한다. */
    private boolean inputBlocked() {
        return !isVisible() || frame.getGlassPane().isVisible();
    }

    /**
     * 방향키로 선택을 옮긴다. 누른 방향의 45도 안쪽(옆으로 벗어난 거리가 앞쪽 거리 이하)에 있는 지역 중
     * 가장 가까운 곳을 고른다. 거기에 하나도 없으면 그 방향에 있는 지역 전체에서 고른다.
     */
    private void moveSelection(int dx, int dy) {
        if (selected == null) return;
        Region best = null, bestAny = null;
        double bestScore = Double.MAX_VALUE, bestAnyScore = Double.MAX_VALUE;
        for (Region r : Region.values()) {
            if (r == selected) continue;
            double vx = centerX(r) - centerX(selected), vy = centerY(r) - centerY(selected);
            double forward = vx * dx + vy * dy;
            if (forward <= 0) continue;
            double side = Math.abs(vx * dy - vy * dx);
            double score = forward + 2 * side;
            if (side <= forward && score < bestScore) {
                bestScore = score;
                best = r;
            }
            if (score < bestAnyScore) {
                bestAnyScore = score;
                bestAny = r;
            }
        }
        Region next = best != null ? best : bestAny;
        if (next != null) select(next);
    }

    private void bindKeys() {
        InputMap in = getInputMap(WHEN_IN_FOCUSED_WINDOW);
        ActionMap actions = getActionMap();
        bind(in, actions, KeyEvent.VK_LEFT, "left", () -> moveSelection(-1, 0));
        bind(in, actions, KeyEvent.VK_RIGHT, "right", () -> moveSelection(1, 0));
        bind(in, actions, KeyEvent.VK_UP, "up", () -> moveSelection(0, -1));
        bind(in, actions, KeyEvent.VK_DOWN, "down", () -> moveSelection(0, 1));
        bind(in, actions, KeyEvent.VK_ENTER, "moveToSelected", this::moveToSelected);
    }

    private void bind(InputMap in, ActionMap actions, int key, String name, Runnable run) {
        in.put(KeyStroke.getKeyStroke(key, 0), name);
        actions.put(name, new AbstractAction() {
            @Override
            public void actionPerformed(ActionEvent e) {
                if (!inputBlocked()) run.run();
            }
        });
    }

    /** 노드 그림 영역 안을 눌렀으면 그 지역을 돌려준다. */
    private Region regionAt(Point p) {
        for (Region r : Region.values()) {
            int[] n = nodeRect(r);
            if (p.x >= n[0] && p.x < n[2] && p.y >= n[1] && p.y < n[3]) return r;
        }
        return null;
    }

    private void refreshCard() {
        if (selected == null || view == null) return;
        card.show(selected, isUnlocked(selected), view.clearedRegions.contains(selected), selected == view.currentRegion);
    }

    // ---- 화면에 올라와 있을 때만 움직인다 ----

    @Override
    public void addNotify() {
        super.addNotify();
        ticker.start();
    }

    @Override
    public void removeNotify() {
        ticker.stop(); // 창을 닫으면 타이머가 멈춰 프로그램이 정상 종료된다
        super.removeNotify();
    }

    // ---- 그림 좌표 변환 ----

    private double scale() {
        return Math.max((double) getWidth() / IMAGE_W, (double) getHeight() / IMAGE_H);
    }

    private int originX() {
        return (int) Math.round((getWidth() - IMAGE_W * scale()) / 2);
    }

    private int originY() {
        return (int) Math.round((getHeight() - IMAGE_H * scale()) / 2);
    }

    private int screenX(double imageX) {
        return originX() + (int) Math.round(imageX * scale());
    }

    private int screenY(double imageY) {
        return originY() + (int) Math.round(imageY * scale());
    }

    @Override
    public void doLayout() {
        topBar.setBounds(28, 18, Math.max(0, getWidth() - 56), 70);
        for (Region r : Region.values()) {
            int[] n = NODE.get(r);
            int x = screenX((n[0] + n[2]) / 2.0) - PLATE_W / 2;
            x = Math.max(8, Math.min(getWidth() - PLATE_W - 8, x));
            plates.get(r).setBounds(x, screenY(n[3]) + 6, PLATE_W, PLATE_H);
        }
        card.setBounds((getWidth() - CARD_W) / 2, getHeight() - CARD_H - 14, CARD_W, CARD_H);
    }

    // ---- 그리기 ----

    @Override
    protected void paintComponent(Graphics g0) {
        super.paintComponent(g0);
        if (getWidth() <= 0 || getHeight() <= 0) return;
        Graphics2D g = (Graphics2D) g0.create();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        prepareImages();
        if (scaled != null) g.drawImage(scaled, 0, 0, null);
        drawLockedNodes(g);
        drawLinks(g);
        drawRings(g);
        drawSelectionArrow(g);
        g.dispose();
    }

    /**
     * 창 크기가 바뀔 때만 다시 만든다: 맞춘 그림, 잠긴 노드용 흑백 조각, 연결선 영역.
     * 그림 좌표는 창 크기에만 따르므로 크기가 같은 동안에는 이 값들을 그대로 쓸 수 있다.
     */
    private void prepareImages() {
        if (getWidth() == cachedW && getHeight() == cachedH) return;
        cachedW = getWidth();
        cachedH = getHeight();
        grayTiles.clear();
        tileOrigin.clear();
        scaled = background == null ? null : scaledBackground();
        if (scaled != null) {
            for (Region r : Region.values()) buildGrayTile(r);
        }
        linkClip = new Area(new Rectangle(0, 0, getWidth(), getHeight()));
        for (Region r : Region.values()) {
            int[] n = nodeRect(r);
            linkClip.subtract(new Area(new Rectangle(n[0], n[1], n[2] - n[0], n[3] - n[1])));
        }
    }

    /** 창 크기에 맞춘 지도 그림. */
    private BufferedImage scaledBackground() {
        BufferedImage img = new BufferedImage(getWidth(), getHeight(), BufferedImage.TYPE_INT_RGB);
        Graphics2D s = img.createGraphics();
        s.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
        s.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);
        s.setColor(GameFrame.BG);
        s.fillRect(0, 0, getWidth(), getHeight());
        s.drawImage(background, originX(), originY(), (int) Math.round(IMAGE_W * scale()), (int) Math.round(IMAGE_H * scale()), null);
        s.dispose();
        return img;
    }

    /** 지역 하나의 흑백 조각. 노드 영역 밖으로 번진 빛까지 덮도록 사방으로 넓히고, 가장자리는 투명하게 흐린다. */
    private void buildGrayTile(Region r) {
        int[] n = nodeRect(r);
        int x1 = Math.max(0, n[0] - TILE_PAD), y1 = Math.max(0, n[1] - TILE_PAD);
        int x2 = Math.min(getWidth(), n[2] + TILE_PAD), y2 = Math.min(getHeight(), n[3] + TILE_PAD);
        int w = x2 - x1, h = y2 - y1;
        if (w <= 0 || h <= 0) return;
        BufferedImage tile = new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB);
        for (int y = 0; y < h; y++) {
            for (int x = 0; x < w; x++) {
                int rgb = scaled.getRGB(x1 + x, y1 + y);
                int lum = (int) (0.3 * ((rgb >> 16) & 255) + 0.59 * ((rgb >> 8) & 255) + 0.11 * (rgb & 255));
                int dim = (int) (lum * 0.6);
                // 안쪽은 흑백으로 덮고, 가장자리 TILE_FADE 픽셀 구간에서 서서히 투명해져 경계선이 보이지 않는다.
                // 화면 가장자리에 닿은 쪽은 흐리지 않고 끝까지 덮는다.
                int left = x1 == 0 ? NO_FADE : x, right = x2 == getWidth() ? NO_FADE : w - 1 - x;
                int top = y1 == 0 ? NO_FADE : y, bottom = y2 == getHeight() ? NO_FADE : h - 1 - y;
                int edge = Math.min(Math.min(left, right), Math.min(top, bottom));
                int alpha = Math.min(255, 255 * edge / TILE_FADE);
                tile.setRGB(x, y, (alpha << 24) | (dim << 16) | (dim << 8) | dim);
            }
        }
        grayTiles.put(r, tile);
        tileOrigin.put(r, new Point(x1, y1));
    }

    /** 노드 영역을 화면 좌표로 바꾸고 화면 안으로 자른다. {왼쪽, 위, 오른쪽, 아래} */
    private int[] nodeRect(Region r) {
        int[] n = NODE.get(r);
        return new int[]{Math.max(0, screenX(n[0])), Math.max(0, screenY(n[1])), Math.min(getWidth(), screenX(n[2])), Math.min(getHeight(), screenY(n[3]))};
    }

    private int centerX(Region r) {
        int[] n = NODE.get(r);
        return (n[0] + n[2]) / 2;
    }

    private int centerY(Region r) {
        int[] n = NODE.get(r);
        return (n[1] + n[3]) / 2;
    }

    /** from 지역을 공략했으면(은신처는 항상) 선이 켜진다. 아니면 어두운 점선이다. */
    private void drawLink(Graphics2D g, Link link) {
        boolean lit = view != null && (link.from == Region.HIDEOUT || view.clearedRegions.contains(link.from));
        int ax = screenX(centerX(link.from)), ay = screenY(centerY(link.from));
        int bx = screenX(centerX(link.to)), by = screenY(centerY(link.to));
        if (Math.abs(ay - by) < 12) by = ay; // 거의 같은 높이면 계단 없이 직선으로 잇는다
        int ex = screenX(link.elbowX);
        int[] xs = {ax, ex, ex, bx}, ys = {ay, ay, by, by};
        if (lit) {
            g.setColor(new Color(180, 255, 65, 55));
            g.setStroke(new BasicStroke(9f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            g.drawPolyline(xs, ys, 4);
            g.setColor(GameFrame.ACCENT);
            g.setStroke(new BasicStroke(3f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        } else {
            g.setColor(LINE_DIM);
            g.setStroke(new BasicStroke(2.5f, BasicStroke.CAP_BUTT, BasicStroke.JOIN_ROUND, 1f, new float[]{9f, 8f}, 0f));
        }
        g.drawPolyline(xs, ys, 4);
    }

    /** 잠긴 지역의 노드 위에 흑백 조각을 덮는다. 막 해금된 지역은 조각이 서서히 투명해져 컬러로 번진다. */
    private void drawLockedNodes(Graphics2D g) {
        long now = System.nanoTime();
        for (Region r : Region.values()) {
            boolean unlocked = view == null || view.unlockedRegions.contains(r);
            BufferedImage tile = grayTiles.get(r);
            Point origin = tileOrigin.get(r);
            if (tile == null || origin == null) continue;
            if (!unlocked) {
                g.drawImage(tile, origin.x, origin.y, null);
                continue;
            }
            Long start = revealStart.get(r);
            if (start == null) continue;
            double p = (now - start) / 1e6 / REVEAL_MS;
            if (p >= 1) {
                revealStart.remove(r);
                continue;
            }
            Composite old = g.getComposite();
            g.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, (float) (1 - ease(p))));
            g.drawImage(tile, origin.x, origin.y, null);
            g.setComposite(old);
        }
    }

    /** 연결선을 그린다. 노드 그림 영역 안은 비워서(linkClip) 선이 노드 뒤로 지나가는 것처럼 보이게 한다. */
    private void drawLinks(Graphics2D g) {
        Shape oldClip = g.getClip();
        g.setClip(linkClip);
        for (Link link : LINKS) drawLink(g, link);
        g.setClip(oldClip);
    }

    /** 방금 고른 노드와 막 해금된 노드의 받침대 둘레에 초록 고리가 한 번 퍼진다. */
    private void drawRings(Graphics2D g) {
        long now = System.nanoTime();
        if (ringRegion != null) {
            double p = (now - ringStart) / 1e6 / RING_MS;
            if (p < 1) drawRing(g, ringRegion, p);
        }
        for (Map.Entry<Region, Long> e : revealStart.entrySet()) {
            double p = (now - e.getValue()) / 1e6 / RING_MS;
            if (p < 1) drawRing(g, e.getKey(), p);
        }
    }

    private void drawRing(Graphics2D g, Region r, double p) {
        int[] n = NODE.get(r);
        double cx = screenX((n[0] + n[2]) / 2.0), cy = screenY(n[1] + (n[3] - n[1]) * 0.62);
        double rx = (n[2] - n[0]) * scale() * (0.25 + 0.55 * p), ry = rx * 0.38;
        g.setStroke(new BasicStroke(3f));
        g.setColor(new Color(180, 255, 65, (int) (220 * (1 - p))));
        g.draw(new Ellipse2D.Double(cx - rx, cy - ry, rx * 2, ry * 2));
        g.setColor(new Color(180, 255, 65, (int) (90 * (1 - p))));
        g.draw(new Ellipse2D.Double(cx - rx * 0.7, cy - ry * 0.7, rx * 1.4, ry * 1.4));
    }

    private static double ease(double p) {
        return p < 0.5 ? 4 * p * p * p : 1 - Math.pow(-2 * p + 2, 3) / 2;
    }

    /** 고른 지역의 노드 위에 초록 화살표를 그린다. 고른 순간 위에서 살짝 내려앉고, 이후 제자리에서 위아래로 흔들린다. */
    private void drawSelectionArrow(Graphics2D g) {
        if (selected == null) return;
        int[] n = NODE.get(selected);
        long now = System.nanoTime();
        double drop = selectStart == 0 ? 1 : Math.min(1, (now - selectStart) / 1e6 / DROP_MS);
        double bob = 3 * Math.sin(now / 1e9 * 4.5);
        int cx = screenX((n[0] + n[2]) / 2.0);
        int top = screenY(n[1] - 6) + (int) Math.round(bob - 22 * (1 - ease(drop)));
        g.setColor(new Color(180, 255, 65, 70));
        g.fillOval(cx - 17, top - 28, 34, 34);
        g.setColor(GameFrame.ACCENT);
        g.fillPolygon(new int[]{cx - 11, cx + 11, cx}, new int[]{top - 16, top - 16, top}, 3);
    }

    // ---- 확인 칸 ----

    /** 고른 지역의 설명과 접속 버튼. 팝업이 아니라 지도 아래에 떠 있는 칸이라 방향키로 계속 옮겨 다닐 수 있다. */
    private final class Card extends JPanel {
        private final JLabel title = new JLabel();
        private final JLabel detail = new JLabel();
        private final JButton go = GameFrame.button("접속");

        Card() {
            setOpaque(false);
            setLayout(new BorderLayout(14, 0));
            setBorder(BorderFactory.createCompoundBorder(
                    BorderFactory.createLineBorder(GameFrame.ACCENT, 2),
                    BorderFactory.createEmptyBorder(8, 14, 8, 14)));
            title.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 18));
            title.setForeground(GameFrame.ACCENT);
            detail.setFont(new Font(Font.SANS_SERIF, Font.PLAIN, 14));
            detail.setForeground(Color.WHITE);
            JLabel hint = new JLabel("← → ↑ ↓ 선택  ·  Enter 또는 더블클릭으로 접속");
            hint.setFont(new Font(Font.SANS_SERIF, Font.PLAIN, 12));
            hint.setForeground(new Color(120, 150, 100));
            JPanel text = new JPanel(new GridLayout(3, 1, 0, 2));
            text.setOpaque(false);
            text.add(title);
            text.add(detail);
            text.add(hint);
            add(text, BorderLayout.CENTER);
            go.setFocusable(false);
            go.setPreferredSize(new Dimension(110, 44));
            go.addActionListener(e -> moveToSelected());
            add(go, BorderLayout.EAST);
        }

        void show(Region r, boolean unlocked, boolean cleared, boolean current) {
            title.setText("▶ " + r.getDisplayName() + (current ? "   (현재 위치)" : ""));
            if (!unlocked) detail.setText("잠겨 있습니다. 해금 조건: " + r.getUnlockCondition());
            else if (!r.isBattleRegion()) detail.setText("은신처로 돌아갑니다. 체력을 정비하고 도구를 확인할 수 있습니다.");
            else if (cleared) detail.setText("공략 완료. 다시 접속해도 전투는 없습니다.");
            else detail.setText("적: " + r.getEnemyName() + "  ·  접속하면 전투가 시작됩니다.");
            go.setEnabled(unlocked);
        }

        @Override
        protected void paintComponent(Graphics g) {
            g.setColor(new Color(7, 9, 7, 232));
            g.fillRect(0, 0, getWidth(), getHeight());
            super.paintComponent(g);
        }
    }

    /** 노드 아래의 이름표 버튼. 잠기면 회색, 열리면 초록 테두리, 공략하면 안쪽도 연하게 채운다. 고른 이름표는 밝고 굵게 보인다. */
    private static final class Plate extends JButton {
        boolean locked, cleared, current, selected;

        Plate(Region region) {
            super(region.getDisplayName());
            setContentAreaFilled(false);
            setBorderPainted(false);
            setFocusPainted(false);
            setFocusable(false); // 키보드는 지도가 받는다
            setOpaque(false);
            setFont(new Font(Font.SANS_SERIF, Font.BOLD, 14));
        }

        @Override
        protected void paintComponent(Graphics g0) {
            Graphics2D g = (Graphics2D) g0.create();
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
            boolean on = !locked;
            g.setColor(selected ? new Color(70, 110, 25, 245) : cleared ? new Color(40, 70, 20, 235) : new Color(10, 14, 10, 235));
            g.fillRoundRect(1, 1, getWidth() - 3, getHeight() - 3, 16, 16);
            g.setColor(on ? GameFrame.ACCENT : new Color(100, 108, 100));
            g.setStroke(new BasicStroke(selected ? 4f : on ? 2.5f : 1.5f));
            g.drawRoundRect(1, 1, getWidth() - 3, getHeight() - 3, 16, 16);
            g.setFont(getFont());
            g.setColor(on ? GameFrame.ACCENT : new Color(135, 142, 135));
            FontMetrics fm = g.getFontMetrics();
            g.drawString(getText(), (getWidth() - fm.stringWidth(getText())) / 2, (getHeight() + fm.getAscent() - fm.getDescent()) / 2);
            if (current) { // 현재 위치 표시
                g.setColor(GameFrame.ACCENT);
                g.fillOval(12, getHeight() / 2 - 4, 9, 9);
            }
            g.dispose();
        }
    }
}
