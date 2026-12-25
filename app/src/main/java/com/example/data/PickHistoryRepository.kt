package com.example.data

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext
import java.io.File

class PickHistoryRepository(private val dao: PickHistoryDao) {
    val allRecords: Flow<List<PickHistoryEntity>> = dao.observeAll()

    suspend fun insert(entity: PickHistoryEntity): Long = dao.insert(entity)

    suspend fun update(entity: PickHistoryEntity) = dao.update(entity)

    suspend fun delete(entity: PickHistoryEntity) {
        dao.deleteById(entity.id)
        deleteAvatarFile(entity.avatarPath)
    }

    suspend fun clearAll(currentRecords: List<PickHistoryEntity>) {
        dao.deleteAll()
        withContext(Dispatchers.IO) {
            currentRecords.forEach { deleteAvatarFile(it.avatarPath) }
        }
    }

    private fun deleteAvatarFile(path: String?) {
        if (path.isNullOrBlank()) return
        runCatching {
            val file = File(path)
            if (file.exists()) file.delete()
        }
    }
}
