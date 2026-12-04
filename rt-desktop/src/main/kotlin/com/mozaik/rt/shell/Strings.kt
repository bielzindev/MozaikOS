package com.mozaik.rt.shell

import com.mozaik.rt.platform.UserFolder

/** The shell's texts, in the wording of Windows 8.1 in Brazilian Portuguese. */
object Strings {
    const val Start = "Iniciar"
    const val Desktop = "Área de trabalho"
    const val SignOut = "Sair"
    const val FileExplorer = "Explorador de Arquivos"
    const val Photos = "Fotos"
    const val Apps = "Aplicativos"
    const val Pin = "Fixar na Tela Inicial"
    const val Unpin = "Desafixar da Tela Inicial"
    const val Resize = "Redimensionar"
    const val ClearSelection = "Limpar seleção"
    const val Search = "Pesquisar"
    const val Everywhere = "Em todos os lugares"
    const val Files = "Arquivos"
    const val NoResults = "Nenhum resultado encontrado."
    const val NoApps = "Nenhum aplicativo encontrado."

    fun size(s: com.mozaik.rt.start.TileSize) = when (s) {
        com.mozaik.rt.start.TileSize.Small -> "Pequeno"
        com.mozaik.rt.start.TileSize.Medium -> "Médio"
        com.mozaik.rt.start.TileSize.Wide -> "Largo"
        com.mozaik.rt.start.TileSize.Large -> "Grande"
    }

    fun folder(f: UserFolder) = when (f) {
        UserFolder.Documents -> "Documentos"
        UserFolder.Pictures -> "Imagens"
        UserFolder.Music -> "Músicas"
        UserFolder.Videos -> "Vídeos"
        UserFolder.Downloads -> "Downloads"
    }
}
