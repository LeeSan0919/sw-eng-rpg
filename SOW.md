# 정보보안 콘셉트 턴제 RPG 작업 명세서

- 문서 버전: 1.0 (최종 구현 기준)
- 최초 작성일: 2026-11-26
- 최종 수정일: 2026-12-08
- 개발 언어: Java (JDK 21 이상, Windows 11 기준)
- 패키지: `swg_eng_rpg`
- 저장소: https://github.com/LeeSan0919/sw-eng-rpg
- 기반 코드: 수업에서 사용한 `GameCharacter.java`

## 1. 프로젝트 개요 및 범위

플레이어가 해커 아바타로 가상의 네트워크를 탐험하고, 시스템을 지키는 보안 프로그램과 턴제 전투를 수행하는 Java Swing GUI 게임을 개발한다. 전투 결과에 따라 경험치와 능력치를 갱신하고 다음 시스템의 접근 권한을 해금한다.

구현 범위는 텍스트·이미지 기반 Swing GUI, 네트워크 탐험, 턴제 전투, 방어, AI 에이전트 필살기, 경험치·레벨업, 은신처 회복, 인벤토리·복구 프로그램, 파일 저장·불러오기이다. 실제 네트워크 공격, 별도 서버 구축, 외부 AI API 호출은 구현 범위에 포함하지 않으며, ChatGPT 에이전트는 이미지와 정해진 피해 계산으로 표현한다.

제안서 7.6에서 예시로 든 'ChatGPT 구독권' 아이템은 구현 범위에서 제외했다. 인벤토리의 도구는 복구 프로그램 한 종류이며, AI 에이전트 필살기는 턴 충전으로만 사용한다.

## 2. 팀원 및 담당 범위

| 구분 | 이름 | 학번 | 소속 | GitHub 계정 | 담당 |
|---|---|---|---|---|---|
| A | 태영준 | 2021245107 | 소프트웨어학과 | `taeyj123` | GUI, 입력, 화면 전환, 이미지와 전투 연출, 터미널 안내 바 |
| B | 이 산 | 2022240219 | 경영학부/소프트웨어학과 | `LeeSan0919` | 게임 상태, 전투 규칙, 성장, 지역 진행, 저장·복원, 백엔드 테스트 |
| 공동 | A·B | — | — | — | 인터페이스 합의, 통합 검증, 문서 및 발표 |

A는 실제 체력·경험치·수량을 직접 변경하지 않고 B의 처리 메서드(`GameManager`)를 호출한다. B는 화면 버튼의 활성화 여부와 별개로 요청 조건을 검증한다.

## 3. 기능 요구사항

| ID | 기능 | 입력 및 사전조건 | 처리 및 결과 | 예외 처리 | 상태 |
|---|---|---|---|---|---|
| FR-01 | 새 게임 | 새 게임 선택 | 레벨 1, 체력 100, 공격력 15, 경험치 0, 복구 3개로 시작 | 진행 중인 게임이 있으면 초기화 전 확인 대화상자 표시 | 구현 완료 |
| FR-02 | 상태 표시 | 화면 진입 또는 행동 완료 | 체력·최대 체력·공격력·레벨·경험치·충전·수량 표시 | 전투 밖에서는 적 정보 숨김 | 구현 완료 |
| FR-03 | 지역 이동 | 접근 가능한 지역 선택, 전투 밖 | 위치 변경, 미공략 전투 지역에서 적 생성 및 전투 시작 | 잠긴 지역·전투 중 이동 거절 | 구현 완료 |
| FR-04 | 지역 해금 | 해당 지역 전투 승리 | 공략 완료 기록, 조건을 만족한 다음 지역 해금 | 패배 시 공략 완료 처리 금지 | 구현 완료 |
| FR-05 | 일반 공격 | 전투 진행 중, 이전 연출 완료 | 공격력만큼 피해, 적 생존 시 반격 | 종료된 전투·연출 중 요청 거절 | 구현 완료 |
| FR-06 | 방어 | FR-05와 동일 | 이번 적 반격 피해를 절반(올림)으로 감소 | 다음 행동까지 방어 효과 유지 금지 | 구현 완료 |
| FR-07 | AI 에이전트 | 전투 진행 중, 충전 3, 연출 완료 | 공격력 2배 피해, 충전 0, 적 생존 시 반격 | 충전 부족 시 턴·체력 변경 없음 | 구현 완료 |
| FR-08 | 승패 및 보상 | 각 공격 처리 직후 | 적 체력 0이면 승리·경험치 지급, 해커 체력 0이면 패배 | 승리 후 반격·보상 중복 지급 금지 | 구현 완료 |
| FR-09 | 경험치·레벨업 | 전투 승리 | 경험치 지급, 기준 충족 동안 연속 레벨업, 초과분 이월 | 음수 경험치 거절 | 구현 완료 |
| FR-10 | 은신처 정비 | 전투 밖, 은신처 위치 | 체력을 최대 체력까지 회복 | 최대 체력이면 변화 없이 안내 | 구현 완료 |
| FR-11 | 인벤토리 조회 | 조회 선택 | 복구 프로그램 설명과 수량 표시, 턴 소비 없음 | 수량 0도 표시 | 구현 완료 |
| FR-12 | 복구 프로그램 | 살아 있음, 체력 부족, 수량 1 이상 | 최대 30 회복, 수량 1 차감; 전투 중 성공 시 적 반격 | 최대 체력·수량 부족 시 수량·턴·충전 유지 | 구현 완료 |
| FR-13 | 저장 | 저장 선택, 전투 밖 | 플레이어·아이템·위치·진행도를 파일 저장 | 전투 중 저장·쓰기 실패 안내 | 구현 완료 |
| FR-14 | 불러오기 | 불러오기 선택, 전투 밖 | 파일 검증 후 게임 상태와 화면 복원 | 파일 없음·손상·지원하지 않는 버전 시 현재 상태 유지 | 구현 완료 |
| FR-15 | 전투 연출 | 성공한 행동 결과 수신 | 이벤트 순서대로 공격·피격·회복·필살기·승패 표시 | 연출 중 중복 입력 차단 | 구현 완료 |

## 4. 전투 및 성장 규칙

### 4.1. 수치 기준

| 항목 | 규칙 |
|---|---|
| 해커 초기 상태 | 레벨 1, HP 100/100, 공격력 15, 경험치 0, 복구 프로그램 3개 |
| 지역별 적 능력치 | 5.1절 `Region` 표 참조 (최초 지역 웹 서버 방화벽: HP 80, 공격력 10, 처치 경험치 120) |
| 일반 공격 | 요청 피해 = 공격자의 공격력 |
| 실제 피해 | 요청 피해와 대상의 현재 HP 중 작은 값 |
| 방어 | 해당 반격 피해 = 적 공격력 / 2를 올림한 정수 |
| 필살기 | 요청 피해 = 해커 공격력 × 2 |
| 충전 | 공격·방어·복구 사용 성공마다 +1, 최대 3 |
| 필살기 사용 | 충전 3에서 선택 가능, 사용 즉시 0; 사용 턴에는 재충전하지 않음 |
| 충전 유지 | 충전 완료 후 다른 일반 행동을 해도 3 유지; 새 전투는 0 |
| 회복 | 실제 회복량 = min(30, 최대 HP - 현재 HP) |
| 레벨업 기준 | 현재 레벨 × 100; 다음 레벨에 필요한 전체 경험치 |
| 레벨업 효과 | 최대 HP +20, 공격력 +5; 현재 HP는 그대로 유지 |
| 경험치 이월 | 기준 경험치를 차감하고 남은 경험치에 대해 다시 레벨업 판정 |

