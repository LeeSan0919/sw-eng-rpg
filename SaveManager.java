package swg_eng_rpg;

import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.EnumSet;
import java.util.Locale;
import java.util.Properties;
import java.util.Set;

/** 저장 형식 변환과 검증 담당. GUI는 GameManager의 저장 API를 사용한다. */
public final class SaveManager {
    private static final String VERSION = "1";
    private SaveManager() { }

    static void save(Path path, GameState state) throws IOException {
        if (path == null) throw new IllegalArgumentException("저장 경로가 필요합니다.");
        Properties data = new Properties();
        Hacker p = state.player();
        data.setProperty("saveVersion", VERSION);
        data.setProperty("player.name", p.getName());
        data.setProperty("player.level", String.valueOf(p.getLevel()));
        data.setProperty("player.experience", String.valueOf(p.getExperience()));
        data.setProperty("player.hp", String.valueOf(p.getHealthPoint()));
        data.setProperty("player.maxHp", String.valueOf(p.getMaxHealthPoint()));
        data.setProperty("player.strength", String.valueOf(p.getStrength()));
        data.setProperty("inventory.recoveryCount", String.valueOf(state.inventory().getRecoveryCount()));
        data.setProperty("world.currentRegionId", id(state.getCurrentRegion()));
        Set<Region> unlocked = EnumSet.noneOf(Region.class);
        for (Region region : Region.values()) if (state.isUnlocked(region)) unlocked.add(region);
        data.setProperty("world.unlockedRegionIds", encodeRegions(unlocked));
        data.setProperty("world.clearedRegionIds", encodeRegions(state.getClearedRegions()));
        // 현재 규칙으로 복원할 수 있는 데이터만 저장한다.
        decode(data);

        Path target = path.toAbsolutePath().normalize();
        Path parent = target.getParent();
        if (parent == null || target.getFileName() == null)
            throw new IllegalArgumentException("저장 경로에는 파일명을 지정하세요.");
        Files.createDirectories(parent);
        Path temp = Files.createTempFile(parent, ".rpg-save-", ".tmp");
        try {
            try (Writer writer = Files.newBufferedWriter(temp, StandardCharsets.UTF_8)) {
                data.store(writer, "Hacker RPG save version " + VERSION);
            }
            try {
                Files.move(temp, target, StandardCopyOption.ATOMIC_MOVE,
                        StandardCopyOption.REPLACE_EXISTING);
            } catch (AtomicMoveNotSupportedException e) {
                // 원본을 먼저 지우거나 비원자 교체로 재시도하지 않는다.
                throw new IOException("이 저장 위치는 안전한 파일 교체를 지원하지 않습니다. 다른 위치를 선택하세요.", e);
            }
        } finally {
            // 정리 실패로 정상 저장 결과를 실패로 보고하지 않는다.
            try { Files.deleteIfExists(temp); } catch (IOException | SecurityException ignored) { }
        }
    }

    static GameState load(Path path) throws IOException {
        if (path == null) throw new IllegalArgumentException("저장 경로가 필요합니다.");
        if (!Files.isRegularFile(path)) throw new IOException("저장 파일이 없거나 일반 파일이 아닙니다.");
        Properties data = new UniqueProperties();
        try (Reader reader = Files.newBufferedReader(path, StandardCharsets.UTF_8)) {
            data.load(reader);
        }
        return decode(data);
    }

    private static GameState decode(Properties data) {
        if (!VERSION.equals(required(data, "saveVersion")))
            throw new IllegalArgumentException("지원하지 않는 저장 버전입니다.");
        Hacker player = Hacker.restore(required(data, "player.name"),
                integer(data, "player.level"), number(data, "player.experience"),
                integer(data, "player.hp"), integer(data, "player.maxHp"),
                integer(data, "player.strength"));
        Inventory inventory = new Inventory(integer(data, "inventory.recoveryCount"));
        Region current = region(required(data, "world.currentRegionId"));
        Set<Region> cleared = regions(required(data, "world.clearedRegionIds"));
        Set<Region> unlocked = regions(required(data, "world.unlockedRegionIds"));
        return GameState.restore(player, inventory, current, cleared, unlocked);
    }

    private static String required(Properties data, String key) {
        String value = data.getProperty(key);
        if (value == null) throw new IllegalArgumentException("필수 저장 항목 누락: " + key);
        return value;
    }

    private static long number(Properties data, String key) {
        try { return Long.parseLong(required(data, key).trim()); }
        catch (NumberFormatException e) { throw new IllegalArgumentException("숫자 형식 오류: " + key); }
    }

    private static int integer(Properties data, String key) {
        long value = number(data, key);
        if (value < Integer.MIN_VALUE || value > Integer.MAX_VALUE)
            throw new IllegalArgumentException("숫자 범위 오류: " + key);
        return (int) value;
    }

    private static String id(Region region) { return region.name().toLowerCase(Locale.ROOT); }

    private static Region region(String value) {
        // 기존 소문자 저장 형식과 명세서의 enum 이름을 모두 읽는다.
        for (Region region : Region.values()) if (region.name().equalsIgnoreCase(value.trim())) return region;
        throw new IllegalArgumentException("알 수 없는 지역 ID: " + value);
    }

    /** Properties의 기본 동작인 '마지막 값으로 덮어쓰기' 대신 손상된 입력을 거절한다. */
    private static final class UniqueProperties extends Properties {
        private static final long serialVersionUID = 1L;

        @Override
        public synchronized Object put(Object key, Object value) {
            if (containsKey(key)) {
                throw new IllegalArgumentException("저장 항목이 중복되었습니다: " + key);
            }
            return super.put(key, value);
        }
    }

    private static String encodeRegions(Set<Region> regions) {
        StringBuilder result = new StringBuilder();
        for (Region region : Region.values()) {
            if (regions.contains(region)) {
                if (result.length() > 0) result.append(',');
                result.append(id(region));
            }
        }
        return result.toString();
    }

    private static Set<Region> regions(String value) {
        Set<Region> result = EnumSet.noneOf(Region.class);
        if (value.isEmpty()) return result;
        for (String token : value.split(",", -1)) {
            if (!result.add(region(token.trim())))
                throw new IllegalArgumentException("저장된 지역 ID가 중복되었습니다.");
        }
        return result;
    }
}
