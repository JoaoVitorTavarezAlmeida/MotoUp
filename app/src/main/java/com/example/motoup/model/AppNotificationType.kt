package com.example.motoup.model

enum class AppNotificationType(val label: String) {
    INFO("Info"),
    SUCCESS("Sucesso"),
    ERROR("Erro"),
    WARNING("Aviso"),
    UNDO("Desfazer");

    companion object {
        fun fromStorage(value: String): AppNotificationType =
            entries.firstOrNull { it.name == value } ?: INFO
    }
}
