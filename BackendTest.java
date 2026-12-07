package swg_eng_rpg;

import java.io.Reader;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.Comparator;
import java.util.Locale;
import java.util.Properties;
import java.util.stream.Stream;

/**
 * 외부 테스트 라이브러리 없이 실행하는 백엔드 회귀 검사.
 * 실행: java -Dfile.encoding=UTF-8 -cp out swg_eng_rpg.BackendTest
 * GUI를 열지 않고, 실제 saves 폴더 대신 별도 임시 폴더를 사용한다.
 */
public final class BackendTest {
    private int passed;
    private int failed;

    @FunctionalInterface
    private interface TestCase { void run() throws Exception; }

    public static void main(String[] args) throws Exception {
        BackendTest tests = new BackendTest();
        tests.run("새 게임 초기 상태", tests::initialState);
        tests.run("충전 부족 및 연출 중 입력 차단", tests::invalidActions);
        tests.run("최초 보상 및 중복 지급 방지", tests::firstClearReward);
        tests.run("패배 처리 및 재도전", tests::defeat);
        tests.run("두 분기 순서로 전체 공략", tests::bothRoutes);
        Path temporary = Files.createTempDirectory("hacker-rpg-test-");
        try {
            tests.run("저장 복원 및 새 게임", () -> tests.roundTrip(temporary));
            tests.run("손상된 저장 파일에서 현재 상태 보호", () -> tests.invalidSaves(temporary));
            tests.run("전투 중 저장 차단 및 쓰기 실패 보호", () -> tests.saveGuards(temporary));
            tests.run("지역 ID 대소문자 호환", () -> tests.regionIdCompatibility(temporary));
            tests.run("중복 저장 항목 거절 및 상태 보존", () -> tests.duplicateSaveKeys(temporary));
        } finally {
            // 이 테스트가 만든 임시 폴더 안의 파일만 정리한다.
            try (Stream<Path> paths = Files.walk(temporary)) {
                for (Path path : paths.sorted(Comparator.reverseOrder()).toList()) {
                    Files.deleteIfExists(path);
                }
            }
        }
        System.out.printf("%n결과: %d개 통과 / %d개 실패%n", tests.passed, tests.failed);
        if (tests.failed > 0) System.exit(1);
    }

    private void run(String name, TestCase test) {
        try {
            test.run();
            passed++;
            System.out.println("[PASS] " + name);
        } catch (Exception | AssertionError e) {
            failed++;
            System.out.println("[FAIL] " + name + " : " + e);
        }
    }

    private static void check(boolean condition, String message) {
        if (!condition) throw new AssertionError(message);
    }

    private void initialState() {
        GameManager.GameView v = new GameManager("검사 해커").getView();
        check(v.level == 1 && v.hp == 100 && v.maxHp == 100 && v.strength == 15,
                "초기 능력치 불일치");
        check(v.experience == 0 && v.recoveryCount == 3, "초기 경험치/아이템 불일치");
        check(v.currentRegion == Region.HIDEOUT && !v.inBattle && !v.gameCleared,
                "초기 위치/진행 상태 불일치");
        check(v.unlockedRegions.size() == 2 && v.unlockedRegions.contains(Region.WEB)
                && v.unlockedRegions.contains(Region.HIDEOUT) && v.clearedRegions.isEmpty(),
                "초기 접근 권한 불일치");
    }

    private void invalidActions() {
        GameManager g = new GameManager("해커");
        check(!g.moveTo(Region.CORE).success, "잠긴 지역으로 이동됨");
        check(g.moveTo(Region.WEB).success, "웹 서버 진입 실패");
        ActionResult r = g.performBattleAction(BattleAction.CALL_AI_AGENT);
        check(!r.success && r.events.isEmpty() && r.state.turn == 0 && r.state.charge == 0
                && r.state.playerHp == 100 && r.state.enemyHp == 80, "충전 부족 요청이 상태를 변경함");
        r = g.performBattleAction(BattleAction.ATTACK);
        check(r.success && r.state.playerHp == 90 && r.state.enemyHp == 65, "공격/반격 불일치");
        ActionResult duplicate = g.performBattleAction(BattleAction.ATTACK);
        check(!duplicate.success && duplicate.state.turn == 1 && duplicate.state.playerHp == 90
                && duplicate.state.enemyHp == 65, "연출 중 중복 공격 처리됨");
        check(!g.completeBattlePresentation(r.state.turn + 1).success, "잘못된 턴 완료 승인됨");
        check(g.completeBattlePresentation(r.state.turn).success && g.canAct(), "연출 잠금 해제 실패");
    }

