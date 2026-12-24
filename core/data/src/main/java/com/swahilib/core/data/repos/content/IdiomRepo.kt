package com.swahilib.core.data.repos.content

import android.util.Log
import com.swahilib.core.database.daos.content.IdiomDao
import com.swahilib.core.database.entities.content.IdiomEntity
import com.swahilib.core.network.api.KamusiApi
import com.swahilib.core.network.dtos.IdiomDto
import com.swahilib.core.network.mapper.MapDtoToEntity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class IdiomRepo @Inject constructor(
    private val idiomsDao: IdiomDao,
    private val api: KamusiApi,
) {
    suspend fun fetchRemoteData(): Result<Int> = withContext(Dispatchers.IO) {
        runCatching {
            val dtos = api.fetchJson<IdiomDto>(KamusiApi.Endpoint.IDIOMS)
                ?: error("Idiom download failed")
            val entities = dtos.map(MapDtoToEntity::mapToEntity)
            idiomsDao.insertKeepingLikes(entities)
            Log.d(TAG, "✅ ${entities.size} idioms seeded")
            entities.size
        }.onFailure { Log.e(TAG, "❌ fetchRemoteData failed: ${it.message}", it) }
    }

    suspend fun fetchLocalData(): List<IdiomEntity> = withContext(Dispatchers.IO) {
        idiomsDao.getAll()?.first() ?: emptyList()
    }

    suspend fun saveIdiom(idiom: IdiomEntity) = withContext(Dispatchers.IO) {
        idiomsDao.insert(idiom)
    }

    suspend fun updateIdiom(idiom: IdiomEntity) = withContext(Dispatchers.IO) {
        runCatching { idiomsDao.update(idiom) }
            .onFailure { Log.e(TAG, "updateIdiom: ${it.message}") }
    }

    fun getIdiomsByTitles(titles: List<String>): Flow<List<IdiomEntity>> =
        idiomsDao.getIdiomsByTitles(titles)

    /** Direct lookup by primary key, e.g. to resolve a history row back to its idiom. */
    suspend fun getIdiomByRid(rid: Int): IdiomEntity? = withContext(Dispatchers.IO) {
        idiomsDao.getByRid(rid)
    }

    suspend fun clearAllLikes() = withContext(Dispatchers.IO) {
        idiomsDao.clearAllLiked()
    }

    companion object { private const val TAG = "IdiomRepo" }
}
