package com.example.data

import android.content.Context
import com.example.R
import com.example.license.JarvisLicenseTier
import com.example.license.ManagedLicenseUser
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.tasks.await

/**
 * Cloud sync and key-based memory/profile recovery repository using Firebase Firestore.
 * Supports UserProfile license & persona recovery, Family Identity Guard sync, Memories,
 * Managed Licenses, and Security Alert logs under zero-trust `/users/{userId}` paths.
 */
class JarvisCloudSyncRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun currentUid(): String? = auth.currentUser?.uid

    suspend fun fetchUserProfile(): Result<UserProfile?> {
        val uid = currentUid() ?: return Result.success(null)
        val path = "users/$uid"
        return try {
            val snap = db.collection("users").document(uid).get().await()
            val profile = if (snap.exists()) {
                snap.toObject(UserProfile::class.java)
            } else {
                null
            }
            Result.success(profile)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.GET, path)
            Result.failure(e)
        }
    }

    suspend fun syncLicenseAndPersona(
        addressName: String,
        wakeWord: String,
        licenseTier: JarvisLicenseTier,
        licenseKeyHash: String,
        butlerHumor: Double
    ): Result<Unit> {
        val uid = currentUid() ?: return Result.success(Unit)
        val docRef = db.collection("users").document(uid)
        return try {
            val snap = docRef.get().await()
            val safeName = auth.currentUser?.displayName?.trim()?.ifBlank { addressName } ?: addressName
            if (!snap.exists()) {
                val payload = mutableMapOf<String, Any>(
                    "userId" to uid,
                    "displayName" to safeName.take(100),
                    "preferredLanguage" to "AUTO",
                    "addressName" to addressName.trim().ifBlank { "Sir" }.take(60),
                    "wakeWord" to wakeWord.trim().ifBlank { "Jarvis" }.take(80),
                    "licenseTier" to licenseTier.name,
                    "licenseKeyHash" to licenseKeyHash.take(128),
                    "butlerHumor" to butlerHumor.coerceIn(0.0, 1.0),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                auth.currentUser?.email?.takeIf { it.isNotBlank() }?.let { payload["email"] = it.take(160) }
                docRef.set(payload).await()
            } else {
                val updatePayload = mutableMapOf<String, Any>(
                    "addressName" to addressName.trim().ifBlank { "Sir" }.take(60),
                    "wakeWord" to wakeWord.trim().ifBlank { "Jarvis" }.take(80),
                    "licenseTier" to licenseTier.name,
                    "licenseKeyHash" to licenseKeyHash.take(128),
                    "butlerHumor" to butlerHumor.coerceIn(0.0, 1.0),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                docRef.update(updatePayload).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docRef.path)
            Result.failure(e)
        }
    }

    suspend fun upsertFamilyIdentity(identity: FamilyIdentityEntity): Result<Unit> {
        val uid = currentUid() ?: return Result.success(Unit)
        val safeId = identity.id.replace(Regex("[^a-zA-Z0-9_-]"), "_").take(120)
        val docRef = db.collection("users").document(uid).collection("familyIdentities").document(safeId)
        return try {
            val existing = docRef.get().await()
            if (!existing.exists()) {
                docRef.set(
                    mapOf(
                        "userId" to uid,
                        "fullName" to identity.fullName.trim().take(100),
                        "age" to identity.age.coerceIn(0, 130),
                        "relationship" to identity.relationship.trim().take(60),
                        "callAs" to identity.callAs.trim().take(60),
                        "photoPath" to identity.photoPath.take(500),
                        "embeddingCsv" to identity.embeddingCsv.take(4000),
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                docRef.update(
                    mapOf(
                        "fullName" to identity.fullName.trim().take(100),
                        "age" to identity.age.coerceIn(0, 130),
                        "relationship" to identity.relationship.trim().take(60),
                        "callAs" to identity.callAs.trim().take(60),
                        "photoPath" to identity.photoPath.take(500),
                        "embeddingCsv" to identity.embeddingCsv.take(4000),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docRef.path)
            Result.failure(e)
        }
    }

    suspend fun fetchFamilyIdentities(): List<FamilyIdentityEntity> {
        val uid = currentUid() ?: return emptyList()
        val path = "users/$uid/familyIdentities"
        return try {
            val snap = db.collection("users").document(uid).collection("familyIdentities")
                .limit(60).get().await()
            snap.documents.mapNotNull { doc ->
                val obj = doc.toObject(CloudFamilyIdentity::class.java) ?: return@mapNotNull null
                FamilyIdentityEntity(
                    id = doc.id,
                    photoPath = obj.photoPath,
                    fullName = obj.fullName,
                    age = obj.age,
                    relationship = obj.relationship,
                    callAs = obj.callAs,
                    embeddingCsv = obj.embeddingCsv,
                    createdAtMillis = obj.createdAt?.toDate()?.time ?: System.currentTimeMillis()
                )
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.LIST, path)
            emptyList()
        }
    }

    suspend fun deleteFamilyIdentity(identityId: String): Result<Unit> {
        val uid = currentUid() ?: return Result.success(Unit)
        val safeId = identityId.replace(Regex("[^a-zA-Z0-9_-]"), "_").take(120)
        val docRef = db.collection("users").document(uid).collection("familyIdentities").document(safeId)
        return try {
            docRef.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docRef.path)
            Result.failure(e)
        }
    }

    suspend fun upsertMemory(memory: MemoryEntity): Result<Unit> {
        val uid = currentUid() ?: return Result.success(Unit)
        val safeId = memory.id.replace(Regex("[^a-zA-Z0-9_-]"), "_").take(120)
        val docRef = db.collection("users").document(uid).collection("memories").document(safeId)
        return try {
            val existing = docRef.get().await()
            if (!existing.exists()) {
                docRef.set(
                    mapOf(
                        "userId" to uid,
                        "title" to memory.title.trim().take(120),
                        "content" to memory.content.trim().take(1500),
                        "category" to memory.category.take(32),
                        "isHighPriority" to memory.isHighPriority,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                docRef.update(
                    mapOf(
                        "title" to memory.title.trim().take(120),
                        "content" to memory.content.trim().take(1500),
                        "category" to memory.category.take(32),
                        "isHighPriority" to memory.isHighPriority,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docRef.path)
            Result.failure(e)
        }
    }

    suspend fun fetchMemories(): List<MemoryEntity> {
        val uid = currentUid() ?: return emptyList()
        val path = "users/$uid/memories"
        return try {
            val snap = db.collection("users").document(uid).collection("memories")
                .orderBy("updatedAt", Query.Direction.DESCENDING)
                .limit(80).get().await()
            snap.documents.mapNotNull { doc ->
                val obj = doc.toObject(CloudMemory::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    ?: return@mapNotNull null
                MemoryEntity(
                    id = doc.id,
                    title = obj.title,
                    content = obj.content,
                    category = obj.category,
                    isHighPriority = obj.isHighPriority,
                    updatedAtMillis = obj.updatedAt?.toDate()?.time ?: System.currentTimeMillis()
                )
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.LIST, path)
            emptyList()
        }
    }

    suspend fun logSecurityAlert(alert: SecurityAlertEntity): Result<Unit> {
        val uid = currentUid() ?: return Result.success(Unit)
        val safeId = alert.id.replace(Regex("[^a-zA-Z0-9_-]"), "_").take(120)
        val docRef = db.collection("users").document(uid).collection("securityAlerts").document(safeId)
        return try {
            docRef.set(
                mapOf(
                    "userId" to uid,
                    "sourceType" to alert.sourceType.take(40),
                    "senderOrNumber" to alert.senderOrNumber.take(120),
                    "summary" to alert.summary.take(500),
                    "riskLevel" to alert.riskLevel.take(24),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docRef.path)
            Result.failure(e)
        }
    }

    suspend fun syncManagedLicense(record: ManagedLicenseUser): Result<Unit> {
        val uid = currentUid() ?: return Result.success(Unit)
        val safeId = record.id.replace(Regex("[^a-zA-Z0-9_-]"), "_").take(120)
        val docRef = db.collection("users").document(uid).collection("licenses").document(safeId)
        return try {
            val existing = docRef.get().await()
            if (!existing.exists()) {
                docRef.set(
                    mapOf(
                        "userId" to uid,
                        "displayName" to record.displayName.take(100),
                        "email" to record.email.take(160),
                        "tier" to record.tier.name,
                        "keyHash" to record.keyHash.take(128),
                        "keyHint" to record.keyHint.take(24),
                        "linkedPercent" to record.linkedPercent.coerceIn(0, 100),
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                docRef.update(
                    mapOf(
                        "displayName" to record.displayName.take(100),
                        "email" to record.email.take(160),
                        "tier" to record.tier.name,
                        "keyHash" to record.keyHash.take(128),
                        "keyHint" to record.keyHint.take(24),
                        "linkedPercent" to record.linkedPercent.coerceIn(0, 100),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docRef.path)
            Result.failure(e)
        }
    }
}
