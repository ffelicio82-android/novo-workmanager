package br.com.nukes.novoworkmanager.sync.worker

enum class SyncStep {
    INITIAL,
    SEND_REQUEST,
    PREPARE_NEXT_APP,
    DOWNLOAD_APP,
    INSTALL_APP,
    UNINSTALL_APP,
    DOWNLOAD_BUILD,
    CHECK_BUILD,
    INSTALL_BUILD,
    SEND_NOTIFICATION,
    DONE
}