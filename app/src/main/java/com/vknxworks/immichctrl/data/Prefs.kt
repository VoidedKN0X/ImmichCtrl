package com.vknxworks.immichctrl.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.preferencesDataStore

/** Only for the settings' SafePrefs: nothing else reads or writes it. */
internal val Context.appDataStore: DataStore<Preferences> by preferencesDataStore(name = "immichctrl")