공격·방어·복구 사용을 합쳐 3회 성공하면 네 번째 행동부터 필살기를 사용할 수 있다. 인벤토리 조회와 실행이 거절된 행동은 충전에 포함하지 않는다. 전투 밖 복구 사용은 전투 충전에 영향을 주지 않는다.

### 4.2. 한 턴의 처리 순서

```mermaid
flowchart TD
    A[행동 선택] --> B{실행 조건 충족}
    B -->|아니오| C[안내 후 상태 유지]
    B -->|예| D[플레이어 행동과 충전 처리]
    D --> E{적 체력 0}
    E -->|예| F[승리 및 경험치 지급]
    E -->|아니오| G[적 반격]
    G --> H{해커 체력 0}
    H -->|예| I[패배]
    H -->|아니오| J[전투 계속]
    F --> K[이벤트 순서대로 표시]
    I --> K
    J --> K
    K --> L[연출 완료 통보]
```

전투 처리는 한 요청에서 계산하고, GUI는 결과에 포함된 시점별 상태를 순서대로 표시한다. 피해량을 화면에서 재계산하지 않는다. 적 처치 경험치는 `BattleManager`에서 지급하고, `GameManager`에서는 최초 공략 보상(복구 프로그램 +1개)과 지역 해금 상태만 갱신한다.

## 5. 탐험 및 게임 진행 설계

### 5.1. 확정된 지역 구성 (`Region`)

```mermaid
flowchart TD
    H[은신처] --> W[웹 서버]
    W --> F[파일 서버]
    W --> A[인증 서버]
    F --> C[중앙 서버]
    A --> C
```

| 지역 ID | 표시명 | 최초 접근 | 해금 조건 | 적 (`typeId` / 이름) | 적 HP | 적 공격력 | 처치 경험치 |
|---|---|---|---|---|---|---|---|
| `HIDEOUT` | 은신처 | 가능 | 없음 | 없음 | — | — | — |
| `WEB` | 웹 서버 | 가능 | 없음 | `firewall` / 방화벽 | 80 | 10 | 120 |
| `FILE` | 파일 서버 | 불가 | 웹 서버 공략 | `antivirus` / 백신 프로그램 | 100 | 15 | 150 |
| `AUTH` | 인증 서버 | 불가 | 웹 서버 공략 | `auth_guard` / 인증 관리자 | 120 | 16 | 180 |
| `CORE` | 중앙 서버 | 불가 | 파일 서버와 인증 서버 모두 공략 | `core_guard` / 중앙 보안 시스템 | 180 | 22 | 250 |

화살표는 해금 의존 관계를 나타낸다. 전투 밖에서 해금된 지역 중 원하는 곳을 선택할 수 있으며, 분기 지역(`FILE`, `AUTH`)은 어느 쪽부터 공략해도 나머지 지역이 잠기지 않는다.

### 5.2. 확정된 진행 규칙

- 지역마다 `Region.createEnemy()`로 지정한 적 1개를 생성하고 승리하면 해당 지역을 공략 완료로 기록한다.
- 공략 완료 지역은 재방문할 수 있지만 전투와 경험치 지급은 반복하지 않는다.
- 전투 승리 후에도 현재 HP·경험치·아이템 수량을 그대로 유지한다.
- 은신처 정비는 무료 전체 회복이며, 복구 프로그램 수량은 보충하지 않는다.
- 지역 최초 공략 보상으로 복구 프로그램 1개를 지급한다(`FIRST_CLEAR_RECOVERY_REWARD = 1`). 재방문 시 지급하지 않으며, 보유 한도에 도달하면 추가하지 않는다.
- 패배 시 공략 상태를 변경하지 않고 은신처(`HIDEOUT`)로 복귀하여 HP를 최대치로 회복한다. 사용한 복구 프로그램은 반환하지 않으며, 재도전 시 적은 항상 초기 체력으로 생성된다.
- 중앙 서버(`CORE`) 공략 시 모든 시스템 공략 완료 안내와 결과 화면을 표시한다.

## 6. 유스케이스

### 6.1. 유스케이스 다이어그램

다음 도식은 액터(플레이어)와 시스템 경계(해커 RPG) 안의 유스케이스, 유스케이스 간 관계를 UML 유스케이스 다이어그램 표기로 나타낸다.

```mermaid
flowchart LR
    P["«actor»<br/>플레이어"]
    subgraph SYS["해커 RPG"]
        NEW([새 게임 시작])
        LOAD([불러오기])
        SAVE([저장])
        MOVE([지역 이동])
        ACT([전투 행동 선택])
        REST([은신처 정비])
        INV([인벤토리 조회])
        ATK([일반 공격])
        DEF([방어])
        AI([AI 에이전트 호출])
        REC([복구 프로그램 사용])
        CHK([접근 조건 확인])
        BATTLE([전투 시작])
        JUDGE([승패 판정])
        GROW([성장 및 지역 해금])
        VERIFY([저장 파일 검증])
    end
    P --- NEW & LOAD & SAVE & MOVE & ACT & REST & INV
    ATK -->|일반화| ACT
    DEF -->|일반화| ACT
    AI -->|일반화| ACT
    REC -->|일반화| ACT
    MOVE -.->|"«include»"| CHK
    ACT -.->|"«include»"| JUDGE
    LOAD -.->|"«include»"| VERIFY
    BATTLE -.->|"«extend» 미공략 지역"| MOVE
    GROW -.->|"«extend» 승리 시"| JUDGE
    REC -.->|"«extend» 조회 중 사용"| INV
```

- 타원은 유스케이스, "해커 RPG" 묶음은 시스템 경계, 실선은 액터와 유스케이스의 연결이다.
- "일반화" 화살표: 일반 공격·방어·AI 에이전트 호출·복구 프로그램 사용은 전투 행동 선택의 구체적인 종류이다.
- «include»: 기본 유스케이스를 수행할 때 항상 함께 수행된다.
- «extend»: 표시한 조건을 만족할 때만 기본 유스케이스에 덧붙는다.
- 복구 프로그램 사용은 전투 중에는 전투 행동으로, 전투 밖에서는 인벤토리 조회 중에 수행한다(FR-12).

### 6.2. 주요 시나리오

