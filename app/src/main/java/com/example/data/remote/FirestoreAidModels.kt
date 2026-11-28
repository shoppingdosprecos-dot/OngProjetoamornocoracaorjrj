package com.example.data.remote

import androidx.annotation.Keep
import com.example.domain.model.AidRequest
import com.example.domain.model.AidType
import com.example.domain.model.DiaperSize
import com.example.domain.model.RequestStatus
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties

@Keep
@IgnoreExtraProperties
data class FirestoreUserProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "",
    val email: String = "",
    val createdAt: Timestamp? = null,
    val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class FirestoreAidRequest(
    @DocumentId val id: String = "",
    val userId: String = "",
    val userEmail: String = "",
    val protocolCode: String = "",
    val aidType: String = "",
    val fullName: String = "",
    val phone: String = "",
    val address: String = "",
    val weightKg: String = "",
    val amputationTime: String = "",
    val diaperSizeCode: String = "",
    val attachedPhotoLabel: String = "",
    val documentPhotoBase64: String = "",
    val notes: String = "",
    val status: String = RequestStatus.RECEBIDO.name,
    val createdAt: Timestamp? = null,
    val updatedAt: Timestamp? = null,
) {
    fun toDomain(): AidRequest {
        val parsedType = AidType.fromNameSafe(aidType)
        val parsedStatus = RequestStatus.fromNameSafe(status)
        val parsedDiaper = DiaperSize.fromCodeSafe(diaperSizeCode)
        val timestampMillis = (createdAt ?: updatedAt)?.toDate()?.time ?: System.currentTimeMillis()
        val isRg = parsedType.requiresRgFrontPhoto || attachedPhotoLabel.contains("RG", ignoreCase = true)
        return AidRequest(
            id = id,
            userId = userId,
            userEmail = userEmail,
            protocolCode = protocolCode,
            aidType = parsedType,
            fullName = fullName,
            phone = phone,
            address = address,
            weightKg = weightKg,
            rgFrontPhotoBase64 = if (isRg) documentPhotoBase64 else "",
            amputationTime = amputationTime,
            diaperSize = parsedDiaper,
            prescriptionPhotoBase64 = if (!isRg) documentPhotoBase64 else "",
            notes = notes,
            status = parsedStatus,
            createdAtMillis = timestampMillis,
        )
    }
}
