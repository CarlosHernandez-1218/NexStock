package com.dsmg11.nexstock

import com.google.firebase.Firebase
import com.google.firebase.appcheck.appCheck
import com.google.firebase.appcheck.debug.DebugAppCheckProviderFactory

// Solo compilaciones DEBUG: App Check con token de depuración.
// Al abrir la app, Logcat muestra el token ("Enter this debug secret into the allow list").
// Regístralo en Firebase → Security → App Check → Apps → ⋮ → Manage debug tokens.
// El token NO se escribe en el código ni se sube a GitHub.
internal object AppCheckSetup {
    fun install() {
        Firebase.appCheck.installAppCheckProviderFactory(DebugAppCheckProviderFactory.getInstance())
    }
}