    private void firstClearReward() {
        GameManager g = new GameManager("해커");
        int lastTurn = win(g, Region.WEB);
        GameManager.GameView v = g.getView();
        check(v.recoveryCount == 4, "최초 공략 보상은 1개여야 함");
        check(v.level == 2 && v.experience == 20, "경험치 보상 불일치");
        String before = state(g);
        check(!g.completeBattlePresentation(lastTurn).success, "완료 요청이 중복 승인됨");
        check(state(g).equals(before), "중복 완료 요청이 상태를 변경함");
        check(g.moveTo(Region.WEB).success && !g.isInBattle(), "재방문에서 전투 발생");
        check(state(g).equals(before), "재방문에서 보상 중복 지급");
    }

    private void defeat() {
        GameManager g = new GameManager("해커");
        check(g.moveTo(Region.WEB).success, "진입 실패");
        for (int i = 0; g.isInBattle() && i < 100; i++) {
            ActionResult r = g.performBattleAction(BattleAction.DEFEND);
            check(r.success, "방어 실패");
            check(g.completeBattlePresentation(r.state.turn).success, "연출 완료 실패");
        }
        GameManager.GameView v = g.getView();
        check(!v.inBattle && v.currentRegion == Region.HIDEOUT && v.hp == v.maxHp,
                "패배 후 복귀/회복 실패");
        check(v.clearedRegions.isEmpty() && v.recoveryCount == 3 && v.experience == 0,
                "패배했는데 보상이 지급됨");
        check(g.moveTo(Region.WEB).success && g.getBattleSnapshot().enemyHp == 80,
                "재도전 적의 체력이 초기화되지 않음");
    }

    private void bothRoutes() {
        for (Region[] order : new Region[][] {
                {Region.WEB, Region.FILE, Region.AUTH, Region.CORE},
                {Region.WEB, Region.AUTH, Region.FILE, Region.CORE}}) {
            GameManager g = new GameManager("해커");
            for (int i = 0; i < order.length; i++) {
                check(g.moveTo(Region.HIDEOUT).success, "은신처 이동 실패");
                g.restAtHideout();
                win(g, order[i]);
                check(g.getView().recoveryCount == 4 + i, "지역별 보상 불일치");
                if (i == 0) check(g.getView().unlockedRegions.containsAll(
                        Arrays.asList(Region.FILE, Region.AUTH)), "분기 해금 실패");
                if (i == 1) check(!g.getView().unlockedRegions.contains(Region.CORE), "중앙 서버 조기 해금");
                if (i == 2) check(g.getView().unlockedRegions.contains(Region.CORE), "중앙 서버 해금 실패");
            }
            check(g.getView().gameCleared && g.getView().level == 4
                    && g.getView().experience == 100, "최종 공략 상태/경험치 불일치");
        }
    }

    private void roundTrip(Path directory) throws Exception {
        GameManager g = new GameManager("저장 검사 해커");
        win(g, Region.WEB);
        check(g.useRecoveryItem().success, "전투 밖 복구 사용 실패");
        String expected = state(g);
        Path file = directory.resolve("roundtrip.properties");
        check(g.saveGame(file).success, "저장 실패");
        byte[] saved = Files.readAllBytes(file);
        g.startNewGame();
        check(g.getView().recoveryCount == 3 && g.getView().clearedRegions.isEmpty(), "새 게임 초기화 실패");
        check(Arrays.equals(saved, Files.readAllBytes(file)), "새 게임이 저장 파일을 변경함");
        GameManager loaded = new GameManager("다른 이름");
        check(loaded.loadGame(file).success && state(loaded).equals(expected), "저장 상태 복원 불일치");
        check(loaded.moveTo(Region.WEB).success && state(loaded).equals(expected), "복원 후 보상 중복 지급");
    }

    private void invalidSaves(Path directory) throws Exception {
        GameManager g = new GameManager("해커");
        win(g, Region.WEB);
        String before = state(g);
        Path good = directory.resolve("good.properties");
        check(g.saveGame(good).success, "기준 파일 저장 실패");
        Properties original = new Properties();
        try (Reader reader = Files.newBufferedReader(good, StandardCharsets.UTF_8)) { original.load(reader); }
        String[][] changes = {{"saveVersion", "999"}, {"player.hp", "-1"},
                {"inventory.recoveryCount", "-1"}, {"world.currentRegionId", "unknown"},
                {"world.unlockedRegionIds", "hideout"}, {"player.level", "not-a-number"}};
        Path bad = directory.resolve("broken.properties");
        for (String[] change : changes) {
            Properties data = new Properties(); data.putAll(original); data.setProperty(change[0], change[1]);
            try (Writer writer = Files.newBufferedWriter(bad, StandardCharsets.UTF_8)) { data.store(writer, "test"); }
            check(!g.loadGame(bad).success && state(g).equals(before), "손상 파일이 현재 상태를 변경함: " + change[0]);
        }
        Files.writeString(bad, "saveVersion=1\n", StandardCharsets.UTF_8);
        check(!g.loadGame(bad).success && state(g).equals(before), "필수 항목 누락 처리 실패");
        check(!g.loadGame(directory.resolve("missing.properties")).success && state(g).equals(before),
                "존재하지 않는 파일 처리 실패");
    }