| ID | 유스케이스 | 사전조건 | 기본 흐름 | 예외 흐름 및 사후조건 |
|---|---|---|---|---|
| UC-01 | 시스템 공략 | 전투 밖 | 지도 선택 → 접근 검사 → 적 생성 → 전투 화면 | 잠금 상태이면 위치 유지; 승리 시 공략 상태 갱신 |
| UC-02 | 일반 공격 | 전투 진행, 연출 완료 | 공격 선택 → 피해 → 적 생존 시 반격 → 로그·상태 표시 | 적 사망 시 반격 생략; 연출 중 요청 거절 |
| UC-03 | 필살기 | 충전 3 | 호출 → 충전 초기화 → 강화 피해 → 승패 확인 | 충전 부족이면 턴 유지 |
| UC-04 | 복구 사용 | HP 부족, 수량 존재 | 사용 → 회복 → 수량 차감 → 전투 중이면 반격 | 최대 HP·수량 0이면 소비 없음 |
| UC-05 | 은신처 정비 | 은신처, 전투 밖 | 정비 선택 → 최대 HP까지 회복 → 상태 표시 | 전투 중 또는 다른 위치이면 거절 |
| UC-06 | 저장 | 전투 밖 | 저장 요청 → 데이터 수집 → 파일 쓰기 → 결과 안내 | 실패 시 오류 안내, 기존 저장 보호 |
| UC-07 | 불러오기 | 전투 밖 | 파일 읽기 → 전체 검증 → 상태 교체 → 화면 갱신 | 검증 실패 시 기존 플레이 유지 |

## 7. 클래스 구조 및 데이터 규격

### 7.1. 백엔드·도메인 클래스 다이어그램

```mermaid
classDiagram
    GameCharacter <|-- Hacker
    GameCharacter <|-- SecurityProgram
    BattleManager --> Hacker
    BattleManager --> SecurityProgram
    BattleManager --> Inventory
    BattleManager ..> BattleAction
    BattleManager ..> ActionResult
    GameManager --> GameState
    GameManager --> BattleManager
    GameManager --> Region
    GameManager ..> SaveManager
    GameState --> Hacker
    GameState --> Inventory
    GameState --> Region
    Region ..> SecurityProgram
    SaveManager ..> GameState
    Main ..> GameFrame
    GameFrame --> GameManager
    class GameCharacter {
        -String name
        -int healthPoint
        -int maxHealthPoint
        -int strength
        +attack(GameCharacter enemy) void
        +takeDamage(int amount) int
        +heal(int amount) int
        +isDead() boolean
    }
    class Hacker {
        -int level
        -long experience
        +gainExperience(int amount) int
        +getRequiredExperience() long
    }
    class SecurityProgram {
        -String typeId
        -int rewardExperience
    }
    class Inventory {
        -int recoveryCount
        +getRecoveryCount() int
        +canUseRecovery(GameCharacter target) boolean
        ~useRecovery(GameCharacter target) int
        ~addRecovery(int amount) int
    }
    class BattleManager {
        -int charge
        -int turn
        -boolean awaitingPresentation
        +performAction(BattleAction action) ActionResult
        +completePresentation(int completedTurn) boolean
    }
    class ActionResult {
        +boolean success
        +String message
        +Snapshot state
        +List~BattleEvent~ events
    }
    class GameManager {
        -GameState state
        -BattleManager battle
        -Region battleRegion
        +startNewGame() void
        +saveGame(Path path) OperationResult
        +loadGame(Path path) OperationResult
        +moveTo(Region target) OperationResult
        +performBattleAction(BattleAction action) ActionResult
        +completeBattlePresentation(int turn) OperationResult
        +getView() GameView
    }
    class GameState {
        -Hacker player
        -Inventory inventory
        -Region currentRegion
        -EnumSet~Region~ clearedRegions
        +isUnlocked(Region region) boolean
        +isCleared(Region region) boolean
    }
    class Region {
        <<enumeration>>
        HIDEOUT
        WEB
        FILE
        AUTH
        CORE
        +createEnemy() SecurityProgram
    }
    class SaveManager {
        ~save(Path path, GameState state)$ void
        ~load(Path path)$ GameState
    }
```

주요 멤버만 표시했다. `+`는 public, `-`는 private, `~`는 같은 패키지에서만 호출할 수 있는 멤버, `$`는 static이다. 실선 화살표(`-->`)는 필드로 가진 관계, 점선 화살표(`..>`)는 매개변수·반환값·생성으로만 쓰는 관계이다.

`Snapshot`과 `BattleEvent`는 `ActionResult` 내부의 변경 불가능한 중첩 클래스이다. GUI는 원본 캐릭터 참조 대신 이 데이터를 사용한다. `Inventory.useRecovery(GameCharacter)`·`addRecovery(int)`와 `SaveManager.save`·`load`는 같은 패키지의 게임 로직(`BattleManager`, `GameManager`)에서만 호출한다.

### 7.2. 전체 구현 클래스 구성 (20개 파일)

| 계층 | 클래스 | 역할 | 담당 |
|---|---|---|---|
| 진입점 | `Main` | Swing 이벤트 디스패치 스레드에서 `GameFrame` 실행 | 공동 |
| 프런트엔드 | `GameFrame` | 전체 GUI 창, `CardLayout` 화면 전환, `SwingWorker` 비동기 로드·저장 | A |
| 프런트엔드 | `HideoutPanel` | 은신처 배경 및 스테이터스 바(레벨·HP·경험치·공격력·복구 수량), 정비·탐험·인벤토리 버튼 | A |
| 프런트엔드 | `MapPanel` | 네트워크 지도 표시, 방향키/클릭 지역 선택, 해금 효과, 저장·불러오기·은신처 이동 | A |
| 프런트엔드 | `BattlePanel` | 전투 화면, 행동 버튼, 로그, `EventPresenter` 기반 이벤트별 연출 및 `Timer` 제어 | A |
| 프런트엔드 | `InventoryPanel` | `GlassPane` 오버레이 기반 인벤토리 목록·설명·사용·닫기 처리 | A |
| 프런트엔드 | `TerminalBar` | 하단 해커 터미널 안내 바(타자 효과, 커서, ONLINE 표시, 이진수 장식) | A |
| 프런트엔드 | `ImageManager` | `images/` `.png` 비동기 로드, 크기별 캐싱, 누락 시 대체 그래픽 생성 | A |
| 백엔드 | `GameManager` | GUI 단일 진입점(Facade), `GameView`·`OperationResult` 불변 DTO 반환 | B |
| 백엔드 | `BattleManager` | 턴 진행, AI 충전, 연출 대기 잠금(`awaitingPresentation`), 승패·보상 처리 | B |
| 백엔드 | `GameState` | 플레이어, 인벤토리, 현재 위치, `EnumSet<Region>` 공략·해금 상태 관리 | B |
| 백엔드 | `Region` | 지역 열거형 및 적 능력치·해금 조건 정의 | B |
| 백엔드 | `GameCharacter` | 기본 캐릭터 모델(`name`, `healthPoint`, `maxHealthPoint`, `strength`) | B(기반) |
| 백엔드 | `Hacker` | `GameCharacter` 상속, 레벨·경험치 및 레벨업 처리 | B |
| 백엔드 | `SecurityProgram` | `GameCharacter` 상속, 적 `typeId`·보상 경험치 | B |
| 백엔드 | `Inventory` | 복구 프로그램 수량 관리 및 사용 조건 검증 | B |
| 백엔드 | `BattleAction` | 전투 행동 열거형(`ATTACK`, `DEFEND`, `CALL_AI_AGENT`, `USE_RECOVERY`) | B |
| 백엔드 | `ActionResult` | 전투 결과(`Outcome`, `EventType`, `Snapshot`, `BattleEvent`) 불변 객체 | B |
| 백엔드 | `SaveManager` | `Properties` 직렬화·역직렬화, 사전 검증 및 `ATOMIC_MOVE` 원자적 저장 | B |
| 테스트 | `BackendTest` | 백엔드 자동 회귀 테스트 10종 실행기 | B |

