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
// Écris ton code ici ↓
// La migration va ici, au-dessus de la classe.

abstract class RandoDatabase : RoomDatabase() {
    // abstract fun, companion object et getInstance vont ici
}
