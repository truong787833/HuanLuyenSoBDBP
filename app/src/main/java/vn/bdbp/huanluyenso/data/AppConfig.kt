package vn.bdbp.huanluyenso.data

import vn.bdbp.huanluyenso.BuildConfig

object AppConfig {
    const val VERSION_NAME = "1.5.3"
    const val VERSION_CODE = 29
    val IS_MASTER_ADMIN: Boolean get() = BuildConfig.IS_MASTER_ADMIN
    val DEFAULT_OTA_VERSION_URL: String
        get() = if (BuildConfig.IS_MASTER_ADMIN) {
            "https://raw.githubusercontent.com/truong787833/HuanLuyenSoBDBP/main/version.json"
        } else {
            "https://raw.githubusercontent.com/truong787833/HuanLuyenSoBDBP/main/version_unit.json"
        }
}
