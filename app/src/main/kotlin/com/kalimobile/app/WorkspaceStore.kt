package com.kalimobile.app

import android.content.Context
import com.kalimobile.security.Project
import com.kalimobile.security.ProjectCodec
import java.io.File
import java.io.IOException

/** Projects stay in the app's private storage; the app does not allow backups. */
class WorkspaceStore(context: Context) {
    private val directory = File(context.filesDir, "projects")

    fun list(): List<Project> = directory.listFiles { file -> file.extension == "properties" }
        .orEmpty()
        .mapNotNull {
            try {
                ProjectCodec.decode(it.readText())
            } catch (_: IOException) {
                null
            }
        }
        .sortedByDescending { it.created }

    /** Written beside the old file and renamed over it, so a crash cannot leave half a project. */
    @Throws(IOException::class)
    fun save(project: Project) {
        directory.mkdirs()
        val temporary = File(directory, "${project.id}.tmp")
        temporary.writeText(ProjectCodec.encode(project))
        if (!temporary.renameTo(file(project.id))) throw IOException("Could not save the project")
    }

    fun delete(id: String) {
        file(id).delete()
    }

    private fun file(id: String) = File(directory, "$id.properties")
}
