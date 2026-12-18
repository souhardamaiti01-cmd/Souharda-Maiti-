package com.example.game

import androidx.compose.runtime.Immutable

enum class GameMode {
    DISC_POOL,
    CLASSIC_CARROM,
    FREESTYLE,
    LUCKY_SHOT
}

enum class OpponentType {
    VS_AI,
    PASS_AND_PLAY
}

enum class BotDifficulty {
    CASUAL,
    CLUB_PRO,
    MASTER
}

enum class BoardTheme(
    val title: String,
    val subtitle: String,
    val unlockCost: Int,
    val frameDarkHex: Long,
    val frameMidHex: Long,
    val frameLightHex: Long,
    val surfaceLightHex: Long,
    val surfaceMidHex: Long,
    val surfaceShadowHex: Long,
    val inkPrimaryHex: Long,
    val inkAccentHex: Long,
    val brassHex: Long
) {
    CLASSIC_BIRCH(
        title = "Birch Classic",
        subtitle = "Warm Rosewood & Maple",
        unlockCost = 0,
        frameDarkHex = 0xFF2A140B,
        frameMidHex = 0xFF4A2514,
        frameLightHex = 0xFF6E3920,
        surfaceLightHex = 0xFFF5E0BF,
        surfaceMidHex = 0xFFEAD0A8,
        surfaceShadowHex = 0xFFD8B88A,
        inkPrimaryHex = 0xFF241914,
        inkAccentHex = 0xFFB82B37,
        brassHex = 0xFFD3A042
    ),
    MUMBAI_TEAK(
        title = "Mumbai Teak",
        subtitle = "Spiced Teak & Crimson",
        unlockCost = 400,
        frameDarkHex = 0xFF2E120A,
        frameMidHex = 0xFF5A2313,
        frameLightHex = 0xFF833820,
        surfaceLightHex = 0xFFF3D5AC,
        surfaceMidHex = 0xFFE4BF8D,
        surfaceShadowHex = 0xFFCCA06A,
        inkPrimaryHex = 0xFF2D140E,
        inkAccentHex = 0xFFD62839,
        brassHex = 0xFFE6B34A
    ),
    LONDON_EMERALD(
        title = "London Felt",
        subtitle = "Clubhouse Emerald & Walnut",
        unlockCost = 1200,
        frameDarkHex = 0xFF1A120D,
        frameMidHex = 0xFF38261C,
        frameLightHex = 0xFF553A2B,
        surfaceLightHex = 0xFF2C7257,
        surfaceMidHex = 0xFF225C46,
        surfaceShadowHex = 0xFF184534,
        inkPrimaryHex = 0xFFE7D8B9,
        inkAccentHex = 0xFFF2C14E,
        brassHex = 0xFFE9C46A
    ),
    PARIS_MIDNIGHT(
        title = "Paris Noir",
        subtitle = "Midnight Slate & Gold",
        unlockCost = 2500,
        frameDarkHex = 0xFF0E1018,
        frameMidHex = 0xFF1E2233,
        frameLightHex = 0xFF313852,
        surfaceLightHex = 0xFF293045,
        surfaceMidHex = 0xFF1F2536,
        surfaceShadowHex = 0xFF161B29,
        inkPrimaryHex = 0xFFE6C87D,
        inkAccentHex = 0xFF70D6FF,
        brassHex = 0xFFF6D57E
    ),
    TOKYO_NEON(
        title = "Tokyo Cyber",
        subtitle = "Obsidian Carbon & Cyan",
        unlockCost = 5000,
        frameDarkHex = 0xFF090D16,
        frameMidHex = 0xFF141C2E,
        frameLightHex = 0xFF22304D,
        surfaceLightHex = 0xFF182235,
        surfaceMidHex = 0xFF121A29,
        surfaceShadowHex = 0xFF0B111C,
        inkPrimaryHex = 0xFF4CE0D2,
        inkAccentHex = 0xFFFF4D8D,
        brassHex = 0xFF4CE0D2
    ),
    DUBAI_MARBLE(
        title = "Dubai Royal",
        subtitle = "Ivory Marble & Rose Gold",
        unlockCost = 8500,
        frameDarkHex = 0xFF2B1918,
        frameMidHex = 0xFF4C2D2B,
        frameLightHex = 0xFF754743,
        surfaceLightHex = 0xFFFAF3EB,
        surfaceMidHex = 0xFFF0E4D7,
        surfaceShadowHex = 0xFFDCCBB8,
        inkPrimaryHex = 0xFF3B2420,
        inkAccentHex = 0xFFC77D63,
        brassHex = 0xFFE3A689
    )
}

