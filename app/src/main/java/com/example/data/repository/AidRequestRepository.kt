package com.example.data.repository

import android.content.Context
import android.net.Uri
import com.example.R
import com.example.data.local.PhotoStorageHelper
import com.example.data.remote.FirestoreAidRequest
import com.example.data.remote.OperationType
import com.example.data.remote.handleFirestoreError
import com.example.domain.model.AidRequest
import com.example.domain.model.AidType
import com.example.domain.model.DiaperSize
import com.example.domain.model.RequestStatus
import com.google.firebase.Firebase
import com.google.firebase.Timestamp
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
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import java.util.Calendar
import kotlin.random.Random

class AidRequestRepository(
    private val db: FirebaseFirestore,
    private val photoStorageHelper: PhotoStorageHelper,
    private val auth: FirebaseAuth = Firebase.auth,
) {
    constructor(context: Context) : this(
        db = FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        ),
        photoStorageHelper = PhotoStorageHelper(context.applicationContext),
    )

    private fun requireUserId(): String =
        auth.currentUser?.uid?.takeIf { it.isNotBlank() }
            ?: throw IllegalStateException("É necessário entrar com uma conta Google antes de acessar o banco de dados.")

    suspend fun encodePickedPhotoToBase64(uri: Uri): Result<String> =
        photoStorageHelper.encodePickedImageToBase64(uri)

    suspend fun syncUserProfile(): Result<Unit> {
        val currentUser = auth.currentUser ?: return Result.failure(
            IllegalStateException("Usuário não autenticado.")
        )
        val uid = currentUser.uid
        val docPath = "users/$uid"
        return try {
            val docRef = db.collection(COLLECTION_USERS).document(uid)
            val snapshot = docRef.get().await()
            val displayName = currentUser.displayName?.takeIf { it.isNotBlank() } ?: "Usuário Amor no Coração"
            val email = currentUser.email.orEmpty()

            if (!snapshot.exists()) {
                val payload = buildMap<String, Any> {
                    put("userId", uid)
                    put("displayName", displayName.take(120))
                    if (email.isNotBlank()) put("email", email.take(200))
                    put("createdAt", FieldValue.serverTimestamp())
                    put("updatedAt", FieldValue.serverTimestamp())
                }
                docRef.set(payload).await()
            } else {
                val updates = buildMap<String, Any> {
                    put("displayName", displayName.take(120))
                    if (email.isNotBlank()) put("email", email.take(200))
                    put("updatedAt", FieldValue.serverTimestamp())
                }
                docRef.update(updates).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    fun observeMyRequests(userId: String): Flow<List<AidRequest>> {
        if (userId.isBlank()) return emptyFlow()
        val path = COLLECTION_AID_REQUESTS
        return flow {
            emitAll(
                db.collection(COLLECTION_AID_REQUESTS)
                    .whereEqualTo("userId", userId)
                    .snapshots()
                    .map { snapshot ->
                        snapshot.toObjects(
                            FirestoreAidRequest::class.java,
                            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE,
                        )
                            .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
                            .map { it.toDomain() }
                    }
                    .catch { error ->
                        val firestoreError = generateSequence(error) { it.cause }
                            .filterIsInstance<FirebaseFirestoreException>()
                            .firstOrNull()
                        if (firestoreError == null && error is CancellationException) throw error
                        val exceptionToLog = firestoreError ?: (error as? Exception)
                        if (exceptionToLog != null && auth.currentUser?.uid == userId) {
                            handleFirestoreError(exceptionToLog, OperationType.LIST, path)
                        }
                        throw error
                    }
            )
        }
    }

    fun observeAllRequestsForAdmin(adminUid: String): Flow<List<AidRequest>> {
        if (adminUid.isBlank()) return emptyFlow()
        val path = COLLECTION_AID_REQUESTS
        return flow {
            emitAll(
                db.collection(COLLECTION_AID_REQUESTS)
                    .snapshots()
                    .map { snapshot ->
                        snapshot.toObjects(
                            FirestoreAidRequest::class.java,
                            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE,
                        )
                            .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
                            .map { it.toDomain() }
                    }
                    .catch { error ->
                        val firestoreError = generateSequence(error) { it.cause }
                            .filterIsInstance<FirebaseFirestoreException>()
                            .firstOrNull()
                        if (firestoreError == null && error is CancellationException) throw error
                        val exceptionToLog = firestoreError ?: (error as? Exception)
                        if (exceptionToLog != null && auth.currentUser?.uid == adminUid) {
                            handleFirestoreError(exceptionToLog, OperationType.LIST, path)
                        }
                        throw error
                    }
            )
        }
    }

    fun observeRequestById(requestId: String): Flow<AidRequest?> {
        if (requestId.isBlank()) return flowOf(null)
        val path = "$COLLECTION_AID_REQUESTS/$requestId"
        return db.collection(COLLECTION_AID_REQUESTS)
            .document(requestId)
            .snapshots()
            .map { snapshot ->
                if (!snapshot.exists()) null
                else snapshot.toObject(
                    FirestoreAidRequest::class.java,
                    DocumentSnapshot.ServerTimestampBehavior.ESTIMATE,
                )?.toDomain()
            }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                val exceptionToLog = firestoreError ?: (error as? Exception)
                if (exceptionToLog != null && auth.currentUser != null) {
                    handleFirestoreError(exceptionToLog, OperationType.GET, path)
                }
                throw error
            }
    }

    suspend fun submitRequest(
        aidType: AidType,
        fullName: String,
        phone: String,
        address: String,
        weightKg: String,
        rgFrontPhotoBase64: String,
        amputationTime: String,
        diaperSize: DiaperSize?,
        prescriptionPhotoBase64: String,
        notes: String,
    ): Result<AidRequest> {
        var docPath = COLLECTION_AID_REQUESTS
        return try {
            val uid = requireUserId()
            val userEmail = auth.currentUser?.email.orEmpty().trim()
            val year = Calendar.getInstance().get(Calendar.YEAR)
            val suffix = Random.nextInt(1000, 9999)
            val protocolCode = "AMC-$year-$suffix"

            val trimmedName = fullName.trim().take(120)
            val trimmedPhone = phone.trim().take(30)
            val trimmedAddress = address.trim().take(300)
            val trimmedWeight = weightKg.trim().take(20)
            val trimmedAmputation = amputationTime.trim().take(80)
            val trimmedNotes = notes.trim().take(500)
            val photoBase64 = rgFrontPhotoBase64.ifBlank { prescriptionPhotoBase64 }
            val photoLabel = when {
                rgFrontPhotoBase64.isNotBlank() -> "Foto do RG (frente)"
                prescriptionPhotoBase64.isNotBlank() -> "Foto da receita atualizada"
                else -> ""
            }

            val docRef = db.collection(COLLECTION_AID_REQUESTS).document()
            docPath = docRef.path

            val rawPayload: Map<String, Any?> = mapOf(
                "userId" to uid,
                "userEmail" to userEmail.ifBlank { null },
                "protocolCode" to protocolCode,
                "aidType" to aidType.name,
                "fullName" to trimmedName,
                "phone" to trimmedPhone.ifBlank { null },
                "address" to trimmedAddress.ifBlank { null },
                "weightKg" to trimmedWeight.ifBlank { null },
                "amputationTime" to trimmedAmputation.ifBlank { null },
                "diaperSizeCode" to diaperSize?.code,
                "attachedPhotoLabel" to photoLabel.ifBlank { null },
                "documentPhotoBase64" to photoBase64.ifBlank { null },
                "notes" to trimmedNotes.ifBlank { null },
                "status" to RequestStatus.RECEBIDO.name,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp(),
            )
            @Suppress("UNCHECKED_CAST")
            val cleanPayload = rawPayload.filterValues { it != null } as Map<String, Any>

            docRef.set(cleanPayload).await()

            Result.success(
                AidRequest(
                    id = docRef.id,
                    userId = uid,
                    userEmail = userEmail,
                    protocolCode = protocolCode,
                    aidType = aidType,
                    fullName = trimmedName,
                    phone = trimmedPhone,
                    address = trimmedAddress,
                    weightKg = trimmedWeight,
                    rgFrontPhotoBase64 = rgFrontPhotoBase64,
                    amputationTime = trimmedAmputation,
                    diaperSize = diaperSize,
                    prescriptionPhotoBase64 = prescriptionPhotoBase64,
                    notes = trimmedNotes,
                    status = RequestStatus.RECEBIDO,
                    createdAtMillis = System.currentTimeMillis(),
                )
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun updateStatus(requestId: String, newStatus: RequestStatus): Result<Unit> {
        val docPath = "$COLLECTION_AID_REQUESTS/$requestId"
        return try {
            requireUserId()
            require(requestId.isNotBlank()) { "ID da solicitação inválido." }
            db.collection(COLLECTION_AID_REQUESTS)
                .document(requestId)
                .update(
                    mapOf(
                        "status" to newStatus.name,
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                )
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteRequest(requestId: String): Result<Unit> {
        val docPath = "$COLLECTION_AID_REQUESTS/$requestId"
        return try {
            requireUserId()
            require(requestId.isNotBlank()) { "ID da solicitação inválido." }
            db.collection(COLLECTION_AID_REQUESTS)
                .document(requestId)
                .delete()
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    companion object {
        const val COLLECTION_USERS = "users"
        const val COLLECTION_AID_REQUESTS = "aid_requests"
    }
}