### 7.3. 상태 데이터의 제약

| 데이터 | 형식 | 제약 |
|---|---|---|
| `name`, `typeId`, `regionId` | `String` | `null`·공백 금지; ID는 정의된 값 사용 |
| `healthPoint` | `int` | 0 이상, 최대 HP 이하 |
| `maxHealthPoint` | `int` | 양수 |
| `strength` | `int` | 0 이상 |
| `level` | `int` | 1 이상 |
| `experience` | `long` | 0 이상, 정상 상태에서 다음 레벨 기준 미만 |
| `recoveryCount` | `int` | 0 이상 |
| `charge` | `int` | 0~3 |
| `turn` | `int` | 성공한 플레이어 행동 수, 시작 0 |
| `unlockedRegions` | `Set<Region>` | `GameState.isUnlocked()` 기준으로 계산된 읽기 전용 집합 |
| `clearedRegions` | `Set<Region>` | 중복 없는 공략 완료 지역 집합 (`EnumSet<Region>`) |

화면의 전투 `Snapshot`에는 `playerHp`, `playerMaxHp`, `playerStrength`, `playerLevel`, `experience`, `requiredExperience`, `enemyHp`, `enemyMaxHp`, `charge`, `turn`, `recoveryCount`, `outcome`을 포함한다. 적 이름·종류 ID는 `Snapshot`에 넣지 않고 `getEnemyName()`·`getEnemyTypeId()`로 따로 제공한다(8.3).

### 7.4. GUI 클래스 구조 (A 담당, 구현 완료)

GUI 클래스는 백엔드의 `GameManager`가 공개한 메서드만 호출하고, 결과는 `GameView`·`ActionResult`의 읽기 전용 데이터로만 받는다.

```mermaid
classDiagram
    namespace Frontend_A {
        class GameFrame
        class HideoutPanel
        class MapPanel
        class BattlePanel
        class InventoryPanel
        class TerminalBar
        class ImageManager
        class EventPresenter
    }
    namespace Backend_B {
        class GameManager
        class ActionResult
    }
    GameFrame *-- HideoutPanel
    GameFrame *-- MapPanel
    GameFrame *-- BattlePanel
    GameFrame *-- TerminalBar
    GameFrame ..> InventoryPanel
    GameFrame ..> ImageManager
    GameFrame --> GameManager
    BattlePanel --> GameManager
    BattlePanel ..> ActionResult
    BattlePanel --> GameFrame
    MapPanel --> GameFrame
    HideoutPanel ..> GameFrame
    InventoryPanel ..> GameFrame
    HideoutPanel ..> ImageManager
    MapPanel ..> ImageManager
    BattlePanel --> ImageManager
    BattlePanel *-- EventPresenter
    class GameFrame {
        -GameManager game
        -CardLayout cards
        -TerminalBar terminal
        +startNewGame() void
        +explore() void
        +moveTo(Region region) void
        +restAtHideout() void
        +openInventory() void
        +closeOverlay() void
        +useRecoveryItem() void
        +finishBattle(ActionResult result, OperationResult completed) void
        +saveGame() void
        +loadGame() void
    }
    class HideoutPanel {
        +update(GameView view) void
    }
    class MapPanel {
        +update(GameView view) void
        +resetUnlockHistory() void
    }
    class BattlePanel {
        -Timer timer
        -boolean presenting
        -EnumMap~EventType, EventPresenter~ presenters
        +start() void
        +performBattleAction(BattleAction action) void
        +cancel() void
        +isPresenting() boolean
    }
    class EventPresenter {
        <<interface>>
        +show(BattleEvent event) void
    }
    class InventoryPanel {
        +InventoryPanel(GameFrame frame, GameView view, boolean usable)
    }
    class TerminalBar {
        +setText(String text) void
    }
    class ImageManager {
        -Map~String, BufferedImage~ originals
        -Map~String, ImageIcon~ scaled
        +original(String key) BufferedImage
        +get(String key, int width, int height) ImageIcon
        +getMissingFiles() List~String~
    }
```

주요 멤버만 표시했고 기호는 7.1과 같다. `EventPresenter`는 `BattlePanel` 안의 private 인터페이스이다. `HideoutPanel`·`MapPanel`·`BattlePanel`·`InventoryPanel`이 `GameFrame`을 가리키는 화살표는 버튼 입력을 `GameFrame`의 메서드(`moveTo`, `restAtHideout`, `finishBattle`, `useRecoveryItem` 등)로 넘기는 관계이다.

| 클래스 | 주요 메서드 | 호출하는 백엔드 API | 비고 |
|---|---|---|---|
| `GameFrame` | `startNewGame`, `explore`, `moveTo`, `restAtHideout`, `openInventory`, `closeOverlay`, `useRecoveryItem`, `finishBattle`, `saveGame`, `loadGame` | `startNewGame`, `loadGame`, `saveGame`, `moveTo`, `restAtHideout`, `useRecoveryItem`, `getView` | `CardLayout`으로 `LOADING`·`START`·`HIDEOUT`·`MAP`·`BATTLE`·`RESULT` 전환 |
| `HideoutPanel` | `update` | 없음 (`GameView` 수신) | 은신처 배경 위에 스테이터스 바 및 정비/탐험 버튼 배치 |
| `MapPanel` | `update`, `resetUnlockHistory` | `GameFrame.moveTo` 위임 | 방향키·마우스로 지역 선택 및 해금 상태 표시 |
| `BattlePanel` | `start`, `performBattleAction`, `play`, `finishPresentation`, `updateButtons`, `registerPresenters` | `performBattleAction`, `completeBattlePresentation`, `canAct`·`canCallAiAgent`·`canUseRecovery` | 8.2 절차를 `EventPresenter` 전략으로 구현 |
| `InventoryPanel` | 생성자 및 버튼 이벤트 | `GameFrame.useRecoveryItem` 위임 | `GlassPane` 오버레이로 표시, 바깥 클릭·Esc로 닫기 |
| `TerminalBar` | `setText` | 없음 | 하단 고정 터미널 스타일 안내 바 |
| `ImageManager` | `original`, `get`, `getMissingFiles` | 없음 | `SwingWorker` 백그라운드 로드, 누락 시 대체 표시(NFR-02) |

GUI 클래스는 `Hacker`·`SecurityProgram` 객체를 필드로 갖지 않는다. 버튼 활성화도 화면이 직접 계산하지 않고 `canAct()` 등 백엔드 조회 결과를 따른다.

은신처 [정비]와 인벤토리 [사용] 버튼의 활성화도 백엔드가 정한다. `GameManager.canRest()`와 `canUseRecoveryItem()`의 값을 `GameView`의 `canRest`, `canUseRecoveryItem`으로 실어 보내므로, 화면(`HideoutPanel.update`, `GameFrame.openInventory`)은 조건을 계산하지 않는다.

