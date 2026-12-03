package swg_eng_rpg;

import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Objects;
import java.util.Properties;

/**
 * 화면 없이 게임 규칙을 확인하는 인수 테스트. SOW 12절의 T-번호와 대응한다.
 * 실행: java -ea -cp out swg_eng_rpg.AcceptanceTest (저장 파일은 임시 폴더에만 쓴다)
 */
public final class AcceptanceTest {
    private static int passed, failed;

    public static void main(String[] args) throws IOException {
        Path tmp = Files.createTempDirectory("rpg-test");
        t01NewGame();
        t02Attack();
        t03Defend();
        t04AiNotCharged();
        t05AiCharged();
        t06Victory();
        t07LevelUp();
        t08Recovery();
        t09RecoveryRejected();
        t11PresentationLock();
        t17Scenario();
        flowThroughAllRegions(tmp);
        t16Defeat(tmp);
        t14SaveLoad(tmp);
        t15BadFiles(tmp);
        imagesAreListed();
        System.out.println("통과 " + passed + "개, 실패 " + failed + "개");
        if (failed > 0) System.exit(1);
    }

    // ---- 전투 단위 (BattleManager) ----

    static void t01NewGame() {
        GameManager.GameView v = new GameManager("해커").getView();
        eq(1, v.level, "T-01 레벨");
        eq(100, v.hp, "T-01 HP");
        eq(100, v.maxHp, "T-01 최대 HP");
        eq(15, v.strength, "T-01 공격력");
        eq(0L, v.experience, "T-01 경험치");
        eq(3, v.recoveryCount, "T-01 복구 수량");
        eq(Region.HIDEOUT, v.currentRegion, "T-01 시작 위치");
    }

    static void t02Attack() {
        BattleManager b = battle(new Hacker("해커"), enemy(80, 10, 120), new Inventory());
        ActionResult r = act(b, BattleAction.ATTACK);
        eq(65, r.state.enemyHp, "T-02 적 HP");
        eq(90, r.state.playerHp, "T-02 해커 HP");
    }

    static void t03Defend() {
        BattleManager b = battle(new Hacker("해커"), enemy(1000, 11, 0), new Inventory());
        eq(6, first(act(b, BattleAction.DEFEND), ActionResult.EventType.ENEMY_ATTACK).damage, "T-03 방어한 턴 피해");
        eq(11, first(act(b, BattleAction.ATTACK), ActionResult.EventType.ENEMY_ATTACK).damage, "T-03 다음 턴 피해");
    }

    static void t04AiNotCharged() {
        BattleManager b = battle(new Hacker("해커"), enemy(80, 10, 120), new Inventory());
        ActionResult r = b.performAction(BattleAction.CALL_AI_AGENT);
        check(!r.success, "T-04 충전 전 필살기 거절");
        eq(0, r.state.turn, "T-04 턴 유지");
        eq(0, r.state.charge, "T-04 충전 유지");
        eq(100, r.state.playerHp, "T-04 HP 유지");
    }

    static void t05AiCharged() {
        BattleManager b = battle(new Hacker("해커"), enemy(1000, 1, 0), new Inventory());
        act(b, BattleAction.ATTACK);
        act(b, BattleAction.DEFEND);
        eq(3, act(b, BattleAction.ATTACK).state.charge, "T-05 충전 3");
        eq(3, act(b, BattleAction.ATTACK).state.charge, "T-05 충전 완료 뒤 3 유지");
        ActionResult r = act(b, BattleAction.CALL_AI_AGENT);
        eq(30, first(r, ActionResult.EventType.AI_AGENT).damage, "T-05 필살기 피해(공격력 2배)");
        eq(0, r.state.charge, "T-05 필살기 뒤 충전 0");
    }

    static void t06Victory() {
        Hacker h = new Hacker("해커");
        BattleManager b = battle(h, enemy(10, 10, 120), new Inventory());
        ActionResult r = act(b, BattleAction.ATTACK);
        eq(10, first(r, ActionResult.EventType.PLAYER_ATTACK).damage, "T-06 실제 피해는 남은 HP만큼");
        eq(0, count(r, ActionResult.EventType.ENEMY_ATTACK), "T-06 승리 시 반격 없음");
        eq(1, count(r, ActionResult.EventType.REWARD), "T-06 보상 1회");
        eq(ActionResult.Outcome.VICTORY, r.state.outcome, "T-06 결과");
        eq(2, h.getLevel(), "T-06 레벨");
        eq(20L, h.getExperience(), "T-06 경험치");
        check(!b.performAction(BattleAction.ATTACK).success, "T-06 종료된 전투는 거절");
    }