enum class PuckSkin(
    val title: String,
    val unlockCost: Int,
    val p1LightHex: Long,
    val p1BaseHex: Long,
    val p1RingHex: Long,
    val p2LightHex: Long,
    val p2BaseHex: Long,
    val p2RingHex: Long
) {
    TOURNAMENT_WOOD(
        title = "Tournament Wood",
        unlockCost = 0,
        p1LightHex = 0xFFFFFFFF,
        p1BaseHex = 0xFFFFF6E3,
        p1RingHex = 0xFFD7BE94,
        p2LightHex = 0xFF48403C,
        p2BaseHex = 0xFF26211F,
        p2RingHex = 0xFF564B46
    ),
    SAPPHIRE_RUBY(
        title = "Sapphire & Amber",
        unlockCost = 600,
        p1LightHex = 0xFFFFF0C2,
        p1BaseHex = 0xFFF4B942,
        p1RingHex = 0xFFB87D14,
        p2LightHex = 0xFF6EC1FF,
        p2BaseHex = 0xFF1D62B8,
        p2RingHex = 0xFF0E3973
    ),
    NEON_DISCS(
        title = "Cyber Glow",
        unlockCost = 1800,
        p1LightHex = 0xFFB8FFF6,
        p1BaseHex = 0xFF2AE8D3,
        p1RingHex = 0xFF0E9686,
        p2LightHex = 0xFFFFB8D9,
        p2BaseHex = 0xFFE83E8C,
        p2RingHex = 0xFF9C1655
    ),
    IMPERIAL_JADE(
        title = "Imperial Jade",
        unlockCost = 3500,
        p1LightHex = 0xFFFFFAEB,
        p1BaseHex = 0xFFF2E2BA,
        p1RingHex = 0xFFC2A35B,
        p2LightHex = 0xFF7CF2B9,
        p2BaseHex = 0xFF198754,
        p2RingHex = 0xFF0B4F30
    )
}

enum class StrikerSkin(
    val title: String,
    val rarity: String,
    val unlockCost: Int,
    val baseForce: Int,
    val baseAim: Int,
    val baseTime: Int,
    val primaryHex: Long,
    val ringHex: Long,
    val glowHex: Long
) {
    ROYAL_IVORY(
        title = "Classic Ivory",
        rarity = "Common",
        unlockCost = 0,
        baseForce = 4,
        baseAim = 4,
        baseTime = 5,
        primaryHex = 0xFFFFE59E,
        ringHex = 0xFFD99B26,
        glowHex = 0xFFFFF2C2
    ),
    EMERALD_JADE(
        title = "Viper Jade",
        rarity = "Rare",
        unlockCost = 500,
        baseForce = 6,
        baseAim = 5,
        baseTime = 5,
        primaryHex = 0xFF53E0B0,
        ringHex = 0xFF1A8F6A,
        glowHex = 0xFFA4F8D9
    ),
    CRIMSON_EMBER(
        title = "Blaze Ember",
        rarity = "Rare",
        unlockCost = 1100,
        baseForce = 7,
        baseAim = 6,
        baseTime = 5,
        primaryHex = 0xFFFF7A59,
        ringHex = 0xFFC22D1D,
        glowHex = 0xFFFFB5A3
    ),
    COBALT_STRIKE(
        title = "Cobalt Bolt",
        rarity = "Epic",
        unlockCost = 2400,
        baseForce = 7,
        baseAim = 8,
        baseTime = 6,
        primaryHex = 0xFF66B2FF,
        ringHex = 0xFF175EC2,
        glowHex = 0xFFB8DCFF
    ),
    PHOENIX_CROWN(
        title = "Phoenix Gold",
        rarity = "Epic",
        unlockCost = 4500,
        baseForce = 8,
        baseAim = 8,
        baseTime = 7,
        primaryHex = 0xFFFFD166,
        ringHex = 0xFFD63346,
        glowHex = 0xFFFFE8A3
    ),
    GALAXY_PRISM(
        title = "Galaxy Prism",
        rarity = "Legendary",
        unlockCost = 8000,
        baseForce = 9,
        baseAim = 9,
        baseTime = 9,
        primaryHex = 0xFFCA8BFF,
        ringHex = 0xFF5E17EB,
        glowHex = 0xFFE9CCFF
    );

    fun effectiveForce(level: Int): Int = (baseForce + (level - 1)).coerceAtMost(10)
    fun effectiveAim(level: Int): Int = (baseAim + (level - 1)).coerceAtMost(10)
    fun effectiveTime(level: Int): Int = (baseTime + ((level - 1) / 2)).coerceAtMost(10)
    fun upgradeCost(currentLevel: Int): Int = 250 * currentLevel * currentLevel
}

