package vn.bdbp.huanluyenso.data

import android.content.Context
import android.content.SharedPreferences

class AppPreferences(context: Context) {

    private val prefs: SharedPreferences =
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    var rootFolderPath: String
        get() = prefs.getString(KEY_ROOT_FOLDER, "") ?: ""
        set(value) = prefs.edit().putString(KEY_ROOT_FOLDER, value).apply()

    var serverPort: Int
        get() = prefs.getInt(KEY_SERVER_PORT, DEFAULT_PORT)
        set(value) = prefs.edit().putInt(KEY_SERVER_PORT, value).apply()

    var selectedInterfaceName: String
        get() = prefs.getString(KEY_SELECTED_INTERFACE, "") ?: ""
        set(value) = prefs.edit().putString(KEY_SELECTED_INTERFACE, value).apply()

    var wifiSsid: String
        get() = prefs.getString(KEY_WIFI_SSID, "") ?: ""
        set(value) = prefs.edit().putString(KEY_WIFI_SSID, value).apply()

    var wifiPassword: String
        get() = prefs.getString(KEY_WIFI_PASSWORD, "") ?: ""
        set(value) = prefs.edit().putString(KEY_WIFI_PASSWORD, value).apply()

    var wifiSecurity: WifiSecurityType
        get() {
            val saved = prefs.getString(KEY_WIFI_SECURITY, WifiSecurityType.WPA.name)
            return WifiSecurityType.entries.firstOrNull { it.name == saved } ?: WifiSecurityType.WPA
        }
        set(value) = prefs.edit().putString(KEY_WIFI_SECURITY, value.name).apply()

    var otaVersionUrl: String
        get() = prefs.getString(KEY_OTA_VERSION_URL, AppConfig.DEFAULT_OTA_VERSION_URL)
            ?: AppConfig.DEFAULT_OTA_VERSION_URL
        set(value) = prefs.edit().putString(KEY_OTA_VERSION_URL, value).apply()

    companion object {
        private const val PREFS_NAME = "huan_luyen_so_bdbp_prefs"
        private const val KEY_ROOT_FOLDER = "root_folder_path"
        private const val KEY_SERVER_PORT = "server_port"
        private const val KEY_SELECTED_INTERFACE = "selected_interface_name"
        private const val KEY_WIFI_SSID = "wifi_ssid"
        private const val KEY_WIFI_PASSWORD = "wifi_password"
        private const val KEY_WIFI_SECURITY = "wifi_security"
        private const val KEY_OTA_VERSION_URL = "ota_version_url"
        const val DEFAULT_PORT = 8080
    }
}