    static void t07LevelUp() {
        Hacker h = new Hacker("해커");
        h.gainExperience(350);
        eq(3, h.getLevel(), "T-07 레벨");
        eq(50L, h.getExperience(), "T-07 잔여 경험치");
        eq(140, h.getMaxHealthPoint(), "T-07 최대 HP");
        eq(25, h.getStrength(), "T-07 공격력");
        try {
            h.gainExperience(-1);
            check(false, "T-07 음수 경험치 거절");
        } catch (IllegalArgumentException e) {
            check(true, "T-07 음수 경험치 거절");
        }
    }

    static void t08Recovery() {
        Hacker h = new Hacker("해커");
        h.takeDamage(10);
        BattleManager b = battle(h, enemy(1000, 10, 0), new Inventory());
        ActionResult r = act(b, BattleAction.USE_RECOVERY);
        eq(10, first(r, ActionResult.EventType.RECOVERY).recovered, "T-08 실제 회복량");
        eq(2, r.state.recoveryCount, "T-08 수량 차감");
        eq(1, count(r, ActionResult.EventType.ENEMY_ATTACK), "T-08 전투 중 사용하면 반격");
    }

    static void t09RecoveryRejected() {
        BattleManager full = battle(new Hacker("해커"), enemy(1000, 10, 0), new Inventory());
        ActionResult r = full.performAction(BattleAction.USE_RECOVERY);
        check(!r.success, "T-09 최대 HP에서 거절");
        eq(0, r.state.turn, "T-09 턴 유지");
        eq(0, r.state.charge, "T-09 충전 유지");
        eq(3, r.state.recoveryCount, "T-09 수량 유지");

        Hacker hurt = new Hacker("해커");
        hurt.takeDamage(10);
        ActionResult none = battle(hurt, enemy(1000, 10, 0), new Inventory(0)).performAction(BattleAction.USE_RECOVERY);
        check(!none.success, "T-09 수량 0에서 거절");
        eq(0, none.state.turn, "T-09 수량 0에서 턴 유지");
    }

    static void t11PresentationLock() {
        BattleManager b = battle(new Hacker("해커"), enemy(1000, 10, 0), new Inventory());
        ActionResult r1 = b.performAction(BattleAction.ATTACK);
        ActionResult r2 = b.performAction(BattleAction.ATTACK);
        check(!r2.success, "T-11 연출 완료 전 두 번째 요청 거절");
        eq(r1.state.playerHp, r2.state.playerHp, "T-11 중복 피해 없음");
        eq(1, r2.state.turn, "T-11 턴 한 번만 증가");
        check(!b.completePresentation(99), "T-11 오래된 완료 알림 무시");
        check(b.completePresentation(1), "T-11 올바른 완료 알림");
        check(b.canAct(), "T-11 완료 뒤 행동 가능");
    }

    /** 1=공격, 2=방어, 3=AI 에이전트, 4=복구 순서로 6턴 승리하는 콘솔 예제. */
    static void t17Scenario() {
        Hacker h = new Hacker("해커");
        BattleManager b = battle(h, enemy(80, 10, 120), new Inventory());
        BattleAction[] order = {BattleAction.ATTACK, BattleAction.ATTACK, BattleAction.ATTACK,
                BattleAction.USE_RECOVERY, BattleAction.CALL_AI_AGENT, BattleAction.ATTACK};
        ActionResult last = null;
        for (BattleAction a : order) last = act(b, a);
        eq(6, last.state.turn, "T-17 턴");
        eq(ActionResult.Outcome.VICTORY, last.state.outcome, "T-17 결과");
        eq(2, h.getLevel(), "T-17 레벨");
        eq(20L, h.getExperience(), "T-17 경험치");
        eq(80, h.getHealthPoint(), "T-17 HP");
        eq(120, h.getMaxHealthPoint(), "T-17 최대 HP");
        eq(20, h.getStrength(), "T-17 공격력");
        eq(2, last.state.recoveryCount, "T-17 복구 수량(전투 종료 시점)");
    }

    // ---- 게임 진행 (GameManager) ----