enum class ArenaTier(
    val id: String,
    val title: String,
    val city: String,
    val entryFee: Int,
    val prizePool: Int,
    val trophyReward: Int,
    val requiredTrophies: Int,
    val botDifficulty: BotDifficulty,
    val boardTheme: BoardTheme,
    val botName: String
) {
    KOLKATA_CLUB(
        id = "kolkata",
        title = "Heritage Club",
        city = "Kolkata",
        entryFee = 50,
        prizePool = 100,
        trophyReward = 15,
        requiredTrophies = 0,
        botDifficulty = BotDifficulty.CASUAL,
        boardTheme = BoardTheme.CLASSIC_BIRCH,
        botName = "Aarav_99"
    ),
    MUMBAI_LOUNGE(
        id = "mumbai",
        title = "Marine Lounge",
        city = "Mumbai",
        entryFee = 250,
        prizePool = 500,
        trophyReward = 25,
        requiredTrophies = 30,
        botDifficulty = BotDifficulty.CASUAL,
        boardTheme = BoardTheme.MUMBAI_TEAK,
        botName = "RohanPro"
    ),
    LONDON_PARLOUR(
        id = "london",
        title = "Mayfair Parlour",
        city = "London",
        entryFee = 1000,
        prizePool = 2000,
        trophyReward = 40,
        requiredTrophies = 90,
        botDifficulty = BotDifficulty.CLUB_PRO,
        boardTheme = BoardTheme.LONDON_EMERALD,
        botName = "Arthur_UK"
    ),
    PARIS_GRAND(
        id = "paris",
        title = "Champs Grand",
        city = "Paris",
        entryFee = 2500,
        prizePool = 5000,
        trophyReward = 60,
        requiredTrophies = 180,
        botDifficulty = BotDifficulty.CLUB_PRO,
        boardTheme = BoardTheme.PARIS_MIDNIGHT,
        botName = "Camille77"
    ),
    TOKYO_NEON(
        id = "tokyo",
        title = "Shibuya Cyber",
        city = "Tokyo",
        entryFee = 5000,
        prizePool = 10000,
        trophyReward = 85,
        requiredTrophies = 320,
        botDifficulty = BotDifficulty.MASTER,
        boardTheme = BoardTheme.TOKYO_NEON,
        botName = "KenjiMaster"
    ),
    DUBAI_ROYAL(
        id = "dubai",
        title = "Burj Royale",
        city = "Dubai",
        entryFee = 10000,
        prizePool = 20000,
        trophyReward = 120,
        requiredTrophies = 500,
        botDifficulty = BotDifficulty.MASTER,
        boardTheme = BoardTheme.DUBAI_MARBLE,
        botName = "SultanAce"
    )
}

enum class ChestTier(
    val title: String,
    val minCoins: Int,
    val maxCoins: Int,
    val gems: Int,
    val accentHex: Long
) {
    SILVER("Silver Chest", 180, 320, 4, 0xFFB0C4DE),
    GOLD("Gold Chest", 480, 820, 10, 0xFFE7B64C),
    CROWN("Royal Chest", 1100, 1800, 22, 0xFFD93044)
}

@Immutable
data class ChestSlot(
    val slotIndex: Int,
    val tier: ChestTier,
    val arenaTitle: String
)

@Immutable
data class ChestRewardResult(
    val tier: ChestTier,
    val coinsEarned: Int,
    val gemsEarned: Int,
    val bonusStrikerTip: String
)

enum class LeagueRank(
    val title: String,
    val minTrophies: Int,
    val badgeHex: Long
) {
    BRONZE("Bronze Striker", 0, 0xFFCD7F32),
    SILVER("Silver Hustler", 60, 0xFFC0C0C0),
    GOLD("Gold Champion", 150, 0xFFFFD700),
    DIAMOND("Diamond Ace", 320, 0xFF64DFDF),
    GRANDMASTER("Grandmaster", 550, 0xFFFF4D6D);

    companion object {
        fun forTrophies(trophies: Int): LeagueRank =
            entries.lastOrNull { trophies >= it.minTrophies } ?: BRONZE
    }
}

enum class AvatarStyle(val label: String, val bgHex: Long, val ringHex: Long, val code: String) {
    CROWN("King", 0xFF4A2514, 0xFFE7B64C, "KR"),
    TIGER("Tiger", 0xFF5A1E1E, 0xFFFF7A59, "TG"),
    ACE("Ace", 0xFF1A3A32, 0xFF53E0B0, "AC"),
    STAR("Nova", 0xFF28204A, 0xFFCA8BFF, "NV")
}

