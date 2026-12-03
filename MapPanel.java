package swg_eng_rpg;

import java.awt.*;
import java.awt.image.BufferedImage;
import java.util.EnumMap;
import java.util.Map;
import javax.swing.*;

/**
 * 네트워크 지도 화면. 지도 그림 위에 연결선과 이름표 버튼을 올린다.
 * 잠긴 지역은 흑백으로 어둡게, 해금된 지역은 컬러로 보이고, 연결선은 실제 게임 진행 상태를 따른다.
 */
public final class MapPanel extends JPanel {
    /** 지도 그림의 크기. 아래 좌표는 모두 이 그림의 픽셀 기준이다. */
    private static final int IMAGE_W = 1536, IMAGE_H = 1024;
    private static final int PLATE_W = 180, PLATE_H = 36;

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

    private final BufferedImage background;
    private BufferedImage scaled;
    /** 잠긴 노드에 덧그릴 흑백 조각. 가장자리가 투명하게 흐려져 경계선이 보이지 않는다. */
    private final EnumMap<Region, BufferedImage> grayTiles = new EnumMap<>(Region.class);
    private final EnumMap<Region, Point> tileOrigin = new EnumMap<>(Region.class);
    private final EnumMap<Region, Plate> plates = new EnumMap<>(Region.class);
    private final JLabel status = new JLabel();
    private final JLabel location = new JLabel();
    private final JPanel topBar = new JPanel(new BorderLayout());
    private GameManager.GameView view;

    public MapPanel(GameFrame frame, ImageManager images) {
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
        controls.add(small("인벤토리", e -> frame.openInventory()));
        controls.add(small("저장", e -> frame.save()));
        controls.add(small("불러오기", e -> frame.load()));
        controls.add(small("새 게임", e -> frame.newGame()));
        topBar.add(controls, BorderLayout.EAST);
        add(topBar);

        for (Region r : Region.values()) {
            Plate plate = new Plate(r);
            plate.addActionListener(e -> frame.moveTo(r));
            plates.put(r, plate);
            add(plate);
        }
    }