    private void saveGuards(Path directory) throws Exception {
        GameManager g = new GameManager("해커");
        Path file = directory.resolve("protected.properties");
        check(g.saveGame(file).success, "기준 저장 실패");
        byte[] before = Files.readAllBytes(file);
        check(g.moveTo(Region.WEB).success, "전투 진입 실패");
        String current = state(g);
        check(!g.saveGame(file).success && !g.loadGame(file).success, "전투 중 파일 작업 승인됨");
        check(state(g).equals(current) && Arrays.equals(before, Files.readAllBytes(file)), "전투 중 상태/파일 변경됨");
        GameManager outside = new GameManager("해커");
        check(!outside.saveGame(file.resolve("child.properties")).success, "파일 아래에 저장 성공으로 처리됨");
        check(Arrays.equals(before, Files.readAllBytes(file)), "저장 실패로 기존 파일 훼손");
    }

    private void regionIdCompatibility(Path directory) throws Exception {
        GameManager g = new GameManager("호환 검사 해커");
        win(g, Region.WEB);
        String expected = state(g);
        Path file = directory.resolve("region-case.properties");
        check(g.saveGame(file).success, "기준 저장 실패");
        Properties data = new Properties();
        try (Reader reader = Files.newBufferedReader(file, StandardCharsets.UTF_8)) { data.load(reader); }
        check(data.getProperty("world.currentRegionId").equals("web"), "기존 소문자 저장 형식 변경됨");
        for (String key : new String[]{"world.currentRegionId", "world.clearedRegionIds",
                "world.unlockedRegionIds"}) {
            data.setProperty(key, data.getProperty(key).toUpperCase(Locale.ROOT));
        }
        try (Writer writer = Files.newBufferedWriter(file, StandardCharsets.UTF_8)) { data.store(writer, "test"); }
        GameManager loaded = new GameManager("다른 해커");
        check(loaded.loadGame(file).success && state(loaded).equals(expected), "명세서의 대문자 ID 복원 실패");
        data.setProperty("world.clearedRegionIds", "web,WEB");
        try (Writer writer = Files.newBufferedWriter(file, StandardCharsets.UTF_8)) { data.store(writer, "test"); }
        check(!loaded.loadGame(file).success && state(loaded).equals(expected), "대소문자 혼합 중복 지역 허용됨");
    }

    private void duplicateSaveKeys(Path directory) throws Exception {
        GameManager g = new GameManager("중복 검사 해커");
        win(g, Region.WEB);
        String before = state(g);
        Path file = directory.resolve("duplicate.properties");
        check(g.saveGame(file).success, "기준 저장 실패");
        String original = Files.readString(file, StandardCharsets.UTF_8);
        // 같은 값, 다른 값, 이스케이프된 키 모두 Properties가 해석한 키 기준으로 거절한다.
        for (String duplicate : new String[]{"saveVersion=1", "player.hp=1",
                "player\\.hp: 1", "world.currentRegionId=hideout"}) {
            Files.writeString(file, original + "\n" + duplicate + "\n", StandardCharsets.UTF_8);
            GameManager.OperationResult result = g.loadGame(file);
            check(!result.success && state(g).equals(before), "중복 키가 허용되거나 상태가 바뀜: " + duplicate);
            check(result.message.contains("중복"), "중복 항목 오류 안내 누락");
        }
        Files.writeString(file, original, StandardCharsets.UTF_8);
        check(g.loadGame(file).success && state(g).equals(before), "정상 저장 파일 복원 실패");
    }

    /** 실패 시 무한 반복하지 않도록 전투당 최대 행동 수를 제한한다. */
    private static int win(GameManager g, Region region) {
        check(g.moveTo(region).success && g.isInBattle(), "전투 시작 실패: " + region);
        int last = 0;
        for (int i = 0; g.isInBattle() && i < 100; i++) {
            ActionResult r = g.performBattleAction(g.canCallAiAgent()
                    ? BattleAction.CALL_AI_AGENT : BattleAction.ATTACK);
            check(r.success, "행동 실패: " + r.message);
            last = r.state.turn;
            check(g.completeBattlePresentation(last).success, "연출 완료 실패");
        }
        check(!g.isInBattle() && g.getView().clearedRegions.contains(region), "공략 실패: " + region);
        return last;
    }

    private static String state(GameManager g) {
        GameManager.GameView v = g.getView();
        return v.playerName + "|" + v.level + "|" + v.hp + "|" + v.maxHp + "|" + v.strength
                + "|" + v.experience + "|" + v.requiredExperience + "|" + v.recoveryCount
                + "|" + v.currentRegion + "|" + v.inBattle + "|" + v.gameCleared
                + "|" + v.unlockedRegions + "|" + v.clearedRegions;
    }
}