    /** T-12, T-13: 웹 서버부터 중앙 서버까지 해금 순서와 보상, 은신처 정비를 확인한다. */
    static void flowThroughAllRegions(Path tmp) {
        GameManager g = new GameManager("해커");
        check(!g.moveTo(Region.FILE).success, "T-12 잠긴 지역 거절");
        check(g.moveTo(Region.WEB).success && g.isInBattle(), "T-12 웹 서버 전투 시작");
        check(!g.moveTo(Region.HIDEOUT).success, "전투 중 이동 거절");
        check(!g.saveGame(tmp.resolve("x.properties")).success, "전투 중 저장 거절");
        check(!g.restAtHideout().success, "전투 중 정비 거절");

        fight(g);
        GameManager.GameView v = g.getView();
        check(v.clearedRegions.contains(Region.WEB), "T-12 웹 서버 공략 기록");
        check(v.unlockedRegions.contains(Region.FILE) && v.unlockedRegions.contains(Region.AUTH), "T-12 파일·인증 서버 해금");
        check(!v.unlockedRegions.contains(Region.CORE), "T-12 중앙 서버는 아직 잠김");
        eq(4, v.recoveryCount, "최초 공략 보상으로 복구 프로그램 +1");
        check(g.moveTo(Region.WEB).success && !g.isInBattle(), "공략한 지역은 전투 없이 재방문");

        // T-13: 손상된 HP로 은신처 정비
        check(g.getView().hp < g.getView().maxHp, "T-13 전투 뒤 HP가 줄어 있음");
        check(!g.restAtHideout().success, "T-13 은신처 밖에서는 정비 거절");
        g.moveTo(Region.HIDEOUT);
        int recovery = g.getView().recoveryCount;
        check(g.restAtHideout().success, "T-13 정비 성공");
        eq(g.getView().maxHp, g.getView().hp, "T-13 최대 HP까지 회복");
        eq(recovery, g.getView().recoveryCount, "T-13 아이템 수량 유지");
        check(!g.restAtHideout().success, "T-13 최대 HP면 변화 없음");

        clear(g, Region.FILE);
        check(!g.getView().unlockedRegions.contains(Region.CORE), "중앙 서버는 파일 서버만으로는 잠김");
        clear(g, Region.AUTH);
        check(g.getView().unlockedRegions.contains(Region.CORE), "파일·인증 서버를 모두 공략하면 중앙 서버 해금");
        clear(g, Region.CORE);
        check(g.getView().gameCleared, "중앙 서버 공략 시 게임 클리어");
    }

    /** T-16: 패배하면 은신처로 복귀해 전체 회복하고, 지역은 미공략으로 남고, 새 적은 초기 HP로 나온다. */
    static void t16Defeat(Path tmp) throws IOException {
        Path file = tmp.resolve("low-hp.properties");
        GameManager g = new GameManager("해커");
        g.saveGame(file);
        write(file, edit(file, "player.hp", "1"));
        check(g.loadGame(file).success, "T-16 HP 1 상태 불러오기");
        g.moveTo(Region.WEB);
        ActionResult r = g.performBattleAction(BattleAction.ATTACK);
        eq(ActionResult.Outcome.DEFEAT, r.state.outcome, "T-16 패배");
        g.completeBattlePresentation(r.state.turn);
        GameManager.GameView v = g.getView();
        eq(Region.HIDEOUT, v.currentRegion, "T-16 은신처 복귀");
        eq(v.maxHp, v.hp, "T-16 전체 회복");
        check(!v.clearedRegions.contains(Region.WEB), "T-16 미공략 유지");
        g.moveTo(Region.WEB);
        eq(80, g.getBattleSnapshot().enemyHp, "T-16 새 적은 초기 HP");
    }

    /** T-14: 저장 뒤 다른 객체로 불러와도 같은 상태. */
    static void t14SaveLoad(Path tmp) {
        Path file = tmp.resolve("save.properties");
        GameManager g = new GameManager("해커");
        g.moveTo(Region.WEB);
        fight(g);
        check(g.saveGame(file).success, "T-14 저장 성공");
        GameManager other = new GameManager("다른 이름");
        check(other.loadGame(file).success, "T-14 불러오기 성공");
        check(sameView(g.getView(), other.getView()), "T-14 저장 전후 상태 동일");
    }

    /** T-15: 파일 없음·손상·알 수 없는 버전·규칙에 맞지 않는 값은 거절하고 현재 상태를 유지한다. */
    static void t15BadFiles(Path tmp) throws IOException {
        Path good = tmp.resolve("good.properties");
        GameManager g = new GameManager("해커");
        g.saveGame(good);
        GameManager.GameView before = g.getView();

        check(!g.loadGame(tmp.resolve("none.properties")).success, "T-15 파일 없음");
        Path garbage = tmp.resolve("garbage.properties");
        Files.write(garbage, "이건 저장 파일이 아님".getBytes(StandardCharsets.UTF_8));
        check(!g.loadGame(garbage).success, "T-15 손상된 파일");
        String[][] bad = {
                {"saveVersion", "99"},
                {"player.level", "abc"},
                {"player.strength", "999"},
                {"world.clearedRegionIds", "core"},
        };
        for (String[] kv : bad) {
            Path p = tmp.resolve("bad-" + kv[0] + ".properties");
            write(p, edit(good, kv[0], kv[1]));
            check(!g.loadGame(p).success, "T-15 거절: " + kv[0] + "=" + kv[1]);
        }
        check(sameView(before, g.getView()), "T-15 거절 뒤 기존 상태 유지");
    }