@Immutable
data class DailyMission(
    val id: String,
    val title: String,
    val target: Int,
    val progress: Int,
    val rewardCoins: Int,
    val rewardGems: Int,
    val claimed: Boolean
) {
    val isComplete: Boolean get() = progress >= target
}

@Immutable
data class PlayerProfile(
    val playerName: String = "Striker",
    val avatar: AvatarStyle = AvatarStyle.CROWN,
    val coins: Int = 1000,
    val gems: Int = 35,
    val trophies: Int = 0,
    val xp: Int = 0,
    val matchesPlayed: Int = 0,
    val matchesWon: Int = 0,
    val currentWinStreak: Int = 0,
    val bestWinStreak: Int = 0,
    val totalPucksPocketed: Int = 0,
    val queensCovered: Int = 0,
    val unlockedStrikers: Set<StrikerSkin> = setOf(StrikerSkin.ROYAL_IVORY),
    val strikerLevels: Map<StrikerSkin, Int> = mapOf(StrikerSkin.ROYAL_IVORY to 1),
    val unlockedPucks: Set<PuckSkin> = setOf(PuckSkin.TOURNAMENT_WOOD),
    val unlockedBoards: Set<BoardTheme> = setOf(BoardTheme.CLASSIC_BIRCH),
    val equippedStriker: StrikerSkin = StrikerSkin.ROYAL_IVORY,
    val equippedPuckSkin: PuckSkin = PuckSkin.TOURNAMENT_WOOD,
    val equippedBoardTheme: BoardTheme = BoardTheme.CLASSIC_BIRCH,
    val chestSlots: List<ChestSlot> = emptyList(),
    val missions: List<DailyMission> = defaultMissions(),
    val luckyShotsRemaining: Int = 1,
    val lastDailyBonusClaimDay: Long = 0L,
    val lastFreeLuckyShotDay: Long = 0L,
    val lastDailyMissionsDay: Long = 0L
) {
    val level: Int get() = 1 + (xp / 120)
    val league: LeagueRank get() = LeagueRank.forTrophies(trophies)

    companion object {
        fun defaultMissions(): List<DailyMission> = listOf(
            DailyMission("puck_hunter", "Pocket 12 Pucks", target = 12, progress = 0, rewardCoins = 300, rewardGems = 5, claimed = false),
            DailyMission("arena_winner", "Win 2 Arena Matches", target = 2, progress = 0, rewardCoins = 500, rewardGems = 8, claimed = false),
            DailyMission("queen_master", "Cover the Red Queen", target = 1, progress = 0, rewardCoins = 450, rewardGems = 10, claimed = false),
            DailyMission("freestyle_pro", "Play a Freestyle Match", target = 1, progress = 0, rewardCoins = 250, rewardGems = 4, claimed = false)
        )
    }
}

enum class PuckType {
    WHITE,
    BLACK,
    QUEEN,
    STRIKER
}

enum class PlayerTurn {
    PLAYER_ONE,
    PLAYER_TWO
}

enum class TurnPhase {
    AIMING,
    SHOOTING,
    AI_THINKING,
    MATCH_OVER
}

enum class QueenState {
    ON_BOARD,
    PENDING_COVER_P1,
    PENDING_COVER_P2,
    COVERED_P1,
    COVERED_P2
}

@Immutable
data class Vec2(
    val x: Float,
    val y: Float
) {
    operator fun plus(other: Vec2) = Vec2(x + other.x, y + other.y)
    operator fun minus(other: Vec2) = Vec2(x - other.x, y - other.y)
    operator fun times(scalar: Float) = Vec2(x * scalar, y * scalar)
    operator fun div(scalar: Float) = Vec2(x / scalar, y / scalar)

    fun dot(other: Vec2): Float = x * other.x + y * other.y
    fun lengthSq(): Float = x * x + y * y
    fun length(): Float = kotlin.math.sqrt(lengthSq())
    fun normalized(): Vec2 {
        val len = length()
        return if (len > 1e-6f) Vec2(x / len, y / len) else Vec2(0f, 0f)
    }
}

@Immutable
data class Puck(
    val id: Int,
    val type: PuckType,
    val x: Float,
    val y: Float,
    val vx: Float = 0f,
    val vy: Float = 0f,
    val radius: Float,
    val mass: Float,
    val isPocketed: Boolean = false
)

@Immutable
data class PocketAnim(
    val id: Int,
    val type: PuckType,
    val x: Float,
    val y: Float,
    val targetPocket: Vec2,
    val progress: Float
)

