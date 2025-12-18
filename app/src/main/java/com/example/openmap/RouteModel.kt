package com.example.openmap

import androidx.room.Entity
import androidx.room.PrimaryKey


@Entity(tableName = "routes")
data class RouteModel(
    @PrimaryKey(autoGenerate = true)
    val id: Int=0,
    val name: String, 
    val latitude: String,
    val longitude: String
)
