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
        load("firewall.idle", "핑크 방화벽의 거구 히어로.png");
        load("firewall.hit", "방화벽, 강타에 날아가다 (1).png");
        load("map", "형광 경로의 네트워크 지도-1.png");
        // 지도 그림 아래쪽의 은신처 장면(램프·모니터·책상)을 오려서 은신처 화면 배경으로 쓴다.
        crop("hideout.room", "map", 545, 700, 582, 231);
    }

    /** 이미 읽은 그림의 일부를 새 키로 등록한다. 원본이 없거나 범위를 벗어나면 등록하지 않는다. */
    private void crop(String key, String sourceKey, int x, int y, int width, int height) {
        BufferedImage source = originals.get(sourceKey);
        if (source != null && x + width <= source.getWidth() && y + height <= source.getHeight()) {
            originals.put(key, source.getSubimage(x, y, width, height));
        }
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
        if (source != null) {
            double ratio = Math.min((double) width/source.getWidth(), (double) height/source.getHeight());
            int w = Math.max(1, (int)(source.getWidth()*ratio));
            int h = Math.max(1, (int)(source.getHeight()*ratio));
            g.drawImage(source, (width-w)/2, (height-h)/2, w, h, null);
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
