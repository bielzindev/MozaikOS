package com.mozaik.rt.shell

import com.mozaik.rt.platform.UserFolder

/** The shell's texts, in the wording of Windows 8.1 in Brazilian Portuguese. */
object Strings {
    const val Start = "Iniciar"
    const val Desktop = "Área de trabalho"
    const val SignOut = "Sair"
    const val FileExplorer = "Explorador de Arquivos"

    fun folder(f: UserFolder) = when (f) {
        UserFolder.Documents -> "Documentos"
        UserFolder.Pictures -> "Imagens"
        UserFolder.Music -> "Músicas"
        UserFolder.Videos -> "Vídeos"
        UserFolder.Downloads -> "Downloads"
    }
}