    /** 그림 점검: ImageManager가 읽는 그림이 모두 있고, images/와 images/archive/의 그림이 모두 images/README.md에 적혀 있다. 저장소 폴더에서 실행해야 한다. */
    static void imagesAreListed() throws IOException {
        check(new ImageManager().getMissingFiles().isEmpty(), "ImageManager가 읽는 그림이 모두 있다: " + new ImageManager().getMissingFiles());
        String list = new String(Files.readAllBytes(java.nio.file.Paths.get("images", "README.md")), StandardCharsets.UTF_8);
        for (String folder : new String[]{"images", "images/archive"}) {
            try (java.nio.file.DirectoryStream<Path> pngs = Files.newDirectoryStream(java.nio.file.Paths.get(folder), "*.png")) {
                for (Path png : pngs) check(list.contains(png.getFileName().toString()), "images/README.md에 적혀 있다: " + png);
            }
        }
    }

    // ---- 도우미 ----

    private static void fight(GameManager g) {
        for (int i = 0; i < 60 && g.isInBattle(); i++) {
            BattleAction a = g.canCallAiAgent() ? BattleAction.CALL_AI_AGENT
                    : g.canUseRecovery() && g.getView().hp <= 45 ? BattleAction.USE_RECOVERY
                    : BattleAction.ATTACK;
            ActionResult r = g.performBattleAction(a);
            if (!r.success) throw new IllegalStateException(r.message);
            g.completeBattlePresentation(r.state.turn);
        }
        check(!g.isInBattle(), "전투가 60턴 안에 끝남");
    }

    /** 은신처에서 정비한 뒤 지역을 공략한다. */
    private static void clear(GameManager g, Region region) {
        g.moveTo(Region.HIDEOUT);
        g.restAtHideout();
        check(g.moveTo(region).success && g.isInBattle(), region.getDisplayName() + " 전투 시작");
        fight(g);
        check(g.getView().clearedRegions.contains(region), region.getDisplayName() + " 공략 기록");
    }

    private static BattleManager battle(Hacker h, SecurityProgram e, Inventory inv) {
        return new BattleManager(h, e, inv);
    }

    private static SecurityProgram enemy(int hp, int strength, int reward) {
        return new SecurityProgram("test", "시험 적", hp, strength, reward);
    }

    /** 행동을 요청하고, 성공했으면 연출 완료까지 알린다. */
    private static ActionResult act(BattleManager b, BattleAction a) {
        ActionResult r = b.performAction(a);
        if (r.success) b.completePresentation(r.state.turn);
        return r;
    }

    private static ActionResult.BattleEvent first(ActionResult r, ActionResult.EventType t) {
        for (ActionResult.BattleEvent e : r.events) if (e.type == t) return e;
        throw new IllegalStateException(t + " 이벤트가 없습니다.");
    }

    private static int count(ActionResult r, ActionResult.EventType t) {
        int n = 0;
        for (ActionResult.BattleEvent e : r.events) if (e.type == t) n++;
        return n;
    }

    private static boolean sameView(GameManager.GameView a, GameManager.GameView b) {
        return a.level == b.level && a.experience == b.experience && a.hp == b.hp
                && a.maxHp == b.maxHp && a.strength == b.strength
                && a.recoveryCount == b.recoveryCount && a.currentRegion == b.currentRegion
                && a.clearedRegions.equals(b.clearedRegions)
                && a.unlockedRegions.equals(b.unlockedRegions);
    }

    /** 저장 파일을 읽어 한 항목만 바꾼 속성을 돌려준다. */
    private static Properties edit(Path file, String key, String value) throws IOException {
        Properties p = new Properties();
        try (Reader in = Files.newBufferedReader(file, StandardCharsets.UTF_8)) {
            p.load(in);
        }
        p.setProperty(key, value);
        return p;
    }

    private static void write(Path file, Properties p) throws IOException {
        try (Writer out = Files.newBufferedWriter(file, StandardCharsets.UTF_8)) {
            p.store(out, null);
        }
    }

    private static void check(boolean ok, String name) {
        if (ok) passed++;
        else {
            failed++;
            System.out.println("실패: " + name);
        }
    }

    private static void eq(Object expected, Object actual, String name) {
        check(Objects.equals(expected, actual), name + " (기대 " + expected + ", 실제 " + actual + ")");
    }
}
