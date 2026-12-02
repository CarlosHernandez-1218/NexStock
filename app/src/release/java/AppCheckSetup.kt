package com.dsmg11.nexstock

import com.google.firebase.Firebase
import com.google.firebase.appcheck.appCheck
import com.google.firebase.appcheck.playintegrity.PlayIntegrityAppCheckProviderFactory

// Compilaciones RELEASE (las que se suben a Google Play): App Check con Play Integrity.
// Google confirma que la petición viene de la app original instalada desde Play.
internal object AppCheckSetup {
    fun install() {
        Firebase.appCheck.installAppCheckProviderFactory(PlayIntegrityAppCheckProviderFactory.getInstance())
    }
}
