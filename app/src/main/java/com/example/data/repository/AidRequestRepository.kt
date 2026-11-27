package com.example.data.repository

import android.net.Uri
import com.example.data.local.AidRequestDao
import com.example.data.local.AidRequestEntity
import com.example.data.local.PhotoStorageHelper
import com.example.domain.model.AidRequest
import com.example.domain.model.AidType
import com.example.domain.model.DiaperSize
import com.example.domain.model.RequestStatus
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.util.Calendar
import kotlin.random.Random

class AidRequestRepository(
    private val dao: AidRequestDao,
    private val photoStorageHelper: PhotoStorageHelper,
) {
    fun observeAllRequests(): Flow<List<AidRequest>> =
        dao.observeAllRequests().map { list -> list.map { it.toDomain() } }

    fun observeRequestById(id: Long): Flow<AidRequest?> =
        dao.observeRequestById(id).map { it?.toDomain() }

    suspend fun persistPickedPhoto(uri: Uri, prefix: String): Result<String> =
        photoStorageHelper.copyPickedImageToInternalStorage(uri, prefix)

    suspend fun deleteUnusedPhoto(path: String) {
        photoStorageHelper.deletePhotoIfExists(path)
    }

    suspend fun submitRequest(
        aidType: AidType,
        fullName: String,
        phone: String,
        address: String,
        weightKg: String,
        rgFrontPhotoPath: String,
        amputationTime: String,
        diaperSize: DiaperSize?,
        prescriptionPhotoPath: String,
        notes: String,
    ): Result<AidRequest> = runCatching {
        val now = System.currentTimeMillis()
        val year = Calendar.getInstance().get(Calendar.YEAR)
        val suffix = Random.nextInt(1000, 9999)
        val protocolCode = "AMC-$year-$suffix"

        val entity = AidRequestEntity(
            protocolCode = protocolCode,
            aidTypeName = aidType.name,
            fullName = fullName.trim(),
            phone = phone.trim(),
            address = address.trim(),
            weightKg = weightKg.trim(),
            rgFrontPhotoPath = rgFrontPhotoPath,
            amputationTime = amputationTime.trim(),
            diaperSizeCode = diaperSize?.code.orEmpty(),
            prescriptionPhotoPath = prescriptionPhotoPath,
            notes = notes.trim(),
            statusName = RequestStatus.RECEBIDO.name,
            createdAtMillis = now,
        )
        val insertedId = dao.insertRequest(entity)
        entity.copy(id = insertedId).toDomain()
    }

    suspend fun updateStatus(id: Long, newStatus: RequestStatus) {
        dao.updateStatus(id, newStatus.name)
    }

    suspend fun deleteRequest(id: Long) {
        val existing = dao.getRequestById(id)
        if (existing != null) {
            photoStorageHelper.deletePhotoIfExists(existing.rgFrontPhotoPath)
            photoStorageHelper.deletePhotoIfExists(existing.prescriptionPhotoPath)
        }
        dao.deleteRequestById(id)
    }
}
