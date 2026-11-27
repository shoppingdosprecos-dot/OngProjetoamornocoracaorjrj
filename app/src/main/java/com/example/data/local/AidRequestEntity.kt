package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.example.domain.model.AidRequest
import com.example.domain.model.AidType
import com.example.domain.model.DiaperSize
import com.example.domain.model.RequestStatus

@Entity(tableName = "aid_requests")
data class AidRequestEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val protocolCode: String,
    val aidTypeName: String,
    val fullName: String,
    val phone: String,
    val address: String,
    val weightKg: String,
    val rgFrontPhotoPath: String,
    val amputationTime: String,
    val diaperSizeCode: String,
    val prescriptionPhotoPath: String,
    val notes: String,
    val statusName: String,
    val createdAtMillis: Long,
) {
    fun toDomain(): AidRequest = AidRequest(
        id = id,
        protocolCode = protocolCode,
        aidType = AidType.fromNameSafe(aidTypeName),
        fullName = fullName,
        phone = phone,
        address = address,
        weightKg = weightKg,
        rgFrontPhotoPath = rgFrontPhotoPath,
        amputationTime = amputationTime,
        diaperSize = DiaperSize.fromCodeSafe(diaperSizeCode),
        prescriptionPhotoPath = prescriptionPhotoPath,
        notes = notes,
        status = RequestStatus.fromNameSafe(statusName),
        createdAtMillis = createdAtMillis,
    )
}
