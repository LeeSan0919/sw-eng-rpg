package swg_eng_rpg;

import java.awt.*;
import javax.swing.*;

/**
 * 창 아래의 안내 줄. 해커 터미널처럼 보인다: SYS 표지판, > 프롬프트, 글자가 한 글자씩 찍히는 효과,
 * 깜박이는 커서, 오른쪽의 ONLINE 표시와 이진수 장식, 은은한 스캔라인.
 * JLabel이라서 setText만 부르면 된다(GameFrame의 안내 문구 호출은 그대로다).
 */
public final class TerminalBar extends JLabel {
    private static final Color TEXT = new Color(200, 255, 150);
    private static final Color DIM = new Color(70, 110, 40);

    private String full = " ";
    private int shown;
    private boolean cursorOn = true;
    private final Timer typing;
    private final Timer blink;

    public TerminalBar() {
        super(" ");
        setOpaque(false);
        setFont(new Font(Font.MONOSPACED, Font.BOLD, 14));
        setForeground(TEXT);
        // 왼쪽에는 SYS 표지판과 프롬프트, 오른쪽에는 ONLINE 표시가 들어갈 자리를 비워 둔다.
        setBorder(BorderFactory.createEmptyBorder(7, 82, 7, 190));
        typing = new Timer(18, e -> typeNext());
        blink = new Timer(530, e -> {
            cursorOn = !cursorOn;
            repaint();
        });
    }

    /** 새 문구는 처음부터 한 글자씩 찍는다. 너무 오래 걸리지 않게 글자 수가 많으면 더 빨리 찍는다. */
    @Override
    public void setText(String text) {
        String next = text == null || text.isEmpty() ? " " : text;
        if (typing == null) { // JLabel 생성자가 부르는 첫 호출
            full = next;
            super.setText(next);
            return;
        }
        full = next;
        shown = 0;
        super.setText(" ");
        typing.setDelay(Math.max(6, Math.min(24, 700 / full.length())));
        typing.restart();
    }

    private void typeNext() {
        shown++;
        if (shown >= full.length()) {
            shown = full.length();
            typing.stop();
        }
        super.setText(full.substring(0, shown));
    }

    // 화면에 보일 때만 커서를 깜박인다. 창을 닫으면 타이머가 멈춰 프로그램이 정상 종료된다.
    @Override
    public void addNotify() {
        super.addNotify();
        blink.start();
    }

    @Override
    public void removeNotify() {
        blink.stop();
        typing.stop();
        super.removeNotify();
    }

    @Override
    protected void paintComponent(Graphics g0) {
        Graphics2D g = (Graphics2D) g0.create();
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        int w = getWidth(), h = getHeight();

        // 바탕: 아래로 갈수록 살짝 연두빛이 도는 어두운 색
        g.setPaint(new GradientPaint(0, 0, new Color(8, 10, 8), 0, h, new Color(14, 26, 10)));
        g.fillRect(0, 0, w, h);
        // 스캔라인
        g.setColor(new Color(180, 255, 65, 12));
        for (int y = 1; y < h; y += 3) g.drawLine(0, y, w, y);
        // 위쪽 초록 선과 빛 번짐
        g.setPaint(new GradientPaint(0, 0, new Color(180, 255, 65, 90), 0, 14, new Color(180, 255, 65, 0)));
        g.fillRect(0, 0, w, 14);
        g.setColor(GameFrame.ACCENT);
        g.fillRect(0, 0, w, 2);

        // SYS 표지판과 > 프롬프트
        g.setFont(new Font(Font.MONOSPACED, Font.BOLD, 12));
        g.fillRoundRect(14, h / 2 - 9, 40, 18, 6, 6);
        g.setColor(new Color(8, 10, 8));
        g.drawString("SYS", 22, h / 2 + 4);
        g.setColor(GameFrame.ACCENT);
        g.setFont(getFont());
        g.drawString(">", 62, baseline(g));

        // 오른쪽: 이진수 장식과 ONLINE 표시
        g.setFont(new Font(Font.MONOSPACED, Font.PLAIN, 11));
        g.setColor(DIM);
        g.drawString("01001011", w - 186, h / 2 - 2);
        g.drawString("00110101", w - 186, h / 2 + 11);
        g.setColor(cursorOn ? GameFrame.ACCENT : DIM);
        g.fillOval(w - 106, h / 2 - 5, 9, 9);
        g.setColor(GameFrame.ACCENT);
        g.setFont(new Font(Font.MONOSPACED, Font.BOLD, 12));
        g.drawString("ONLINE", w - 90, h / 2 + 4);
        g.dispose();

        super.paintComponent(g0);

        // 글자 끝에 깜박이는 블록 커서
        if (cursorOn) {
            Graphics2D c = (Graphics2D) g0.create();
            c.setFont(getFont());
            Insets in = getInsets();
            int x = in.left + c.getFontMetrics().stringWidth(getText()) + 4;
            c.setColor(GameFrame.ACCENT);
            c.fillRect(x, h / 2 - 7, 8, 15);
            c.dispose();
        }
    }

    private int baseline(Graphics2D g) {
        FontMetrics fm = g.getFontMetrics();
        return (getHeight() + fm.getAscent() - fm.getDescent()) / 2;
    }
}
