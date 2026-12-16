package com.begleiter.chat.core.datastore

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.preferencesDataStore

/**
 * Einziger DataStore für die Begleiter-Konfiguration.
 * Muss eine Top-Level-Property bleiben: preferencesDataStore ist ein Property-Delegate.
 */
val Context.companionPreferencesDataStore: DataStore<Preferences> by
    preferencesDataStore(name = "companion_prefs")
