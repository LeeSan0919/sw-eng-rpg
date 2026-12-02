package swg_eng_rpg;

import java.awt.*;
import java.util.EnumMap;
import javax.swing.*;

/** 전투 계산은 GameManager에 위임하고 반환된 시점별 결과만 표시한다. */
public final class BattlePanel extends JPanel {
    private final GameFrame frame;
    private final GameManager game;
    private final ImageManager images;
    private final JLabel hacker=new JLabel(), enemy=new JLabel(), title=new JLabel(), stats=new JLabel();
    private final JTextArea log=new JTextArea();
    private final EnumMap<BattleAction,JButton> actions=new EnumMap<>(BattleAction.class);
    private final JButton inventory=GameFrame.button("인벤토리");
    private Timer timer;
    private boolean presenting;
    private int generation;
    private String enemyKey;
    private boolean defending;

    public BattlePanel(GameFrame frame,GameManager game,ImageManager images){
        this.frame=frame;this.game=game;this.images=images;
        setLayout(new BorderLayout(10,10));setBackground(GameFrame.BG);setBorder(BorderFactory.createEmptyBorder(15,20,15,20));
        JPanel top=new JPanel(new GridLayout(2,1));top.setOpaque(false);title.setForeground(GameFrame.ACCENT);stats.setForeground(Color.WHITE);top.add(title);top.add(stats);add(top,BorderLayout.NORTH);
        JPanel portraits=new JPanel(new GridLayout(1,2,15,0));portraits.setOpaque(false);hacker.setHorizontalAlignment(SwingConstants.CENTER);enemy.setHorizontalAlignment(SwingConstants.CENTER);portraits.add(hacker);portraits.add(enemy);add(portraits,BorderLayout.CENTER);
        JPanel bottom=new JPanel(new BorderLayout());bottom.setOpaque(false);
        log.setEditable(false);log.setLineWrap(true);log.setWrapStyleWord(true);log.setRows(6);log.setBackground(new Color(22,25,29));log.setForeground(Color.WHITE);bottom.add(new JScrollPane(log),BorderLayout.CENTER);
        JPanel buttons=new JPanel(new FlowLayout());buttons.setOpaque(false);
        addButton(buttons,BattleAction.ATTACK,"공격");addButton(buttons,BattleAction.DEFEND,"방어");addButton(buttons,BattleAction.CALL_AI_AGENT,"AI 에이전트");addButton(buttons,BattleAction.USE_RECOVERY,"복구");
        inventory.addActionListener(e->frame.openInventory());buttons.add(inventory);bottom.add(buttons,BorderLayout.SOUTH);add(bottom,BorderLayout.SOUTH);
    }
    private void addButton(JPanel p,BattleAction action,String label){JButton b=GameFrame.button(label);b.addActionListener(e->perform(action));actions.put(action,b);p.add(b);}
    public void start(){
        cancel();enemyKey=game.getEnemyTypeId();log.setText("");title.setText(game.getView().currentRegion.getDisplayName()+" · "+game.getEnemyName());
        defaults();display(game.getBattleSnapshot());updateButtons();
    }
    public boolean isPresenting(){return presenting;}
    public void cancel(){generation++;if(timer!=null)timer.stop();timer=null;presenting=false;}
    private void defaults(){hacker.setIcon(images.get("hacker.idle",370,310));enemy.setIcon(images.get(enemyKey+".idle",370,310));hacker.setBorder(null);enemy.setBorder(null);}
    private void display(ActionResult.Snapshot s){stats.setText("해커 HP "+s.playerHp+"/"+s.playerMaxHp+"  |  적 HP "+s.enemyHp+"/"+s.enemyMaxHp+"  |  레벨 "+s.playerLevel+"  |  AI "+s.charge+"/3  |  복구 "+s.recoveryCount+"개  |  "+s.turn+"턴");}
    public void perform(BattleAction action){
        if(presenting||!game.isInBattle())return;
        ActionResult r=game.performBattleAction(action);
        if(!r.success){append(r.message);updateButtons();return;}
        presenting=true;defending=false;updateButtons();play(r,0,generation);
    }
    private void play(ActionResult result,int index,int token){
        if(token!=generation||!game.isInBattle())return;
        if(index==result.events.size()){
            defaults();display(result.state);
            GameManager.OperationResult completed=game.completeBattlePresentation(result.state.turn);
            presenting=false;timer=null;
            if(!completed.success){append(completed.message);updateButtons();return;}
            if(!game.isInBattle())frame.finishBattle(result,completed);else updateButtons();
            return;
        }
        ActionResult.BattleEvent e=result.events.get(index);defaults();
        switch(e.type){
            case PLAYER_ATTACK:hacker.setIcon(images.get("hacker.attack",370,310));enemy.setIcon(images.get(enemyKey+".hit",370,310));break;
            case AI_AGENT:hacker.setIcon(images.get("hacker.ultimate",370,310));enemy.setIcon(images.get(enemyKey+".hit",370,310));break;
            case DEFEND:defending=true;hacker.setBorder(BorderFactory.createLineBorder(GameFrame.ACCENT,4));break;
            case RECOVERY:hacker.setBorder(BorderFactory.createLineBorder(GameFrame.ACCENT,4));break;
            case ENEMY_ATTACK:hacker.setBorder(BorderFactory.createLineBorder(defending?GameFrame.ACCENT:Color.PINK,4));break;
            case VICTORY:enemy.setIcon(images.get(enemyKey+".hit",370,310));break;
            case DEFEAT:hacker.setBorder(BorderFactory.createLineBorder(Color.GRAY,4));break;
            default:break;
        }
        display(e.state);append(e.message);
        int delay=e.type==ActionResult.EventType.AI_AGENT?1500:
            (e.type==ActionResult.EventType.VICTORY||e.type==ActionResult.EventType.DEFEAT||e.type==ActionResult.EventType.REWARD)?1000:600;
        timer=new Timer(delay,event->play(result,index+1,token));timer.setRepeats(false);timer.start();
    }
    private void append(String message){log.append(message+"\n");log.setCaretPosition(log.getDocument().getLength());}
    private void updateButtons(){boolean ready=!presenting&&game.canAct();actions.get(BattleAction.ATTACK).setEnabled(ready);actions.get(BattleAction.DEFEND).setEnabled(ready);actions.get(BattleAction.CALL_AI_AGENT).setEnabled(ready&&game.canCallAiAgent());actions.get(BattleAction.USE_RECOVERY).setEnabled(ready&&game.canUseRecovery());inventory.setEnabled(ready);}
}
