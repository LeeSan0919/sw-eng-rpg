package swg_eng_rpg;

import java.util.Collections;
import java.util.EnumSet;
import java.util.Set;

public class GameState {
    private final Hacker player;
    private final Inventory inventory;
    private Region currentRegion;
    private final EnumSet<Region> clearedRegions;

    public GameState(String playerName) {
        player = new Hacker(playerName);
        inventory = new Inventory();
        currentRegion = Region.HIDEOUT;
        clearedRegions = EnumSet.noneOf(Region.class);
    }

    private GameState(Hacker player, Inventory inventory, Region current,
                      Set<Region> cleared) {
        this.player = player;
        this.inventory = inventory;
        this.currentRegion = current;
        this.clearedRegions = EnumSet.noneOf(Region.class);
        this.clearedRegions.addAll(cleared);
    }

    /** 현재 게임과 독립된 상태를 만들고 지역 간 일관성을 검증한다. */
    static GameState restore(Hacker player, Inventory inventory, Region current,
                             Set<Region> cleared, Set<Region> unlocked) {
        if (player == null || inventory == null || current == null
                || cleared == null || unlocked == null || cleared.contains(Region.HIDEOUT)) {
            throw new IllegalArgumentException("저장된 지역 정보가 올바르지 않습니다.");
        }
        GameState restored = new GameState(player, inventory, current, cleared);
        for (Region region : Region.values()) {
            if (restored.isCleared(region) && !restored.isUnlocked(region)) {
                throw new IllegalArgumentException("공략 순서가 해금 조건과 맞지 않습니다.");
            }
            if (unlocked.contains(region) != restored.isUnlocked(region)) {
                throw new IllegalArgumentException("저장된 접근 권한이 공략 상태와 맞지 않습니다.");
            }
        }
        if (!restored.isUnlocked(current)
                || (current.isBattleRegion() && !restored.isCleared(current))) {
            throw new IllegalArgumentException("전투 밖에서 저장할 수 없는 위치입니다.");
        }
        return restored;
    }

    Hacker player() { return player; }
    Inventory inventory() { return inventory; }

    void setCurrentRegion(Region region) {
        if (region == null) throw new IllegalArgumentException("지역이 필요합니다.");
        currentRegion = region;
    }

    void markCleared(Region region) {
        if (region == null || !region.isBattleRegion()) {
            throw new IllegalArgumentException("전투 지역이 필요합니다.");
        }
        clearedRegions.add(region);
    }

    public Region getCurrentRegion() { return currentRegion; }
    public boolean isCleared(Region region) { return clearedRegions.contains(region); }

    public boolean isUnlocked(Region region) {
        if (region == null) return false;
        switch (region) {
            case HIDEOUT:
            case WEB: return true;
            case FILE:
            case AUTH: return isCleared(Region.WEB);
            case CORE: return isCleared(Region.FILE) && isCleared(Region.AUTH);
            default: return false;
        }
    }

    public boolean isGameCleared() { return isCleared(Region.CORE); }

    public Set<Region> getClearedRegions() {
        return Collections.unmodifiableSet(EnumSet.copyOf(clearedRegions));
    }
}
