package com.example.data

import android.content.Context
import com.example.R
import com.example.game.AvatarStyle
import com.example.game.BoardTheme
import com.example.game.ChestSlot
import com.example.game.ChestTier
import com.example.game.DailyMission
import com.example.game.PlayerProfile
import com.example.game.PuckSkin
import com.example.game.StrikerSkin
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.Source
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

class FirestoreProfileRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private val _serverClockOffsetMs = MutableStateFlow(0L)
    val serverClockOffsetMs: StateFlow<Long> = _serverClockOffsetMs.asStateFlow()

    fun currentServerNowMs(): Long = System.currentTimeMillis() + _serverClockOffsetMs.value

    private fun requireUserId(): String {
        return auth.currentUser?.uid
            ?: throw IllegalStateException("User must be signed in with Google before accessing Firestore.")
    }

    fun observeProfile(userId: String): Flow<PlayerProfile?> = flow {
        val uid = auth.currentUser?.uid
        if (uid.isNullOrBlank() || uid != userId) {
            throw IllegalStateException("Authenticated user mismatch for private profile observation.")
        }
        val path = "users/$userId"
        emitAll(
            db.collection("users").document(userId)
                .snapshots()
                .map { snapshot ->
                    if (!snapshot.exists()) null else snapshotToProfile(snapshot)
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == userId) {
                        handleFirestoreError(exceptionToLog, OperationType.GET, path)
                    }
                    throw error
                }
        )
    }

    suspend fun ensureProfileInitialized(userId: String, defaultDisplayName: String?): Result<Boolean> {
        val docPath = "users/$userId"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Signed-in user changed; refusing cross-user write." }
            val docRef = db.collection("users").document(userId)
            val existing = docRef.get().await()
            val isNew = if (!existing.exists()) {
                val initialName = cleanPlayerName(defaultDisplayName)
                val initial = PlayerProfile(playerName = initialName, coins = 1000)
                docRef.set(toCreateMap(uid, initial)).await()
                true
            } else {
                docRef.update("updatedAt", FieldValue.serverTimestamp()).await()
                false
            }
            try {
                val t0 = System.currentTimeMillis()
                val serverSnap = docRef.get(Source.SERVER).await()
                val t1 = System.currentTimeMillis()
                val serverMs = serverSnap.getTimestamp("updatedAt")?.toDate()?.time
                if (serverMs != null) {
                    val clientMid = t0 + (t1 - t0) / 2L
                    _serverClockOffsetMs.value = serverMs - clientMid
                }
            } catch (_: Exception) {
                // Keep previous offset if server round-trip failed
            }
            Result.success(isNew)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun updateProfile(
        userId: String,
        defaultDisplayName: String? = null,
        transform: (PlayerProfile) -> PlayerProfile
    ): Result<Unit> {
        val docPath = "users/$userId"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Signed-in user changed; refusing cross-user write." }
            val docRef = db.collection("users").document(userId)

            db.runTransaction { transaction ->
                val snapshot = transaction.get(docRef)
                if (!snapshot.exists()) {
                    val base = PlayerProfile(playerName = cleanPlayerName(defaultDisplayName))
                    val updated = sanitizeProfile(transform(base))
                    transaction.set(docRef, toCreateMap(uid, updated))
                } else {
                    val current = snapshotToProfile(snapshot)
                    val updated = sanitizeProfile(transform(current))
                    if (updated != current) {
                        transaction.update(docRef, toUpdateMap(updated))
                    }
                }
                null
            }.await()

            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    private fun cleanPlayerName(raw: String?): String {
        val cleaned = raw?.trim().orEmpty().take(20)
        return cleaned.ifEmpty { "Striker" }
    }

    private fun sanitizeProfile(p: PlayerProfile): PlayerProfile {
        val played = p.matchesPlayed.coerceAtLeast(0)
        val won = p.matchesWon.coerceIn(0, played)
        return p.copy(
            playerName = cleanPlayerName(p.playerName),
            coins = p.coins.coerceIn(0, 100_000_000),
            gems = p.gems.coerceIn(0, 10_000_000),
            trophies = p.trophies.coerceIn(0, 1_000_000),
            xp = p.xp.coerceIn(0, 100_000_000),
            matchesPlayed = played,
            matchesWon = won,
            currentWinStreak = p.currentWinStreak.coerceAtLeast(0),
            bestWinStreak = p.bestWinStreak.coerceAtLeast(0),
            totalPucksPocketed = p.totalPucksPocketed.coerceAtLeast(0),
            queensCovered = p.queensCovered.coerceAtLeast(0),
            unlockedStrikers = p.unlockedStrikers.ifEmpty { setOf(StrikerSkin.ROYAL_IVORY) },
            strikerLevels = p.strikerLevels.ifEmpty { mapOf(StrikerSkin.ROYAL_IVORY to 1) },
            unlockedPucks = p.unlockedPucks.ifEmpty { setOf(PuckSkin.TOURNAMENT_WOOD) },
            unlockedBoards = p.unlockedBoards.ifEmpty { setOf(BoardTheme.CLASSIC_BIRCH) },
            chestSlots = p.chestSlots.take(4),
            missions = p.missions.take(10),
            luckyShotsRemaining = p.luckyShotsRemaining.coerceIn(0, 1000),
            lastDailyBonusClaimDay = p.lastDailyBonusClaimDay.coerceAtLeast(0L),
            lastFreeLuckyShotDay = p.lastFreeLuckyShotDay.coerceAtLeast(0L),
            lastDailyMissionsDay = p.lastDailyMissionsDay.coerceAtLeast(0L)
        )
    }

    private fun toCreateMap(userId: String, profile: PlayerProfile): Map<String, Any> {
        val sanitized = sanitizeProfile(profile)
        return mapOf(
            "userId" to userId,
            "playerName" to sanitized.playerName,
            "avatar" to sanitized.avatar.name,
            "coins" to sanitized.coins.toLong(),
            "gems" to sanitized.gems.toLong(),
            "trophies" to sanitized.trophies.toLong(),
            "xp" to sanitized.xp.toLong(),
            "matchesPlayed" to sanitized.matchesPlayed.toLong(),
            "matchesWon" to sanitized.matchesWon.toLong(),
            "currentWinStreak" to sanitized.currentWinStreak.toLong(),
            "bestWinStreak" to sanitized.bestWinStreak.toLong(),
            "totalPucksPocketed" to sanitized.totalPucksPocketed.toLong(),
            "queensCovered" to sanitized.queensCovered.toLong(),
            "unlockedStrikers" to sanitized.unlockedStrikers.map { it.name },
            "strikerLevels" to sanitized.strikerLevels.entries.associate { it.key.name to it.value.toLong() },
            "unlockedPucks" to sanitized.unlockedPucks.map { it.name },
            "unlockedBoards" to sanitized.unlockedBoards.map { it.name },
            "equippedStriker" to sanitized.equippedStriker.name,
            "equippedPuckSkin" to sanitized.equippedPuckSkin.name,
            "equippedBoardTheme" to sanitized.equippedBoardTheme.name,
            "chestSlots" to sanitized.chestSlots.map { slot ->
                mapOf(
                    "slotIndex" to slot.slotIndex.toLong(),
                    "tier" to slot.tier.name,
                    "arenaTitle" to slot.arenaTitle.take(40)
                )
            },
            "missions" to sanitized.missions.map { mission ->
                mapOf(
                    "id" to mission.id,
                    "progress" to mission.progress.toLong(),
                    "claimed" to mission.claimed
                )
            },
            "luckyShotsRemaining" to sanitized.luckyShotsRemaining.toLong(),
            "lastDailyBonusClaimDay" to sanitized.lastDailyBonusClaimDay,
            "lastFreeLuckyShotDay" to sanitized.lastFreeLuckyShotDay,
            "lastDailyMissionsDay" to sanitized.lastDailyMissionsDay,
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp()
        )
    }

    private fun toUpdateMap(profile: PlayerProfile): Map<String, Any> {
        val sanitized = sanitizeProfile(profile)
        return mapOf(
            "playerName" to sanitized.playerName,
            "avatar" to sanitized.avatar.name,
            "coins" to sanitized.coins.toLong(),
            "gems" to sanitized.gems.toLong(),
            "trophies" to sanitized.trophies.toLong(),
            "xp" to sanitized.xp.toLong(),
            "matchesPlayed" to sanitized.matchesPlayed.toLong(),
            "matchesWon" to sanitized.matchesWon.toLong(),
            "currentWinStreak" to sanitized.currentWinStreak.toLong(),
            "bestWinStreak" to sanitized.bestWinStreak.toLong(),
            "totalPucksPocketed" to sanitized.totalPucksPocketed.toLong(),
            "queensCovered" to sanitized.queensCovered.toLong(),
            "unlockedStrikers" to sanitized.unlockedStrikers.map { it.name },
            "strikerLevels" to sanitized.strikerLevels.entries.associate { it.key.name to it.value.toLong() },
            "unlockedPucks" to sanitized.unlockedPucks.map { it.name },
            "unlockedBoards" to sanitized.unlockedBoards.map { it.name },
            "equippedStriker" to sanitized.equippedStriker.name,
            "equippedPuckSkin" to sanitized.equippedPuckSkin.name,
            "equippedBoardTheme" to sanitized.equippedBoardTheme.name,
            "chestSlots" to sanitized.chestSlots.map { slot ->
                mapOf(
                    "slotIndex" to slot.slotIndex.toLong(),
                    "tier" to slot.tier.name,
                    "arenaTitle" to slot.arenaTitle.take(40)
                )
            },
            "missions" to sanitized.missions.map { mission ->
                mapOf(
                    "id" to mission.id,
                    "progress" to mission.progress.toLong(),
                    "claimed" to mission.claimed
                )
            },
            "luckyShotsRemaining" to sanitized.luckyShotsRemaining.toLong(),
            "lastDailyBonusClaimDay" to sanitized.lastDailyBonusClaimDay,
            "lastFreeLuckyShotDay" to sanitized.lastFreeLuckyShotDay,
            "lastDailyMissionsDay" to sanitized.lastDailyMissionsDay,
            "updatedAt" to FieldValue.serverTimestamp()
        )
    }

    private fun snapshotToProfile(snapshot: DocumentSnapshot): PlayerProfile {
        val data = snapshot.data ?: return PlayerProfile()
        // Touch ESTIMATE behavior for any timestamp read parity
        snapshot.getTimestamp("updatedAt", DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)

        val playerName = cleanPlayerName(data["playerName"] as? String)
        val avatar = safeEnum<AvatarStyle>(data["avatar"] as? String, AvatarStyle.CROWN)

        val unlockedStrikers = decodeEnumSet(
            data["unlockedStrikers"] as? List<*>,
            StrikerSkin.ROYAL_IVORY
        )
        val strikerLevels = decodeStrikerLevels(data["strikerLevels"] as? Map<*, *>)
        val unlockedPucks = decodeEnumSet(
            data["unlockedPucks"] as? List<*>,
            PuckSkin.TOURNAMENT_WOOD
        )
        val unlockedBoards = decodeEnumSet(
            data["unlockedBoards"] as? List<*>,
            BoardTheme.CLASSIC_BIRCH
        )

        val equippedStriker = safeEnum(data["equippedStriker"] as? String, StrikerSkin.ROYAL_IVORY)
        val equippedPuck = safeEnum(data["equippedPuckSkin"] as? String, PuckSkin.TOURNAMENT_WOOD)
        val equippedBoard = safeEnum(data["equippedBoardTheme"] as? String, BoardTheme.CLASSIC_BIRCH)

        val chests = decodeChests(data["chestSlots"] as? List<*>)
        val missions = decodeMissions(data["missions"] as? List<*>)

        return PlayerProfile(
            playerName = playerName,
            avatar = avatar,
            coins = (data["coins"] as? Number)?.toInt()?.coerceAtLeast(0) ?: 1000,
            gems = (data["gems"] as? Number)?.toInt()?.coerceAtLeast(0) ?: 35,
            trophies = (data["trophies"] as? Number)?.toInt()?.coerceAtLeast(0) ?: 0,
            xp = (data["xp"] as? Number)?.toInt()?.coerceAtLeast(0) ?: 0,
            matchesPlayed = (data["matchesPlayed"] as? Number)?.toInt()?.coerceAtLeast(0) ?: 0,
            matchesWon = (data["matchesWon"] as? Number)?.toInt()?.coerceAtLeast(0) ?: 0,
            currentWinStreak = (data["currentWinStreak"] as? Number)?.toInt()?.coerceAtLeast(0) ?: 0,
            bestWinStreak = (data["bestWinStreak"] as? Number)?.toInt()?.coerceAtLeast(0) ?: 0,
            totalPucksPocketed = (data["totalPucksPocketed"] as? Number)?.toInt()?.coerceAtLeast(0) ?: 0,
            queensCovered = (data["queensCovered"] as? Number)?.toInt()?.coerceAtLeast(0) ?: 0,
            unlockedStrikers = unlockedStrikers,
            strikerLevels = strikerLevels,
            unlockedPucks = unlockedPucks,
            unlockedBoards = unlockedBoards,
            equippedStriker = equippedStriker,
            equippedPuckSkin = equippedPuck,
            equippedBoardTheme = equippedBoard,
            chestSlots = chests,
            missions = missions,
            luckyShotsRemaining = (data["luckyShotsRemaining"] as? Number)?.toInt()?.coerceAtLeast(0) ?: 1,
            lastDailyBonusClaimDay = (data["lastDailyBonusClaimDay"] as? Number)?.toLong()?.coerceAtLeast(0L) ?: 0L,
            lastFreeLuckyShotDay = (data["lastFreeLuckyShotDay"] as? Number)?.toLong()?.coerceAtLeast(0L) ?: 0L,
            lastDailyMissionsDay = (data["lastDailyMissionsDay"] as? Number)?.toLong()?.coerceAtLeast(0L) ?: 0L
        )
    }

    private inline fun <reified T : Enum<T>> safeEnum(raw: String?, default: T): T {
        if (raw.isNullOrBlank()) return default
        return enumValues<T>().firstOrNull { it.name == raw } ?: default
    }

    private inline fun <reified T : Enum<T>> decodeEnumSet(raw: List<*>?, default: T): Set<T> {
        if (raw.isNullOrEmpty()) return setOf(default)
        val parsed = raw.mapNotNull { item ->
            val name = item as? String ?: return@mapNotNull null
            enumValues<T>().firstOrNull { it.name == name }
        }.toSet()
        return parsed.ifEmpty { setOf(default) }
    }

    private fun decodeStrikerLevels(raw: Map<*, *>?): Map<StrikerSkin, Int> {
        val result = mutableMapOf(StrikerSkin.ROYAL_IVORY to 1)
        raw?.forEach { (key, value) ->
            val skinName = key as? String ?: return@forEach
            val skin = StrikerSkin.entries.firstOrNull { it.name == skinName } ?: return@forEach
            val lvl = (value as? Number)?.toInt()?.coerceIn(1, 5) ?: 1
            result[skin] = lvl
        }
        return result
    }

    private fun decodeChests(raw: List<*>?): List<ChestSlot> {
        if (raw.isNullOrEmpty()) return emptyList()
        return raw.take(4).mapNotNull { item ->
            val map = item as? Map<*, *> ?: return@mapNotNull null
            val idx = (map["slotIndex"] as? Number)?.toInt() ?: return@mapNotNull null
            val tierName = map["tier"] as? String ?: return@mapNotNull null
            val tier = ChestTier.entries.firstOrNull { it.name == tierName } ?: return@mapNotNull null
            val arenaTitle = (map["arenaTitle"] as? String).orEmpty().ifBlank { "Arena" }
            ChestSlot(slotIndex = idx, tier = tier, arenaTitle = arenaTitle)
        }
    }

    private fun decodeMissions(raw: List<*>?): List<DailyMission> {
        val defaults = PlayerProfile.defaultMissions()
        if (raw.isNullOrEmpty()) return defaults
        val savedById = raw.mapNotNull { item ->
            val map = item as? Map<*, *> ?: return@mapNotNull null
            val id = map["id"] as? String ?: return@mapNotNull null
            val progress = (map["progress"] as? Number)?.toInt()?.coerceAtLeast(0) ?: 0
            val claimed = map["claimed"] as? Boolean ?: false
            id to (progress to claimed)
        }.toMap()
        return defaults.map { m ->
            val saved = savedById[m.id]
            if (saved != null) {
                m.copy(progress = saved.first.coerceAtMost(m.target), claimed = saved.second)
            } else m
        }
    }
}
