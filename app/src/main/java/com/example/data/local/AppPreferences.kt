package com.example.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.localization.AppLanguage
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.ttvavDataStore: DataStore<Preferences> by preferencesDataStore(name = "ttvav_preferences")

class AppPreferences(private val context: Context) {

    private object Keys {
        val LANGUAGE = stringPreferencesKey("selected_language")
        val GUEST_MODE = booleanPreferencesKey("guest_mode_active")
        val TERMS_ACCEPTED = booleanPreferencesKey("terms_accepted_local")
        val LOCAL_AVATAR_PREFIX = "local_avatar_uri_"
    }

    // Bengali (BN) is the initial default language per user specification.
    val selectedLanguage: Flow<AppLanguage> = context.ttvavDataStore.data.map { prefs ->
        AppLanguage.fromCode(prefs[Keys.LANGUAGE])
    }

    val isGuestMode: Flow<Boolean> = context.ttvavDataStore.data.map { prefs ->
        prefs[Keys.GUEST_MODE] ?: false
    }

    val termsAcceptedLocal: Flow<Boolean> = context.ttvavDataStore.data.map { prefs ->
        prefs[Keys.TERMS_ACCEPTED] ?: false
    }

    fun observeLocalAvatarUri(userKey: String): Flow<String?> =
        context.ttvavDataStore.data.map { prefs ->
            prefs[stringPreferencesKey("${Keys.LOCAL_AVATAR_PREFIX}$userKey")]
        }

    suspend fun setLanguage(language: AppLanguage) {
        context.ttvavDataStore.edit { prefs ->
            prefs[Keys.LANGUAGE] = language.code
        }
    }

    suspend fun setGuestMode(active: Boolean) {
        context.ttvavDataStore.edit { prefs ->
            prefs[Keys.GUEST_MODE] = active
        }
    }

    suspend fun setTermsAccepted(accepted: Boolean) {
        context.ttvavDataStore.edit { prefs ->
            prefs[Keys.TERMS_ACCEPTED] = accepted
        }
    }

    suspend fun setLocalAvatarUri(userKey: String, uri: String?) {
        val key = stringPreferencesKey("${Keys.LOCAL_AVATAR_PREFIX}$userKey")
        context.ttvavDataStore.edit { prefs ->
            if (uri.isNullOrBlank()) prefs.remove(key) else prefs[key] = uri
        }
    }
}