## 8. 프런트엔드·백엔드 인터페이스

### 8.1. 전투 인터페이스 (`BattleManager`)

| 메서드 | 입력 | 반환 및 처리 |
|---|---|---|
| `BattleManager(Hacker, SecurityProgram, Inventory)` | 살아 있는 해커·적, 플레이어 인벤토리 | 전투 생성; 충전·턴 0 |
| `performAction(BattleAction)` | `ATTACK`, `DEFEND`, `CALL_AI_AGENT`, `USE_RECOVERY` | `ActionResult`; 성공 시 행동과 반격·보상까지 처리 |
| `getSnapshot()` | 없음 | 현재 전투 상태의 읽기 전용 복사 |
| `canAct()` | 없음 | 행동 가능 여부 |
| `canCallAiAgent()` | 없음 | 행동 가능 및 충전 완료 여부 |
| `canUseRecovery()` | 없음 | 행동 가능 및 회복 조건 만족 여부 |
| `completePresentation(int completedTurn)` | 성공 결과의 `state.turn` | 일치하는 대기 연출을 완료하면 `true`, 그 외 `false` |

두 인자 `BattleManager(Hacker, SecurityProgram)`는 호환용으로 빈 인벤토리를 생성한다. 실제 게임은 세 인자 생성자에 같은 플레이어 인벤토리를 전달하여 전투마다 아이템이 초기화되지 않게 한다.

`ActionResult.success=false`이면 `events`는 비어 있고 `message`에 실패 이유를 전달한다. 상태 변화와 턴 소비는 없다. 성공 결과는 순서가 있는 `events`와 최종 `state`를 포함한다. 이벤트 종류는 `PLAYER_ATTACK`, `DEFEND`, `AI_AGENT`, `RECOVERY`, `ENEMY_ATTACK`, `VICTORY`, `DEFEAT`, `REWARD`이다.

### 8.2. 연출 연결 절차

1. 입력을 받은 화면이 행동 요청을 보낸다.
2. 백엔드는 조건 확인 후 상태를 변경하고 결과를 반환한다.
3. 화면은 실패면 안내만 표시하고, 성공이면 버튼 입력을 잠근다.
4. `events` 순서대로 이미지를 교체하고 각 이벤트의 `state`를 표시한다.
5. 마지막 이벤트 표시 후 최종 `state`를 반영한다.
6. 해당 전투 객체에 `completeBattlePresentation(result.state.turn)`을 호출한다.
7. 전투가 계속되면 조건에 맞춰 버튼을 활성화하고, 종료되면 결과 화면으로 전환한다.

현재 `BattleManager`는 요청을 단일 GUI 이벤트 흐름에서 순차 처리하는 것을 전제로 한다. GUI `Timer`를 사용하고 화면 스레드에서 대기용 `Thread.sleep()`을 호출하지 않는다.

### 8.3. 탐험 및 저장 인터페이스 (`GameManager`)

| `GameManager` 메서드 | 반환형 | 계약 |
|---|---|---|
| `startNewGame()` | `void` | 플레이 상태를 초기화; 진행 중 게임 교체는 UI 확인 이후 수행 |
| `getView()` | `GameView` | 플레이어·위치·지역 상태·수량과 버튼 활성화 값(`canRest`, `canUseRecoveryItem`)의 읽기 전용 복사 |
| `moveTo(Region target)` | `OperationResult` | 접근 검증 후 이동; 미공략 전투 지역이면 전투 시작 |
| `isInBattle()` | `boolean` | 진행 중인 전투가 있으면 `true` |
| `performBattleAction(BattleAction action)` | `ActionResult` | 현재 `BattleManager`에 위임 |
| `getBattleSnapshot()` | `Snapshot` | 진행 중인 전투의 현재 상태 |
| `getEnemyName()` | `String` | 현재 전투의 적 이름; 전투 밖이면 `""` |
| `getEnemyTypeId()` | `String` | 이미지 선택용 적 종류 ID; 전투 밖이면 `""` |
| `completeBattlePresentation(int turn)` | `OperationResult` | 연출 완료와 전투 종료 후 지역 갱신 연결; 승리 시 공략 처리 및 최초 보상 지급, 패배 시 은신처 복귀 |
| `canAct()` | `boolean` | 진행 중인 전투가 있고 연출 대기 중이 아니면 `true`, 전투 밖이면 `false` |
| `canCallAiAgent()` | `boolean` | `canAct()`가 `true`이고 충전이 3이면 `true` |
| `canUseRecovery()` | `boolean` | `canAct()`가 `true`이고 복구 프로그램을 쓸 수 있으면 `true` |
| `canRest()` | `boolean` | 전투 밖이고 은신처에 있고 체력이 최대보다 낮으면 `true`(`restAtHideout()`과 같은 조건) |
| `canUseRecoveryItem()` | `boolean` | 전투 밖이고 복구 프로그램을 쓸 수 있으면 `true`(`useRecoveryItem()`과 같은 조건) |
| `restAtHideout()` | `OperationResult` | 위치·전투 상태 확인 후 최대 체력까지 회복 |
| `useRecoveryItem()` | `OperationResult` | 전투 밖 회복; 전투 중은 `performBattleAction` 사용 |
| `saveGame(Path path)` | `OperationResult` | 전투 밖 상태 검증 후 `SaveManager.save` 수행 |
| `loadGame(Path path)` | `OperationResult` | 전투 밖 상태 검증 및 파일 전체 검증 후 상태 교체 |

`GameView`와 `OperationResult`는 `GameManager` 내부의 읽기 전용 중첩 클래스로 정의한다.

### 8.4. 인터페이스 설계 근거 및 디자인 패턴

| 결정 | 이유 | 다른 방법과 비교 |
|---|---|---|
| 전투 행동은 `performAction(BattleAction)` 하나로 받는다 | 행동 종류가 4가지로 고정되어 있어 enum으로 표현할 수 있다. 조건 검사와 턴 처리가 한 메서드에 모인다. | 행동마다 메서드를 두면 공통 상태 검사를 4번 반복해야 한다. |
| 결과는 순서가 있는 이벤트 목록을 담은 `ActionResult`로 돌려준다 | 버튼 한 번에 공격→반격, 공격→승리→보상처럼 여러 사건이 일어난다. 화면은 이 순서대로 보여 줘야 한다. | 최종 상태만 돌려주면 화면이 사건 순서를 재계산해야 해 GUI에 규칙이 스며든다. |
| 상태는 읽기 전용 `Snapshot`·`GameView`로만 건넨다 | GUI가 `Hacker`·`SecurityProgram` 객체를 갖지 않으므로 상태 변경 경로가 백엔드 하나뿐이다(NFR-04). | 캐릭터 객체를 그대로 넘기면 GUI에서 setter를 호출해 상태가 오염될 수 있다. |
| 실패는 예외가 아니라 `success=false`와 `message`로 알린다 | 충전 부족·수량 0·최대 체력은 정상적인 사용자 실패 상황이다. | 예외로 던지면 버튼마다 예외를 잡아야 하고 프로그램 오류와 구분하기 어렵다. |
| 연출이 끝나면 `completePresentation(turn)`을 호출한다 | 연출 중 다음 행동이 처리되지 않도록 백엔드도 막는다. `turn` 번호가 맞지 않는 알림은 무시한다(T-11). | 화면에서만 버튼을 잠그면 누락된 경로에서 중복 실행이 발생할 수 있다. |
| 버튼 활성화는 `can…` 조회로 정하고, 실행할 때 다시 검사한다 | 사용 조건 계산이 백엔드 한 곳에만 있어 화면과 규칙이 어긋나지 않는다. | GUI가 조건을 직접 판단하면 규칙 변경 시 양쪽을 수정해야 한다. |
| GUI는 `GameManager` 하나만 호출한다(Facade 패턴) | 두 개발자가 합의할 경계가 한 클래스로 줄어들어 독립 개발과 유지보수가 쉽다. | GUI가 여러 백엔드 클래스를 직접 호출하면 내부 구조 변경 시 GUI도 수정된다. |
| 저장은 전투 밖에서만, 임시 파일에 먼저 쓴 뒤 교체한다(9절) | 전투 중 상태를 저장할 필요가 없고, 쓰기 실패 시에도 기존 저장 파일이 보존된다. | 대상 파일에 바로 쓰면 실패 시 기존 저장까지 손실된다. |

