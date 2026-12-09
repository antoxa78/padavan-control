@file:Suppress("DEPRECATION")

package com.example.padavancontrol.data

import android.content.Context
import android.content.SharedPreferences
import androidx.core.content.edit
import androidx.security.crypto.EncryptedSharedPreferences
import androidx.security.crypto.MasterKey
import com.example.padavancontrol.network.CertificatePinStore

class CredentialStore(context: Context) : CertificatePinStore {
    private val masterKey = MasterKey.Builder(context)
        .setKeyScheme(MasterKey.KeyScheme.AES256_GCM)
        .build()

    private val sharedPreferences: SharedPreferences = try {
        createEncryptedSharedPreferences(context, masterKey)
    } catch (e: Exception) {
        e.printStackTrace()
        if (e is java.security.GeneralSecurityException) {
            try {
                context.deleteSharedPreferences("secure_padavan_prefs")
            } catch (delEx: Exception) {
                delEx.printStackTrace()
            }
            createEncryptedSharedPreferences(context, masterKey)
        } else {
            // Re-throw if it's a transient I/O exception
            throw e
        }
    }

    /**
     * Password for the current app session. This keeps authentication working
     * when the user does not want the password persisted, without writing it
     * to disk.
     */
    @Volatile
    private var sessionPassword: String? = null

    private fun createEncryptedSharedPreferences(context: Context, key: MasterKey): SharedPreferences {
        return EncryptedSharedPreferences.create(
            context,
            "secure_padavan_prefs",
            key,
            EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
            EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM
        )
    }

    fun saveCredentials(
        username: String,
        ipAddress: String,
        password: String,
        remember: Boolean,
        useBiometric: Boolean
    ) {
        sessionPassword = password
        sharedPreferences.edit {
            putString("username", username)
            putString("router_ip", ipAddress)
            putBoolean("remember_credentials", remember)
            putBoolean("use_biometric", useBiometric)
            if (remember) {
                putString("password", password)
            } else {
                remove("password")
            }
        }
    }

    fun getUsername(): String = sharedPreferences.getString("username", "admin") ?: "admin"
    fun getRouterIp(): String =
        sharedPreferences.getString("router_ip", "192.168.2.2") ?: "192.168.2.2"

    fun getPassword(): String =
        sessionPassword ?: sharedPreferences.getString("password", "") ?: ""

    fun isRememberCredentials(): Boolean =
        sharedPreferences.getBoolean("remember_credentials", false)

    fun isUseBiometric(): Boolean = sharedPreferences.getBoolean("use_biometric", false)

    fun clearCredentials() {
        sessionPassword = null
        sharedPreferences.edit {
            remove("username")
            remove("password")
            remove("remember_credentials")
            remove("use_biometric")
        }
    }

    /**
     * Drops the cached router name/model when the configured address changes.
     * They belong to the previous router; keeping them makes the dashboard
     * show the old router's identity until the app is restarted.
     */
    fun clearRouterIdentity() {
        sharedPreferences.edit {
            remove("hardware_model")
            remove("router_name")
        }
    }

    fun saveRouterIp(ipAddress: String) {
        sharedPreferences.edit { putString("router_ip", ipAddress) }
    }

    fun saveHardwareModel(productId: String) {
        sharedPreferences.edit { putString("hardware_model", productId) }
    }

    fun getHardwareModel(): String = sharedPreferences.getString("hardware_model", "") ?: ""

    fun saveRouterName(name: String) {
        sharedPreferences.edit { putString("router_name", name) }
    }

    fun getRouterName(): String = sharedPreferences.getString("router_name", "") ?: ""

    fun isOnboardingCompleted(): Boolean = sharedPreferences.getBoolean("onboarding_completed", false)

    fun setOnboardingCompleted(completed: Boolean) {
        sharedPreferences.edit { putBoolean("onboarding_completed", completed) }
    }

    override fun getCertificatePin(host: String): String? =
        sharedPreferences.getString(certificatePinKey(host), null)

    override fun saveCertificatePin(host: String, fingerprint: String) {
        sharedPreferences.edit { putString(certificatePinKey(host), fingerprint) }
    }

    override fun clearCertificatePins() {
        val pinKeys = sharedPreferences.all.keys.filter { it.startsWith(CERTIFICATE_PIN_PREFIX) }
        if (pinKeys.isEmpty()) return
        sharedPreferences.edit {
            pinKeys.forEach { remove(it) }
        }
    }

    private fun certificatePinKey(host: String): String =
        "$CERTIFICATE_PIN_PREFIX${host.lowercase()}"

    private companion object {
        const val CERTIFICATE_PIN_PREFIX = "tls_cert_pin_"
    }
}
