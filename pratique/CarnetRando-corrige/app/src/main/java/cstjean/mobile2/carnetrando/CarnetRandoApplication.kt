package cstjean.mobile2.carnetrando

import android.app.Application
import cstjean.mobile2.carnetrando.database.RandoDatabase
import cstjean.mobile2.carnetrando.repository.FakeRandoRepository
import cstjean.mobile2.carnetrando.repository.IRandoRepository
import cstjean.mobile2.carnetrando.repository.RoomRandoRepository
import cstjean.mobile2.carnetrando.workers.creerCanalNotification

class CarnetRandoApplication : Application() {

    // TODO 4.5 (fiche 06) : remplacer le faux repository par celui qui utilise Room
    // Indice : RoomRandoRepository(RandoDatabase.getInstance(this).randoDao())
    val repository: IRandoRepository by lazy {
        RoomRandoRepository(RandoDatabase.getInstance(this).randoDao())
    }

    override fun onCreate() {
        super.onCreate()
        creerCanalNotification(this)
    }
}