#### 적용된 디자인 패턴

- **Facade 패턴 (`GameManager`)**: GUI가 `BattleManager`·`GameState`·`Inventory`·`SaveManager`의 세부 구현을 알지 못해도 단일 진입점으로 전체 게임 흐름을 제어한다.
- **Strategy 패턴 (`BattlePanel.EventPresenter`)**: `BattlePanel` 내부에 `EventPresenter` 인터페이스를 정의하고 `EnumMap<ActionResult.EventType, EventPresenter>`에 이벤트별 연출 객체를 등록해, 조건문 분기 없이 이벤트 타입에 맞는 연출을 실행한다.
- **Observer 패턴 (Swing `ActionListener` / `WindowListener`)**: 버튼과 창 이벤트는 Swing 리스너 등록 구조로 입력을 받는다. 화면 갱신은 옵저버 구조가 아니라, `GameFrame`이 화면을 보여 줄 때(`showCurrentLocation`, `finishBattle`) `HideoutPanel.update(GameView)`·`MapPanel.update(GameView)`를 직접 호출한다.

## 9. 저장 데이터 설계 (`SaveManager`)

전투 밖에서만 저장하며, `saves/save.properties` 경로에 UTF-8 `Properties` 형식으로 저장한다. GUI 객체·이미지·현재 적·연출 대기 상태는 저장하지 않는다.

| 키 | 값 예시 | 내용 |
|---|---|---|
| `saveVersion` | `1` | 저장 형식 버전 |
| `player.name` | `해커` | 이름 |
| `player.level` | `2` | 레벨 |
| `player.experience` | `20` | 현재 레벨의 잔여 경험치 |
| `player.hp` | `80` | 현재 HP |
| `player.maxHp` | `120` | 최대 HP |
| `player.strength` | `20` | 공격력 |
| `inventory.recoveryCount` | `2` | 보유 수량 |
| `world.currentRegionId` | `hideout` | 현재 위치 (소문자 ID로 저장, 대소문자 모두 읽기 가능) |
| `world.clearedRegionIds` | `web` | 공략 완료 지역 목록 |
| `world.unlockedRegionIds` | `hideout,web,file,auth` | 해금된 지역 목록(쉼표로 구분) |

- 저장 전 `decode`를 통해 직렬화 데이터의 유효성을 사전 검증한다.
- `Files.createTempFile`로 임시 파일에 기록한 뒤 `StandardCopyOption.ATOMIC_MOVE`, `REPLACE_EXISTING`으로 원자적 교체를 수행하며, 원자적 이동을 지원하지 않는 위치에서는 원본을 삭제하지 않고 `IOException`을 발생시킨다.
- 불러오기 시 필수 키 누락, 숫자 형식 오류, 정수 범위 초과, 알 수 없는 지역 ID, 중복 지역 ID 및 중복 저장 항목 키를 모두 검사하여 검증이 끝난 뒤에만 게임 상태를 교체한다.

## 10. 화면 및 이미지 명세

GUI는 **Java Swing (JDK 21 이상)**으로 구현되었다.

| 화면 | 표시 항목 | 사용자 입력 |
|---|---|---|
| 시작 화면 | `HACKER RPG` 제목, 새 게임, 불러오기, 종료 | 시작·복원·종료 |
| 은신처 화면 | 은신처 배경, 스테이터스 바(레벨·HP·경험치·공격력·복구 수량) | 정비·탐험 시작·인벤토리 |
| 지도 화면 | 네트워크 지도, 지역별 접근·잠금·공략 상태 | 지역 선택(클릭/방향키)·은신처·인벤토리·저장·불러오기·새 게임 |
| 전투 화면 | 해커·적 이미지, 양측 HP·충전·턴, 전투 로그 | 공격·방어·AI 에이전트·복구·인벤토리 |
| 인벤토리 창 | 복구 프로그램 수량과 효과 (`GlassPane` 오버레이) | 사용·닫기(버튼/Esc/바깥 클릭) |
| 결과 화면 | 승패, 경험치, 레벨업, 지역 해금, 클리어 여부 | 계속하기(지도/은신처 이동) |

- 배경은 검정·어두운 회색(`RGB 16, 19, 23`), 해커 및 UI 강조는 형광 연두색(`RGB 180, 255, 65`)으로 구성한다.

### 10.1. 화면 전환

```mermaid
stateDiagram-v2
    [*] --> 시작
    시작 --> 은신처: 새 게임 / 불러오기 성공(은신처)
    시작 --> 지도: 불러오기 성공(그 외 지역)
    은신처 --> 지도: 탐험 시작
    지도 --> 은신처: 은신처 선택
    지도 --> 전투: 미공략 지역 이동
    전투 --> 결과: 마지막 이벤트 연출 완료
    결과 --> 지도: 승리 (중앙 서버 포함)
    결과 --> 은신처: 패배
```

중앙 서버를 공략하면 별도의 클리어 화면 없이 결과 화면 제목을 "모든 시스템 공략 완료"로 표시하고, [지도에서 확인 / 저장] 버튼으로 지도에 돌아가 진행을 저장할 수 있다.

시작·은신처·지도·전투·결과 화면은 창 하나(`GameFrame`) 안에서 `CardLayout`으로 전환한다. 불러오기에 실패하면 화면을 바꾸지 않는다. 인벤토리는 은신처·지도·전투 화면 위에 `GlassPane` 반투명 막으로 띄우며, 닫기 버튼·Esc 키·바깥 클릭으로 닫는다.

### 10.2. 전투 버튼 활성화 조건

| 버튼 | 활성화 조건 | 비활성 시 표시 |
|---|---|---|
| 공격 | `canAct()` | 연출 중에는 모든 버튼 잠금 |
| 방어 | `canAct()` | 위와 같음 |
| AI 에이전트 | `canCallAiAgent()` | 상단 상태 줄에 `AI n/3` 표시 |
| 복구 | `canUseRecovery()` | 수량 0 또는 최대 HP 시 비활성 |

