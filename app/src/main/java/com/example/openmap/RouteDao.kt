package com.example.openmap

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query

@Dao
interface RouteDao {

    @Insert
    suspend fun insertRoute(route: RouteModel)

    @Query("SELECT * FROM routes")
    suspend fun getAllRoutes(): List<RouteModel>

    @Query("DELETE FROM routes")
    suspend fun deleteAllRoutes()

    @Query("DELETE FROM routes WHERE name = :routeId")
    suspend fun deleteRoute(routeId: String)
}
