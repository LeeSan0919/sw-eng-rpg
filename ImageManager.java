package swg_eng_rpg;

import java.awt.*;
import java.awt.image.BufferedImage;
import java.io.*;
import java.nio.file.*;
import java.util.*;
import javax.imageio.ImageIO;
import javax.swing.*;

/** 백그라운드에서 한 번 읽고, 화면 크기에 맞춘 이미지도 재사용한다. */
public final class ImageManager {
    private final Map<String, BufferedImage> originals = new HashMap<>();
    private final Map<String, ImageIcon> scaled = new HashMap<>();
    private final java.util.List<String> missing = new ArrayList<>();

    public ImageManager() {
        load("hacker.idle", "검은 후드, 하얀 가면의 해커-2.png");
        load("hacker.attack", "형광 코드 발사하는 가면 해커-4.png");
        load("hacker.ultimate", "거대한 로봇과 복면 해커.png");
        load("firewall.idle", "방화벽_v2_현재.png");
        load("antivirus.idle", "백신 프로그램_v1_현재.png");
        load("auth_guard.idle", "인증 관리자_v1_현재.png");
        load("core_guard.idle", "중앙 보안 시스템_v1_현재.png");
        load("hideout.bg", "은신처_v3_현재.png");
        load("map.bg", "지도_v3_현재.png");
    }

    /** 화면 크기에 맞추지 않은 원본 그림. 없으면 null(호출한 쪽이 직접 크기를 맞추고 보관한다). */
    public BufferedImage original(String key) {
        return originals.get(key);
    }

    private void load(String key, String name) {
        try {
            BufferedImage image;
            Path path = Paths.get("images", name);
            if (Files.isRegularFile(path)) image = ImageIO.read(path.toFile());
            else {
                try (InputStream in = ImageManager.class.getResourceAsStream("/images/" + name)) {
                    image = in == null ? null : ImageIO.read(in);
                }
            }
            if (image == null) missing.add(name); else originals.put(key, image);
        } catch (IOException | SecurityException e) { missing.add(name); }
    }

    public java.util.List<String> getMissingFiles() {
        return Collections.unmodifiableList(missing);
    }

    public ImageIcon get(String key, int width, int height) {
        if (width <= 0 || height <= 0) throw new IllegalArgumentException("이미지 크기는 양수여야 합니다.");
        String cacheKey = key + ":" + width + ":" + height;
        ImageIcon found = scaled.get(cacheKey);
        if (found != null) return found;
        BufferedImage canvas = new BufferedImage(width, height, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = canvas.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
        BufferedImage source = originals.get(key);
        // 피격 그림(.hit)이 없는 적은 평상시 그림(.idle)에 붉은 색조를 입혀 대신한다.
        boolean tint = false;
        if (source == null && key.endsWith(".hit")) {
            source = originals.get(key.replace(".hit", ".idle"));
            tint = source != null;
        }
        if (source != null) {
            double ratio = Math.min((double) width/source.getWidth(), (double) height/source.getHeight());
            int w = Math.max(1, (int)(source.getWidth()*ratio));
            int h = Math.max(1, (int)(source.getHeight()*ratio));
            g.drawImage(source, (width-w)/2, (height-h)/2, w, h, null);
            if (tint) { // SrcAtop: 그림이 있는 픽셀 위에만 칠해 투명 배경은 그대로 둔다.
                g.setComposite(AlphaComposite.SrcAtop.derive(0.6f));
                g.setColor(new Color(255, 40, 40));
                g.fillRect(0, 0, width, height);
            }
        } else {
            g.setColor(new Color(35, 39, 43)); g.fillRoundRect(10, 10, width-20, height-20, 24, 24);
            g.setColor(key.startsWith("hacker") ? GameFrame.ACCENT : new Color(255, 80, 170));
            g.setStroke(new BasicStroke(3));
            g.drawRoundRect(width/4, height/5, width/2, height/2, 30, 30);
            g.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 16));
            String text = "이미지 준비 중";
            g.drawString(text, (width-g.getFontMetrics().stringWidth(text))/2, height-35);
        }
        g.dispose();
        ImageIcon icon = new ImageIcon(canvas); scaled.put(cacheKey, icon); return icon;
    }
}