버튼이 비활성이어도 백엔드는 요청 조건을 다시 검증한다(2절). 실패 결과가 오면 상태를 바꾸지 않고 `message`만 로그에 표시한다.

### 10.3. 이벤트별 연출 (`BattlePanel`)

`ActionResult.events`를 앞에서부터 하나씩 표시한다. 한 이벤트마다 이미지 교체 → 로그 한 줄 추가 → 해당 이벤트의 `state`로 HP·충전 표시를 갱신하고, Swing `Timer`로 다음 이벤트로 넘어간다. HP는 글자와 막대로 함께 보여 준다. 로그 한 줄은 말하는 쪽을 접두사로 구분한다(`> ` 해커, `< ` 적, `# ` 시스템).

- `PLAYER_ATTACK`, `ENEMY_ATTACK`, `DEFEND`, `RECOVERY`: 600ms
- `AI_AGENT`: 1500ms
- `VICTORY`, `DEFEAT`, `REWARD`: 1000ms

| EventType | 해커 쪽 | 적 쪽 | 로그·수치 |
|---|---|---|---|
| `PLAYER_ATTACK` | `hacker.attack` 이미지 | `enemyKey.hit` 이미지 | `message`, `damage` |
| `DEFEND` | 육각형 방어막(가운데에서 퍼졌다 흐려짐) + 연두색 테두리 | 기본 이미지 | `message` |
| `AI_AGENT` | `hacker.ultimate` 이미지 | `enemyKey.hit` 이미지 | `message`, `damage` |
| `RECOVERY` | 기본 이미지 + 연두색 테두리 | 기본 이미지 | `recovered` |
| `ENEMY_ATTACK` | 붉은 번쩍임·좌우 흔들림 + 테두리 (방어 턴이면 연두색, 아니면 분홍색) | 기본 이미지 | `message`, `damage` |
| `VICTORY` | 기본 이미지 | `enemyKey.hit` 이미지 | `message` |
| `DEFEAT` | 기본 이미지 + 회색 테두리 | 기본 이미지 | `message` |
| `REWARD` | 변화 없음 | 변화 없음 | 경험치·레벨업 `message` |

제안서와 다른 점: 7.4의 피격 충격 효과와 디지털 파편, 3.4의 AI 분석 진행 표시는 구현하지 않았다. 방어는 연두색 테두리, 해커 주위의 육각형 방어막(제안서 3.3의 주변 방어막을 육각형 격자로 구현), 로그 문구("방어막 전개")로, 피격은 붉은 색조 번쩍임과 해커의 좌우 흔들림으로, AI 진행 상태는 상단의 `AI n/3` 글자로 나타낸다.

### 10.4. 이미지 리소스 목록

제안서 7절에서 각 그림에 붙인 용도를 따른다.

| 키 | 용도 | 현재 파일 |
|---|---|---|
| hacker.idle | 해커 기본 | 검은 후드, 하얀 가면의 해커-2.png |
| hacker.attack | 해커 공격 | 형광 코드 발사하는 가면 해커-4.png |
| hacker.ultimate | AI 에이전트 필살기(해커 칸을 460×520으로 확대) | 거대한 로봇과 복면 해커.png |
| firewall.idle | 방화벽 기본 | 방화벽_v2_현재.png |
| antivirus.idle | 백신 프로그램 기본 | 백신 프로그램_v1_현재.png |
| auth_guard.idle | 인증 관리자 기본 | 인증 관리자_v1_현재.png |
| core_guard.idle | 중앙 보안 시스템 기본 | 중앙 보안 시스템_v1_현재.png |
| map.bg | 지도 배경(가로 진행, 현재 버전 3) | 지도_v3_현재.png |
| hideout.bg | 은신처 배경(장면은 왼쪽 아래, 나머지는 UI 자리) | 은신처_v3_현재.png |

- 지도 그림에는 지역 이름과 잠금 표시가 그려져 있다. 접근·잠금·공략 상태는 그림 위에 버튼과 표시를 겹쳐 실제 상태대로 보여 준다.
- `미니멀 해커 RPG 인벤토리-6.png`는 화면 시안이다. 인벤토리 창은 이 배치를 참고해 Swing 부품으로 만들고, 그림 자체는 쓰지 않는다.
- `네온 그린 해커 게임 플로차트.png`는 제안서용 그림이고, 라임색 방화벽 골렘 그림 2장은 게임에 쓰지 않아 `images/archive/`로 옮겼다.
- 코드에서는 위 키로만 이미지를 찾고, 키와 파일 경로의 대응은 `ImageManager` 한 곳에 둔다. 파일 이름이 바뀌어도 이 한 곳만 고친다.
- 적의 피격 그림은 `{적 키}.hit`으로 등록할 수 있다. 등록하지 않은 적(현재 네 적 모두)은 `ImageManager`가 `.idle` 그림에 붉은 색조를 입혀 대신하고, `BattlePanel`이 이 그림과 평상시 그림을 120ms 간격으로 번갈아 보여 번쩍이게 한다.
- 전투 화면의 일반 적 칸은 460×400이고, 보스(`core_guard`)는 460×500으로 가장 크게 그린다. 이 크기를 쓰려고 창 최소 크기를 1040×760으로 정했다(`GameFrame`). 폭 1040은 은신처 화면의 스테이터스와 인벤토리가 겹치지 않는 최소 폭이다.
- 첫 방화벽 그림 2장(`핑크 방화벽의 거구 히어로.png`, `방화벽, 강타에 날아가다 (1).png`)은 제안서가 링크하므로 `images/`에 그대로 두고 게임에서는 쓰지 않는다.

### 10.5. GUI 설계 근거

- 연출을 Swing `Timer`로 하는 이유: Swing 이벤트 디스패치 스레드에서 `Thread.sleep()`으로 대기하면 화면이 멈추므로 타이머로 이벤트를 예약한다(NFR-03).
- 파일 입출력을 `SwingWorker`로 하는 이유: `saveGame`·`loadGame` 실행 중 UI가 멈추지 않도록 백그라운드 스레드에서 처리하고, 작업 중에는 `GlassPane`으로 입력을 차단한다(NFR-03).
- 연출 중 입력을 잠그는 이유: 백엔드도 `completePresentation` 전 요청을 거절하지만, 화면에서 먼저 잠가 불필요한 거절 로그를 방지한다(T-11).
- 이미지를 캐시하는 이유: 매 턴 반복되는 리소스를 `ImageManager` 초기화 시 한 번만 읽어 성능을 유지한다(NFR-02).

## 11. 비기능 요구사항

