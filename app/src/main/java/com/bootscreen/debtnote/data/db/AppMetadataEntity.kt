package com.bootscreen.debtnote.data.db

import androidx.room.Entity
import androidx.room.PrimaryKey

/** Small local metadata table gives Room a valid foundation schema before feature entities arrive. */
@Entity(tableName = "app_metadata")
data class AppMetadataEntity(
    @PrimaryKey val key: String,
    val value: String
)