@Immutable
data class PocketParticle(
    val x: Float,
    val y: Float,
    val vx: Float,
    val vy: Float,
    val colorHex: Long,
    val life: Float
)

@Immutable
data class MatchSettings(
    val soundEnabled: Boolean = true,
    val hapticsEnabled: Boolean = true,
    val aimGuideEnabled: Boolean = true
)

@Immutable
data class CarromGameState(
    val mode: GameMode = GameMode.CLASSIC_CARROM,
    val opponentType: OpponentType = OpponentType.VS_AI,
    val difficulty: BotDifficulty = BotDifficulty.CLUB_PRO,
    val arena: ArenaTier? = ArenaTier.KOLKATA_CLUB,
    val boardTheme: BoardTheme = BoardTheme.CLASSIC_BIRCH,
    val puckSkin: PuckSkin = PuckSkin.TOURNAMENT_WOOD,
    val strikerSkin: StrikerSkin = StrikerSkin.ROYAL_IVORY,
    val strikerLevel: Int = 1,
    val pucks: List<Puck> = emptyList(),
    val striker: Puck = CarromBoardConfig.createDefaultStriker(PlayerTurn.PLAYER_ONE),
    val pocketAnims: List<PocketAnim> = emptyList(),
    val particles: List<PocketParticle> = emptyList(),
    val currentTurn: PlayerTurn = PlayerTurn.PLAYER_ONE,
    val turnPhase: TurnPhase = TurnPhase.AIMING,
    val queenState: QueenState = QueenState.ON_BOARD,
    val p1Score: Int = 0,
    val p2Score: Int = 0,
    val p1PocketedCount: Int = 0,
    val p2PocketedCount: Int = 0,
    val strikerSliderX: Float = 0.5f,
    val canPlaceStriker: Boolean = true,
    val aimPullVector: Vec2? = null,
    val bannerMessage: String? = null,
    val p1Reaction: String? = null,
    val p2Reaction: String? = null,
    val turnTimeRemaining: Float = 20f,
    val turnTimeMax: Float = 20f,
    val winner: PlayerTurn? = null,
    val winReason: String = "",
    val coinsReward: Int = 0,
    val prizeDoubled: Boolean = false,
    val trophyDelta: Int = 0,
    val chestAwarded: ChestTier? = null,
    val luckyTargetCenter: Vec2 = Vec2(0.5f, 0.34f),
    val luckyPrizeCoins: Int = 0,
    val luckyPrizeGems: Int = 0,
    val turnNumber: Int = 1,
    val pocketedThisTurn: List<PuckType> = emptyList()
)

object CarromBoardConfig {
    const val PUCK_RADIUS = 0.0285f
    const val STRIKER_RADIUS = 0.0365f
    const val PUCK_MASS = 1.0f
    const val STRIKER_MASS = 2.4f

    const val POCKET_OFFSET = 0.056f
    const val POCKET_RADIUS = 0.044f

    const val BASELINE_MIN_X = 0.185f
    const val BASELINE_MAX_X = 0.815f
    const val P1_BASELINE_Y = 0.835f
    const val P2_BASELINE_Y = 0.165f

    const val MAX_PULL_DISTANCE = 0.22f
    const val MIN_SHOT_PULL = 0.022f
    const val BASE_SHOT_SPEED = 2.45f

    val POCKETS: List<Vec2> = listOf(
        Vec2(POCKET_OFFSET, POCKET_OFFSET),
        Vec2(1f - POCKET_OFFSET, POCKET_OFFSET),
        Vec2(POCKET_OFFSET, 1f - POCKET_OFFSET),
        Vec2(1f - POCKET_OFFSET, 1f - POCKET_OFFSET)
    )

    fun baselineYFor(turn: PlayerTurn): Float =
        if (turn == PlayerTurn.PLAYER_ONE) P1_BASELINE_Y else P2_BASELINE_Y

    fun createDefaultStriker(turn: PlayerTurn, x: Float = 0.5f): Puck = Puck(
        id = 100,
        type = PuckType.STRIKER,
        x = x.coerceIn(BASELINE_MIN_X, BASELINE_MAX_X),
        y = baselineYFor(turn),
        radius = STRIKER_RADIUS,
        mass = STRIKER_MASS
    )

    fun maxSpeedForForce(force: Int): Float =
        BASE_SHOT_SPEED * (0.86f + force.coerceIn(1, 10) * 0.032f)

    fun turnSecondsForTimeStat(timeStat: Int): Float =
        14f + timeStat.coerceIn(1, 10) * 1.3f

    fun aimLengthFactorForStat(aimStat: Int): Float =
        0.55f + aimStat.coerceIn(1, 10) * 0.09f
}
