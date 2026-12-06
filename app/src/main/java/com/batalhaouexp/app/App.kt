package com.batalhaouexp.app

import android.app.Application
import android.content.Context
import com.batalhaouexp.app.data.PokemonRepository
import com.batalhaouexp.app.update.Atualizador
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob

class App : Application() {
    val escopo = CoroutineScope(SupervisorJob() + Dispatchers.Main)
    lateinit var repo: PokemonRepository
        private set
    lateinit var atualizador: Atualizador
        private set

    override fun onCreate() {
        super.onCreate()
        repo = PokemonRepository(this, escopo)
        atualizador = Atualizador(this)
    }
}

val Context.app: App get() = applicationContext as App
