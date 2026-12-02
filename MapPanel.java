package swg_eng_rpg;

import java.awt.*;
import java.util.EnumMap;
import javax.swing.*;

/** 이미지에 고정된 잠금 표시 대신 실제 게임 진행 상태를 표시한다. */
public final class MapPanel extends JPanel {
    private final EnumMap<Region, JButton> regions = new EnumMap<>(Region.class);
    private final JLabel status = new JLabel();
    private final JLabel location = new JLabel();
    private final JButton rest = GameFrame.button("은신처 정비");

    public MapPanel(GameFrame frame) {
        setLayout(new BorderLayout(12, 12)); setBackground(GameFrame.BG);
        setBorder(BorderFactory.createEmptyBorder(24, 28, 24, 28));
        JPanel top = new JPanel(new GridLayout(2,1,0,8)); top.setOpaque(false);
        top.add(status); top.add(location); add(top, BorderLayout.NORTH);
        JPanel nodes = new JPanel(new GridLayout(4,1,10,16)); nodes.setOpaque(false);
        nodes.add(row(frame, Region.HIDEOUT)); nodes.add(row(frame, Region.WEB));
        nodes.add(row(frame, Region.FILE, Region.AUTH)); nodes.add(row(frame, Region.CORE));
        add(nodes, BorderLayout.CENTER);
        JPanel controls = new JPanel(new FlowLayout()); controls.setOpaque(false);
        rest.addActionListener(e -> frame.rest()); controls.add(rest);
        JButton inventory=GameFrame.button("인벤토리");inventory.addActionListener(e->frame.openInventory());controls.add(inventory);
        JButton save=GameFrame.button("저장");save.addActionListener(e->frame.save());controls.add(save);
        JButton load=GameFrame.button("불러오기");load.addActionListener(e->frame.load());controls.add(load);
        JButton reset=GameFrame.button("새 게임");reset.addActionListener(e->frame.newGame());controls.add(reset);
        add(controls,BorderLayout.SOUTH);
    }
    private JPanel row(GameFrame frame, Region... values) {
        JPanel row=new JPanel(new GridLayout(1,values.length,20,0));row.setOpaque(false);
        for(Region r:values){JButton b=GameFrame.button(r.getDisplayName()); b.addActionListener(e->frame.moveTo(r));regions.put(r,b);row.add(b);}return row;
    }
    public void update(GameManager.GameView v) {
        status.setText(v.playerName+"  |  레벨 "+v.level+"  |  HP "+v.hp+"/"+v.maxHp+"  |  공격력 "+v.strength+"  |  EXP "+v.experience+"/"+v.requiredExperience+"  |  복구 "+v.recoveryCount+"개");
        status.setForeground(GameFrame.ACCENT);
        location.setText("현재 위치: "+v.currentRegion.getDisplayName()+(v.gameCleared?"  · 모든 시스템 공략 완료":"  · 웹 서버 → 파일·인증 서버 → 중앙 서버"));location.setForeground(Color.WHITE);
        for(Region r:Region.values()){
            JButton b=regions.get(r);boolean unlocked=v.unlockedRegions.contains(r);
            String state=v.clearedRegions.contains(r)?"공략 완료":unlocked?"접근 가능":"잠김";
            b.setText(r.getDisplayName()+"  ["+state+"]"+(v.currentRegion==r?"  ◀ 현재":""));
            b.setEnabled(unlocked);b.setToolTipText(r.getUnlockCondition());
        }
        rest.setEnabled(v.currentRegion==Region.HIDEOUT && v.hp<v.maxHp);
    }
}
