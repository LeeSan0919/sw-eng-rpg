package swg_eng_rpg;

import java.awt.*;
import java.awt.event.*;
import javax.swing.*;

/** 별도 창 대신 기존 화면 위에 표시되는 입력 차단 오버레이. */
public final class InventoryPanel extends JPanel {
    public InventoryPanel(GameFrame frame, GameManager.GameView view, boolean usable) {
        setOpaque(false);setFocusable(true);setFocusCycleRoot(true);setLayout(new GridBagLayout());
        JPanel box=new JPanel(new GridLayout(0,1,12,15));box.setBackground(GameFrame.BG);
        box.setBorder(BorderFactory.createCompoundBorder(BorderFactory.createLineBorder(GameFrame.ACCENT,2),BorderFactory.createEmptyBorder(30,35,30,35)));
        JLabel title=new JLabel("도구함 · 복구 프로그램 "+view.recoveryCount+"개");title.setForeground(GameFrame.ACCENT);box.add(title);
        JLabel desc=new JLabel("체력 최대 30 회복 · 전투 중 사용하면 한 턴 소비");desc.setForeground(Color.WHITE);box.add(desc);
        JButton use=GameFrame.button("복구 프로그램 사용");use.setEnabled(usable);
        use.addActionListener(e->{frame.closeOverlay();frame.useRecovery();});box.add(use);
        JButton close=GameFrame.button("닫기 (Esc)");close.addActionListener(e->frame.closeOverlay());box.add(close);add(box);
        addMouseListener(new MouseAdapter(){@Override public void mousePressed(MouseEvent e){if(!box.getBounds().contains(e.getPoint()))frame.closeOverlay();}});
        getInputMap(WHEN_IN_FOCUSED_WINDOW).put(KeyStroke.getKeyStroke(KeyEvent.VK_ESCAPE,0),"close");
        getActionMap().put("close",new AbstractAction(){public void actionPerformed(ActionEvent e){frame.closeOverlay();}});
    }
    @Override protected void paintComponent(Graphics g){super.paintComponent(g);g.setColor(new Color(0,0,0,190));g.fillRect(0,0,getWidth(),getHeight());}
}
