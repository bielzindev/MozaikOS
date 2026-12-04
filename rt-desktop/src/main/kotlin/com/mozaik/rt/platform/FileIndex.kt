package com.mozaik.rt.platform

import java.io.File
import java.text.Normalizer
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * The files of the user's libraries, for the Search pane. Built on first use (folders a few
 * levels deep, hidden files left out) and rebuilt each time search opens.
 */
object FileIndex {
    @Volatile
    private var files: List<File> = emptyList()

    suspend fun refresh() {
        files = withContext(Dispatchers.IO) {
            UserFolder.entries.map { WindowsShell.folder(it) }.filter { it.isDirectory }.flatMap { root ->
                root.walkTopDown()
                    .maxDepth(MAX_DEPTH)
                    .onEnter { !it.isHidden || it == root }
                    .filter { it.isFile && !it.isHidden }
                    .take(MAX_FILES)
                    .toList()
            }
        }
    }

    fun search(query: String, limit: Int = 20): List<File> {
        val q = fold(query)
        if (q.isEmpty()) return emptyList()
        return files.asSequence().filter { fold(it.name).contains(q) }.take(limit).toList()
    }

    private const val MAX_DEPTH = 5
    private const val MAX_FILES = 20_000
}

/** Lower case without accents: "música" finds "Musica". */
fun fold(s: String): String =
    Normalizer.normalize(s, Normalizer.Form.NFD).replace(Regex("\\p{M}+"), "").lowercase()
