package platform

interface PlatformInfo {
    val name: String
    val isAndroid: Boolean
    val isIos: Boolean
    val version: Int
}

expect fun getPlatformInfo(): PlatformInfo

class AndroidVersion {
    companion object {
        const val R: Int = 30
    }
}