package com.github.livingwithhippos.nullseek.core.data.database

import androidx.room3.Database
import androidx.room3.RoomDatabase
import com.github.livingwithhippos.nullseek.core.data.database.dao.DownloadDao
import com.github.livingwithhippos.nullseek.core.data.database.dao.ExternalServiceDao
import com.github.livingwithhippos.nullseek.core.data.database.dao.ImdbFavouriteDao
import com.github.livingwithhippos.nullseek.core.data.database.dao.IndexerDao
import com.github.livingwithhippos.nullseek.core.data.database.dao.NullProviderDao
import com.github.livingwithhippos.nullseek.core.data.database.dao.StremioAddonDao
import com.github.livingwithhippos.nullseek.core.data.database.model.DownloadEntity
import com.github.livingwithhippos.nullseek.core.data.database.model.ExternalServiceEntity
import com.github.livingwithhippos.nullseek.core.data.database.model.ImdbFavouriteEntity
import com.github.livingwithhippos.nullseek.core.data.database.model.IndexerEntity
import com.github.livingwithhippos.nullseek.core.data.database.model.NullProvider
import com.github.livingwithhippos.nullseek.core.data.database.model.StremioAddonEntity

@Database(
    entities = [
        NullProvider::class,
        ExternalServiceEntity::class,
        IndexerEntity::class,
        StremioAddonEntity::class,
        ImdbFavouriteEntity::class,
        DownloadEntity::class,
    ],
    // not released yet: schema changes bump the version and the builder recreates the database.
    // From the first release on, each bump needs a migration, or saved accounts are wiped
    version = 4,
    exportSchema = true,
)
abstract class NullDatabase : RoomDatabase() {
    abstract fun provider(): NullProviderDao

    abstract fun externalService(): ExternalServiceDao

    abstract fun indexer(): IndexerDao

    abstract fun stremioAddon(): StremioAddonDao

    abstract fun imdbFavourite(): ImdbFavouriteDao

    abstract fun download(): DownloadDao
}