| ID | 요구사항 | 구현 및 확인 기준 |
|---|---|---|
| NFR-01 | 재사용성 | 체력·피해·회복은 `GameCharacter`에서 공유; 지역별 적은 `Region` 데이터로 구분 |
| NFR-02 | 처리 효율 | 입력 발생 시에만 턴 계산; `ImageManager` 캐싱으로 이미지 중복 로드 방지 |
| NFR-03 | UI 응답성 | 연출은 Swing `Timer`, 초기 이미지 로드 및 파일 저장·불러오기는 `SwingWorker` 사용 |
| NFR-04 | 상태 일관성 | 실제 상태는 백엔드에서만 변경; 화면은 `GameView`·`Snapshot` 읽기 전용 데이터 표시 |
| NFR-05 | 오류 내성 | 무효 행동은 상태 유지; `SaveManager`의 사전 검증 및 `ATOMIC_MOVE`로 기존 저장 보호 |
| NFR-06 | 유지보수성 | `swg_eng_rpg` 패키지 통일, 역할별 클래스 분리, 상수로 밸런스·연출 시간 관리 |
| NFR-07 | 실행 재현성 | `README.md`와 `run.bat`으로 JDK 21 기준 컴파일·UTF-8 실행 절차 제공 |

## 12. 인수 및 통합 테스트

### 12.1. 설계 검증 시나리오

| ID | 관련 요구사항 | 조건·입력 | 기대 결과 |
|---|---|---|---|
| T-01 | FR-01 | 새 게임 | 레벨 1, HP 100/100, 공격력 15, 경험치 0, 복구 3 |
| T-02 | FR-05 | 웹 서버 방화벽에 일반 공격 | 적 HP 80→65, 반격 후 해커 HP 100→90 |
| T-03 | FR-06 | 공격력 11인 적에게 방어 | 받은 피해 6, 다음 일반 행동에서는 피해 11 |
| T-04 | FR-07 | 시작 즉시 필살기 선택 | 실패, 턴·충전·HP 변화 없음 |
| T-05 | FR-07 | 일반 행동 3회 후 필살기 | 공격력 2배 피해, 충전 0 |
| T-06 | FR-08 | 적 HP 10에서 공격력 15로 공격 | 실제 피해 10, 반격 없음, 경험치 1회 지급 |
| T-07 | FR-09 | 레벨 1에서 경험치 350 획득 | 레벨 3, 잔여 50, 최대 HP 140, 공격력 25 |
| T-08 | FR-12 | HP 90에서 복구 | 실제 회복 10, 수량 -1; 전투 중이면 이후 반격 |
| T-09 | FR-12 | 최대 HP 또는 수량 0에서 복구 | 턴·수량·충전 유지 |
| T-10 | FR-11 | 인벤토리 조회 | 수량과 설명 표시, 턴 변화 없음 |
| T-11 | FR-15 | 연출 완료 전 두 번째 요청 | 거절, 중복 피해·소모 없음 |
| T-12 | FR-04 | 웹 서버 공략 | 파일·인증 서버 모두 접근 가능, 복구 +1 보상 |
| T-13 | FR-10 | 손상된 HP로 은신처 정비 | 최대 HP 회복, 아이템 수량 유지 |
| T-14 | FR-13·14 | 저장 후 재실행 및 불러오기 | 플레이어·수량·위치·진행도 동일 |
| T-15 | FR-14 | 파일 없음·손상·알 수 없는 버전 | 오류 안내, 기존 게임 상태 유지 |
| T-16 | FR-03·04 | 패배 후 같은 지역 재도전 | 지역 미공략 유지, 새 적의 HP는 초기값 |
| T-17 | 전투 통합 | 방화벽 예제 6턴 전투 | 승리 후 레벨 2, 경험치 20, HP 80/120, 공격력 20, 복구 3(최초 공략 보상 포함) |

### 12.2. 백엔드 자동 회귀 테스트 (`BackendTest.java`)

외부 테스트 라이브러리 없이 임시 디렉터리 기반으로 아래 10개 자동 테스트를 실행해 백엔드 규칙과 예외 처리를 검증한다.

1. `initialState`: 새 게임 초기 상태 검증
2. `invalidActions`: AI 에이전트 충전 부족 및 연출 대기 중 중복 입력 차단 검증
3. `firstClearReward`: 지역 최초 클리어 보상 지급 및 재클리어 시 중복 보상 방지 검증
4. `defeat`: 전투 패배 시 은신처 복귀·체력 회복 및 재도전 검증
5. `bothRoutes`: `WEB` → `FILE` → `AUTH` → `CORE` 및 `WEB` → `AUTH` → `FILE` → `CORE` 양쪽 분기 전체 공략 검증
6. `roundTrip`: 파일 저장 후 복원 및 새 게임 초기화 왕복 검증
7. `invalidSaves`: 손상·누락·변조된 저장 파일 로드 시 현재 상태 보호 검증
8. `saveGuards`: 전투 중 저장 차단 및 쓰기 실패 방어 검증
9. `regionIdCompatibility`: 기존 소문자·명세서 대문자 지역 ID 복원 및 대소문자 혼합 중복 지역 거절 검증
10. `duplicateSaveKeys`: 같은 키가 반복된 저장 파일 거절 및 현재 게임 상태 보존 검증

저장소 폴더에서 `test.bat`을 실행하면 전체 소스를 컴파일하고 위 10개 테스트를 실행한다. 실제 `saves/` 대신 테스트용 임시 폴더를 사용하고 검사 후 삭제한다.

## 13. 개발 및 협업 현황

| 단계 | 산출물 | 담당 | 상태 |
|---|---|---|---|
| 제안서 작성 | `proposal.md` | 공동 | 완료 |
| 작업 명세서 초안 | `SOW.md` v0.1 | 공동 | 완료 |
| 전투·성장·탐험·저장 | `GameManager`, `BattleManager`, `GameState`, `Region`, `SaveManager`, `BackendTest` | B | 구현 및 테스트 완료 |
| GUI 및 연출 | `GameFrame`, `HideoutPanel`, `MapPanel`, `BattlePanel`, `InventoryPanel`, `TerminalBar`, `ImageManager` | A | 구현 완료 |
| 통합·문서 최신화·발표 | `README.md`, `SOW.md` v1.0, 실행 데모 및 발표 자료 | 공동 | 완료 |

문서와 코드는 Git으로 변경 이력을 관리하고 GitHub 저장소에서 공유한다. `Main.java`와 `GameManager` 인터페이스는 공동 규약에 따라 일관성을 유지한다.

## 14. v1.0 최종 확정 내역

초안(v0.1)에서 검토 중이던 항목은 최종 구현을 기준으로 다음과 같이 확정·반영되었다.

1. **GUI 프레임워크 및 실행 환경**: Java Swing, Windows 11, JDK 21 이상(`run.bat` 및 UTF-8 옵션 기준)으로 확정.
2. **지도 및 적 구성**: `HIDEOUT` → `WEB` → `FILE` / `AUTH`(순서 무관) → `CORE` 구조와 4개 전투 지역 적 능력치(`Region.java`) 확정.
3. **진행 및 보상 규칙**: 최초 공략 시 복구 프로그램 +1개 지급, 재공략 시 전투 미발생, 패배 시 은신처 복귀 및 체력 전체 회복으로 확정.
4. **저장 규격**: 전투 외 상태에서만 `saves/save.properties`에 UTF-8 `Properties` 형식으로 저장하며 `ATOMIC_MOVE` 원자적 교체를 적용.
5. **GUI 연출 및 리소스**: `BattlePanel` 내 `DELAY_MS` 상수(기본 600ms, 필살기 1500ms, 승패·보상 1000ms) 및 `ImageManager`의 리소스 키 목록(10.4)과 누락 시 대체 처리 확정.