package platform.remoteconfig

import com.google.firebase.Firebase
import com.google.firebase.remoteconfig.remoteConfig
import com.google.firebase.remoteconfig.FirebaseRemoteConfig
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import android.util.Log

@Suppress("EXPECT_ACTUAL_CLASSIFIERS_ARE_IN_BETA_WARNING")
actual class RemoteConfigProvider(
    private val remoteConfigDefaults: RemoteConfigDefaults
) {
    private val remoteConfig = Firebase.remoteConfig
    private val updates = MutableStateFlow(0)
    actual val revision: StateFlow<Int> = updates

    init {
        remoteConfig.setDefaultsAsync(remoteConfigDefaults.defaults).addOnCompleteListener { defaults ->
            if (!defaults.isSuccessful) Log.w("RemoteConfig", "Unable to set defaults", defaults.exception)
            updates.value++
            remoteConfig.fetchAndActivate().addOnCompleteListener { fetch ->
                if (!fetch.isSuccessful) Log.w("RemoteConfig", "Unable to fetch config", fetch.exception)
                updates.value++
            }
        }
    }

    actual fun getDouble(key: String): Double? {
        val value = remoteConfig.getValue(key)
        if (value.source != FirebaseRemoteConfig.VALUE_SOURCE_STATIC) return value.asDouble()
        return remoteConfigDefaults.defaults[key]?.toString()?.toDoubleOrNull()
    }

    actual fun getBoolean(key: String): Boolean? {
        val value = remoteConfig.getValue(key)
        if (value.source != FirebaseRemoteConfig.VALUE_SOURCE_STATIC) return value.asBoolean()
        return remoteConfigDefaults.defaults[key] as? Boolean
    }
}