    private static JButton small(String text, java.awt.event.ActionListener action) {
        JButton b = GameFrame.button(text);
        b.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 14));
        b.addActionListener(action);
        return b;
    }

    public void update(GameManager.GameView v) {
        view = v;
        status.setText(v.playerName + "  |  레벨 " + v.level + "  |  HP " + v.hp + "/" + v.maxHp + "  |  공격력 " + v.strength
                + "  |  EXP " + v.experience + "/" + v.requiredExperience + "  |  복구 " + v.recoveryCount + "개");
        location.setText("현재 위치: " + v.currentRegion.getDisplayName()
                + (v.gameCleared ? "  · 모든 시스템 공략 완료" : "  · 웹 서버 → 파일·인증 서버 → 중앙 서버"));
        for (Region r : Region.values()) {
            boolean unlocked = v.unlockedRegions.contains(r);
            String state = v.clearedRegions.contains(r) ? "공략 완료" : unlocked ? "접근 가능" : "잠김";
            Plate plate = plates.get(r);
            plate.setText(r.getDisplayName() + "  [" + state + "]");
            plate.setEnabled(unlocked);
            plate.cleared = v.clearedRegions.contains(r);
            plate.setToolTipText(r.getUnlockCondition());
        }
        repaint();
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

    private int sx(double imageX) {
        return originX() + (int) Math.round(imageX * scale());
    }

    private int sy(double imageY) {
        return originY() + (int) Math.round(imageY * scale());
    }

    @Override
    public void doLayout() {
        topBar.setBounds(28, 18, Math.max(0, getWidth() - 56), 70);
        for (Region r : Region.values()) {
            int[] n = NODE.get(r);
            int x = sx((n[0] + n[2]) / 2.0) - PLATE_W / 2;
            x = Math.max(8, Math.min(getWidth() - PLATE_W - 8, x));
            plates.get(r).setBounds(x, sy(n[3]) + 6, PLATE_W, PLATE_H);
        }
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
        drawCurrentMarker(g);
        g.dispose();
    }

    /** 현재 창 크기에 맞춘 그림과 그것의 흑백 사본을 만든다. 크기가 같으면 다시 만들지 않는다. */
    private void prepareImages() {
        if (background == null) return;
        if (scaled != null && scaled.getWidth() == getWidth() && scaled.getHeight() == getHeight()) return;
        scaled = new BufferedImage(getWidth(), getHeight(), BufferedImage.TYPE_INT_RGB);
        Graphics2D s = scaled.createGraphics();
        s.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
        s.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);
        s.setColor(GameFrame.BG);
        s.fillRect(0, 0, getWidth(), getHeight());
        s.drawImage(background, originX(), originY(), (int) Math.round(IMAGE_W * scale()), (int) Math.round(IMAGE_H * scale()), null);
        s.dispose();
        grayTiles.clear();
        tileOrigin.clear();
        for (Region r : Region.values()) {
            int[] n = nodeRect(r);
            // 노드 영역 밖으로 번진 빛까지 덮도록 사방으로 넓힌다.
            int x1 = Math.max(0, n[0] - TILE_PAD), y1 = Math.max(0, n[1] - TILE_PAD);
            int x2 = Math.min(getWidth(), n[2] + TILE_PAD), y2 = Math.min(getHeight(), n[3] + TILE_PAD);
            int w = x2 - x1, h = y2 - y1;
            if (w <= 0 || h <= 0) continue;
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
    }

    /** 노드 영역을 화면 좌표로 바꾸고 화면 안으로 자른다. {왼쪽, 위, 오른쪽, 아래} */
    private int[] nodeRect(Region r) {
        int[] n = NODE.get(r);
        return new int[]{Math.max(0, sx(n[0])), Math.max(0, sy(n[1])), Math.min(getWidth(), sx(n[2])), Math.min(getHeight(), sy(n[3]))};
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
        int ax = sx(centerX(link.from)), ay = sy(centerY(link.from));
        int bx = sx(centerX(link.to)), by = sy(centerY(link.to));
        if (Math.abs(ay - by) < 12) by = ay; // 거의 같은 높이면 계단 없이 직선으로 잇는다
        int ex = sx(link.elbowX);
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

    /** 잠긴 지역의 노드 위에 흑백 조각을 덮는다. 해금되면 덮지 않아 컬러로 돌아온다. */
    private void drawLockedNodes(Graphics2D g) {
        for (Region r : Region.values()) {
            boolean unlocked = view == null || view.unlockedRegions.contains(r);
            BufferedImage tile = grayTiles.get(r);
            Point origin = tileOrigin.get(r);
            if (!unlocked && tile != null && origin != null) g.drawImage(tile, origin.x, origin.y, null);
        }
    }

    /** 연결선을 그린다. 노드 그림 영역 안은 비워서 선이 노드 뒤로 지나가는 것처럼 보이게 한다. */
    private void drawLinks(Graphics2D g) {
        java.awt.geom.Area visible = new java.awt.geom.Area(new Rectangle(0, 0, getWidth(), getHeight()));
        for (Region r : Region.values()) {
            int[] n = nodeRect(r);
            visible.subtract(new java.awt.geom.Area(new Rectangle(n[0], n[1], n[2] - n[0], n[3] - n[1])));
        }
        Shape oldClip = g.getClip();
        g.setClip(visible);
        for (Link link : LINKS) drawLink(g, link);
        g.setClip(oldClip);
    }

    /** 현재 위치한 지역의 노드 위에 초록 삼각형을 그린다. */
    private void drawCurrentMarker(Graphics2D g) {
        if (view == null) return;
        int[] n = NODE.get(view.currentRegion);
        int cx = sx((n[0] + n[2]) / 2.0), top = sy(n[1]) - 6;
        g.setColor(GameFrame.ACCENT);
        g.fillPolygon(new int[]{cx - 11, cx + 11, cx}, new int[]{top - 16, top - 16, top}, 3);
    }

    /** 노드 아래의 이름표 버튼. 잠기면 회색, 열리면 초록 테두리, 공략하면 안쪽도 연하게 채운다. */
    private static final class Plate extends JButton {
        boolean cleared;

        Plate(Region region) {
            super(region.getDisplayName());
            setContentAreaFilled(false);
            setBorderPainted(false);
            setFocusPainted(false);
            setOpaque(false);
            setFont(new Font(Font.SANS_SERIF, Font.BOLD, 14));
        }

        @Override
        protected void paintComponent(Graphics g0) {
            Graphics2D g = (Graphics2D) g0.create();
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
            boolean on = isEnabled();
            g.setColor(cleared ? new Color(40, 70, 20, 235) : new Color(10, 14, 10, 235));
            g.fillRoundRect(1, 1, getWidth() - 3, getHeight() - 3, 16, 16);
            g.setColor(on ? GameFrame.ACCENT : new Color(100, 108, 100));
            g.setStroke(new BasicStroke(on ? 2.5f : 1.5f));
            g.drawRoundRect(1, 1, getWidth() - 3, getHeight() - 3, 16, 16);
            g.setFont(getFont());
            g.setColor(on ? GameFrame.ACCENT : new Color(135, 142, 135));
            FontMetrics fm = g.getFontMetrics();
            g.drawString(getText(), (getWidth() - fm.stringWidth(getText())) / 2, (getHeight() + fm.getAscent() - fm.getDescent()) / 2);
            g.dispose();
        }
    }
}
