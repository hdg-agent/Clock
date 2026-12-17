package com.hdg.clock.data.repository

import com.hdg.clock.data.local.WorldClockDao
import com.hdg.clock.data.local.WorldClockEntity
import com.hdg.clock.domain.WorldCity
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class WorldClockRepository @Inject constructor(
    private val worldClockDao: WorldClockDao,
) {
    fun observeWorldClocks(): Flow<List<WorldClockEntity>> = worldClockDao.observeAll()

    suspend fun addCity(city: WorldCity) {
        val nextOrder = worldClockDao.count()
        worldClockDao.insert(
            WorldClockEntity(
                zoneId = city.zoneId,
                cityName = city.cityName,
                sortOrder = nextOrder,
            ),
        )
    }

    suspend fun removeCity(zoneId: String) {
        worldClockDao.deleteByZoneId(zoneId)
    }
}
