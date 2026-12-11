package cstjean.mobile2.carnetrando.database

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

// TODO 4.3 (fiche 06) : créer la base de données (version 2) avec un singleton getInstance
// Indice : @Database(entities = [...], version = 2), abstract fun randoDao(),
// Indice : companion object avec @Volatile INSTANCE et synchronized(this)
// TODO 4.6 (fiche 07) : écrire la migration 1 -> 2 qui ajoute latitude et longitude
// Indice : object : Migration(1, 2), db.execSQL("ALTER TABLE ... ADD COLUMN ... REAL")
// Indice : puis .addMigrations(MIGRATION_1_2) dans le builder
val MIGRATION_1_2 = object : Migration(1, 2) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("ALTER TABLE randonnees ADD COLUMN latitude REAL")
        db.execSQL("ALTER TABLE randonnees ADD COLUMN longitude REAL")
    }
}

@Database(entities = [RandoEntity::class], version = 2, exportSchema = false)
abstract class RandoDatabase : RoomDatabase() {
    abstract fun randoDao(): RandoDao

    companion object {
        @Volatile
        private var INSTANCE: RandoDatabase? = null

        fun getInstance(context: Context): RandoDatabase =
            INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    RandoDatabase::class.java,
                    "randos_database.db"
                )
                    .addMigrations(MIGRATION_1_2)
                    .build()
                    .also { INSTANCE = it }
            }
    }
}
