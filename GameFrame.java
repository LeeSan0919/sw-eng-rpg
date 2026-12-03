package swg_eng_rpg;

import java.awt.*;
import java.awt.event.*;
import java.nio.file.*;
import java.util.concurrent.ExecutionException;
import javax.swing.*;

/** GUI의 공통 창. 모든 게임 규칙은 GameManager를 통해 처리한다. */
public final class GameFrame extends JFrame {
    public static final Color BG=new Color(16,19,23), ACCENT=new Color(180,255,65);
    private final GameManager game=new GameManager("해커");
    private final CardLayout cards=new CardLayout();
    private final JPanel root=new JPanel(cards);
    private final JLabel message=new JLabel(" ");
    private final Path savePath=Paths.get("saves","save.properties");
    private MapPanel map;
    private HideoutPanel hideout;
    private BattlePanel battle;
    private JPanel resultPanel;
    private boolean busy=true,started;
    private String current="START";

    public GameFrame(){
        super("해커 RPG · 네트워크 탐험");
        setDefaultCloseOperation(DO_NOTHING_ON_CLOSE);setSize(1040,780);setMinimumSize(new Dimension(960,720));setLocationRelativeTo(null);
        JPanel loading=new JPanel(new GridBagLayout());loading.add(new JLabel("이미지를 준비하고 있습니다…"));root.add(loading,"LOADING");
        add(root,BorderLayout.CENTER);message.setBorder(BorderFactory.createEmptyBorder(8,15,8,15));add(message,BorderLayout.SOUTH);cards.show(root,"LOADING");
        addWindowListener(new WindowAdapter(){public void windowClosing(WindowEvent e){if(busy)return;if(confirm("게임을 종료할까요? 마지막 저장 이후 진행은 보존되지 않습니다.")){if(battle!=null)battle.cancel();dispose();}}});
        new SwingWorker<ImageManager,Void>(){
            protected ImageManager doInBackground(){return new ImageManager();}
            protected void done(){
                try{initialize(get());}
                catch(InterruptedException e){Thread.currentThread().interrupt();failStartup(e);}
                catch(ExecutionException e){failStartup(e.getCause());}
            }
        }.execute();
    }
    private void failStartup(Throwable e){busy=false;JOptionPane.showMessageDialog(this,"화면 준비 실패: "+e.getMessage());dispose();}
    private void initialize(ImageManager images){
        map=new MapPanel(this,images);hideout=new HideoutPanel(this,images);battle=new BattlePanel(this,game,images);
        root.add(map,"MAP");root.add(hideout,"HIDEOUT");root.add(battle,"BATTLE");root.add(startPanel(),"START");
        busy=false;show("START");
        if(!images.getMissingFiles().isEmpty())message.setText("일부 이미지가 없습니다. 실행 폴더의 images를 확인하세요. 대체 그림으로 플레이할 수 있습니다.");
    }
    public static JButton button(String text){JButton b=new JButton(text);b.setBackground(new Color(40,45,50));b.setForeground(ACCENT);b.setFocusPainted(false);b.setFont(new Font(Font.SANS_SERIF,Font.BOLD,16));return b;}
    private JPanel startPanel(){
        JPanel p=new JPanel(new GridBagLayout());p.setBackground(BG);JPanel menu=new JPanel(new GridLayout(0,1,15,22));menu.setOpaque(false);
        JLabel title=new JLabel("HACKER RPG",SwingConstants.CENTER);title.setFont(new Font(Font.SANS_SERIF,Font.BOLD,40));title.setForeground(ACCENT);menu.add(title);
        JButton start=button("새 게임");start.addActionListener(e->newGame());menu.add(start);
        JButton load=button("불러오기");load.addActionListener(e->load());menu.add(load);
        JButton exit=button("종료");exit.addActionListener(e->dispatchEvent(new WindowEvent(this,WindowEvent.WINDOW_CLOSING)));menu.add(exit);p.add(menu);return p;
    }
    private void show(String screen){current=screen;cards.show(root,screen);}
    private boolean confirm(String text){return JOptionPane.showConfirmDialog(this,text,"확인",JOptionPane.YES_NO_OPTION)==JOptionPane.YES_OPTION;}
    public void newGame(){if(busy||game.isInBattle())return;if(started&&!confirm("현재 진행을 초기화할까요? 기존 저장 파일은 유지됩니다."))return;battle.cancel();game.startNewGame();started=true;message.setText("새 게임을 시작했습니다.");showCurrent();}
    private void showMap(){map.update(game.getView());show("MAP");}
    private void showHideout(){hideout.update(game.getView());show("HIDEOUT");}
    /** 현재 위치가 은신처면 은신처 화면을, 아니면 지도를 보여 준다(SOW 10.1). */
    private void showCurrent(){if(game.getView().currentRegion==Region.HIDEOUT)showHideout();else showMap();}
    /** 은신처 화면의 "탐험 시작". 위치는 그대로 두고 지도만 보여 준다. */
    public void explore(){if(!busy)showMap();}
    public void moveTo(Region region){if(busy)return;GameManager.OperationResult r=game.moveTo(region);message.setText(r.message);if(!r.success)return;if(game.isInBattle()){battle.start();show("BATTLE");}else showCurrent();}
    public void rest(){if(busy)return;message.setText(game.restAtHideout().message);showCurrent();}
    public void openInventory(){
        if(busy||!started||(game.isInBattle()&&battle.isPresenting()))return;
        GameManager.GameView v=game.getView();boolean usable=v.inBattle?game.canUseRecovery():v.hp>0&&v.hp<v.maxHp&&v.recoveryCount>0;
        setGlassPane(new InventoryPanel(this,v,usable));getGlassPane().setVisible(true);getGlassPane().requestFocusInWindow();
    }
    public void closeOverlay(){if(!busy){getGlassPane().setVisible(false);root.requestFocusInWindow();}}
    public void useRecovery(){if(busy)return;if(game.isInBattle())battle.perform(BattleAction.USE_RECOVERY);else{message.setText(game.useRecoveryItem().message);showCurrent();}}
    public void finishBattle(ActionResult result,GameManager.OperationResult completed){
        if(resultPanel!=null)root.remove(resultPanel);
        resultPanel=new JPanel(new GridBagLayout());resultPanel.setBackground(BG);JPanel contents=new JPanel(new GridLayout(0,1,10,18));contents.setOpaque(false);
        String heading=result.state.outcome==ActionResult.Outcome.DEFEAT?"접속 종료 · 은신처 복귀":completed.view.gameCleared?"모든 시스템 공략 완료":"시스템 공략 성공";
        JLabel title=new JLabel(heading,SwingConstants.CENTER);title.setForeground(ACCENT);title.setFont(new Font(Font.SANS_SERIF,Font.BOLD,25));contents.add(title);
        JTextArea info=new JTextArea(completed.message+"\n레벨 "+completed.view.level+" · 경험치 "+completed.view.experience+"/"+completed.view.requiredExperience+" · 복구 프로그램 "+completed.view.recoveryCount+"개",4,42);info.setLineWrap(true);info.setWrapStyleWord(true);info.setEditable(false);info.setBackground(BG);info.setForeground(Color.WHITE);contents.add(info);
        JButton next=button(completed.view.gameCleared?"지도에서 확인 / 저장":"계속하기");next.addActionListener(e->showCurrent());contents.add(next);resultPanel.add(contents);root.add(resultPanel,"RESULT");show("RESULT");message.setText(completed.message);
    }
    public void save(){if(!busy&&started&&!game.isInBattle())fileOperation(false);}
    public void load(){if(busy||game.isInBattle())return;if(started&&!confirm("현재 진행 대신 저장된 게임을 불러올까요?"))return;fileOperation(true);}
    private void fileOperation(boolean loading){
        busy=true;
        JPanel blocker=new JPanel(new GridBagLayout());blocker.setBackground(new Color(25,28,32));JLabel text=new JLabel(loading?"불러오는 중…":"저장하는 중…");text.setForeground(ACCENT);blocker.add(text);
        blocker.addMouseListener(new MouseAdapter(){});setGlassPane(blocker);blocker.setVisible(true);blocker.setFocusable(true);blocker.requestFocusInWindow();
        new SwingWorker<GameManager.OperationResult,Void>(){
            protected GameManager.OperationResult doInBackground(){return loading?game.loadGame(savePath):game.saveGame(savePath);}
            protected void done(){
                try{GameManager.OperationResult r=get();message.setText(r.message);if(r.success&&loading){battle.cancel();started=true;showCurrent();}else if(!r.success)JOptionPane.showMessageDialog(GameFrame.this,r.message,"파일 처리 실패",JOptionPane.WARNING_MESSAGE);}
                catch(InterruptedException e){Thread.currentThread().interrupt();message.setText("파일 작업이 중단되었습니다.");}
                catch(ExecutionException e){message.setText("파일 작업 실패: "+e.getCause().getMessage());}
                finally{busy=false;blocker.setVisible(false);root.requestFocusInWindow();}
            }
        }.execute();
    }
}
