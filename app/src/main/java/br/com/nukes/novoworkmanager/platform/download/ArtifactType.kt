package br.com.nukes.novoworkmanager.platform.download

enum class ArtifactType(val downloadExt: String, val finalExt: String?) {
    APP(downloadExt = ".apk", finalExt = ".apk"),
    DAT(downloadExt = ".dat", finalExt = ".dat"),
    APP_GZIP(downloadExt = ".apk.gzip", finalExt = ".apk"),
    BUILD_ZIP(downloadExt = ".zip", finalExt = ".zip")
}