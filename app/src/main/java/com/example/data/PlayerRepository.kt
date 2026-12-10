package com.example.data

import android.content.Context
import com.example.R
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

class PlayerRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireUserId(): String {
        return auth.currentUser?.uid
            ?: throw IllegalStateException("Harus login dengan Google terlebih dahulu.")
    }

    fun observeProfile(userId: String): Flow<PlayerProfile?> = flow {
        val uid = requireUserId()
        check(uid == userId) { "User berubah." }
        val docRef = db.collection("users").document(uid)
        emitAll(
            docRef.snapshots()
                .map { snapshot ->
                    if (snapshot.exists()) {
                        snapshot.toObject(
                            PlayerProfile::class.java,
                            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                        )
                    } else {
                        null
                    }
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(exceptionToLog, OperationType.GET, docRef.path)
                    }
                    throw error
                }
        )
    }

    suspend fun ensureProfileExists(userId: String, rawDisplayName: String?): Result<Unit> {
        val docPath = "users/$userId"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "User berubah." }
            val docRef = db.collection("users").document(uid)
            val existing = docRef.get().await()
            if (!existing.exists()) {
                val safeName = rawDisplayName?.trim()?.take(50).takeIf { !it.isNullOrEmpty() } ?: "Komandan"
                val payload = mapOf(
                    "userId" to uid,
                    "displayName" to safeName,
                    "diamonds" to 0L,
                    "highestUnlockedLevel" to 1L,
                    "completedLevels" to emptyList<String>(),
                    "unlockedSkins" to listOf("default"),
                    "equippedSkin" to "default",
                    "ownedGiatBoss" to false,
                    "ownedZombieKai" to false,
                    "claimedMisi1" to false,
                    "hasChampionAward" to false,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                docRef.set(payload).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun completeLevel(
        profile: PlayerProfile,
        levelNumber: Int
    ): Result<LevelRewardSummary> {
        val uid = auth.currentUser?.uid
            ?: return Result.failure(IllegalStateException("Harus login dengan Google."))
        val docRef = db.collection("users").document(uid)
        return try {
            val levelKey = levelNumber.toString()
            val alreadyCompleted = profile.completedLevels.contains(levelKey)
            val addedDiamonds = when (levelNumber) {
                3 -> if (!alreadyCompleted) 590L else 120L
                7 -> if (!alreadyCompleted) 990L else 200L
                8 -> if (!alreadyCompleted) 500L else 150L
                else -> if (!alreadyCompleted) 50L else 25L
            }
            val newDiamonds = (profile.diamonds + addedDiamonds).coerceAtMost(10_000_000L)
            val nextLevel = when (levelNumber) {
                in 1..6 -> maxOf(profile.highestUnlockedLevel, (levelNumber + 1).toLong())
                7 -> maxOf(profile.highestUnlockedLevel, 8L)
                else -> profile.highestUnlockedLevel
            }.coerceIn(1L, 8L)

            val updatedCompleted = (profile.completedLevels + levelKey).distinct().take(10)
            val newSkins = profile.unlockedSkins.toMutableList()
            when (levelNumber) {
                4 -> {
                    if (!newSkins.contains(ArmySkin.RAJA_SICKBEAR.id)) newSkins.add(ArmySkin.RAJA_SICKBEAR.id)
                    if (!newSkins.contains(ArmySkin.PEMANAH.id)) newSkins.add(ArmySkin.PEMANAH.id)
                }
                5 -> {
                    if (!newSkins.contains(ArmySkin.SPERTON.id)) newSkins.add(ArmySkin.SPERTON.id)
                }
            }
            val boundedSkins = newSkins.distinct().take(10)
            val awardEarned = profile.hasChampionAward || (levelNumber == 8)

            docRef.update(
                mapOf(
                    "diamonds" to newDiamonds,
                    "highestUnlockedLevel" to nextLevel,
                    "completedLevels" to updatedCompleted,
                    "unlockedSkins" to boundedSkins,
                    "hasChampionAward" to awardEarned,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()

            Result.success(
                LevelRewardSummary(
                    diamondsEarned = addedDiamonds,
                    unlockedSkins = boundedSkins.filterNot { profile.unlockedSkins.contains(it) },
                    unlockedShopGiatAndKai = (levelNumber == 5 && !alreadyCompleted),
                    unlockedMisi1InShop = (levelNumber == 7 && !alreadyCompleted),
                    earnedChampionAward = (levelNumber == 8 && !profile.hasChampionAward)
                )
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docRef.path)
            Result.failure(e)
        }
    }

    suspend fun purchaseGiatBoss(profile: PlayerProfile, price: Long): Result<Unit> {
        val uid = auth.currentUser?.uid
            ?: return Result.failure(IllegalStateException("Harus login."))
        val docRef = db.collection("users").document(uid)
        return try {
            require(!profile.ownedGiatBoss) { "Giat Bos sudah dimiliki." }
            require(profile.diamonds >= price) { "Diamond tidak cukup." }
            docRef.update(
                mapOf(
                    "diamonds" to (profile.diamonds - price),
                    "ownedGiatBoss" to true,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docRef.path)
            Result.failure(e)
        }
    }

    suspend fun purchaseZombieKai(profile: PlayerProfile, price: Long): Result<Unit> {
        val uid = auth.currentUser?.uid
            ?: return Result.failure(IllegalStateException("Harus login."))
        val docRef = db.collection("users").document(uid)
        return try {
            require(!profile.ownedZombieKai) { "Zombie Kai sudah dimiliki." }
            require(profile.diamonds >= price) { "Diamond tidak cukup." }
            docRef.update(
                mapOf(
                    "diamonds" to (profile.diamonds - price),
                    "ownedZombieKai" to true,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docRef.path)
            Result.failure(e)
        }
    }

    suspend fun claimMisi1Free(profile: PlayerProfile): Result<Unit> {
        val uid = auth.currentUser?.uid
            ?: return Result.failure(IllegalStateException("Harus login."))
        val docRef = db.collection("users").document(uid)
        return try {
            docRef.update(
                mapOf(
                    "claimedMisi1" to true,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docRef.path)
            Result.failure(e)
        }
    }

    suspend fun equipSkin(profile: PlayerProfile, skinId: String): Result<Unit> {
        val uid = auth.currentUser?.uid
            ?: return Result.failure(IllegalStateException("Harus login."))
        val docRef = db.collection("users").document(uid)
        return try {
            require(profile.unlockedSkins.contains(skinId)) { "Skin belum terbuka." }
            docRef.update(
                mapOf(
                    "equippedSkin" to skinId.take(32),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docRef.path)
            Result.failure(e)
        }
    }
}

data class LevelRewardSummary(
    val diamondsEarned: Long,
    val unlockedSkins: List<String>,
    val unlockedShopGiatAndKai: Boolean,
    val unlockedMisi1InShop: Boolean,
    val earnedChampionAward: Boolean
)
