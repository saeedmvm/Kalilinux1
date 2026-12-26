package com.kalimobile.app

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.DocumentsContract
import android.provider.OpenableColumns
import java.io.IOException
import java.io.InputStream

data class SharedFile(val uri: Uri, val name: String)

/**
 * One Android folder the user picked with the system chooser (Storage Access Framework).
 * The app sees that folder only, and the grant can be removed at any time.
 */
object SharedFolder {
    private const val FLAGS = Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION

    fun current(context: Context): Uri? =
        context.contentResolver.persistedUriPermissions.firstOrNull { it.isReadPermission }?.uri

    fun link(context: Context, tree: Uri) {
        unlink(context)
        context.contentResolver.takePersistableUriPermission(tree, FLAGS)
        Bridge.record(context.applicationContext, "folder access granted: ${tree.lastPathSegment}")
    }

    fun unlink(context: Context) {
        context.contentResolver.persistedUriPermissions.forEach {
            context.contentResolver.releasePersistableUriPermission(it.uri, FLAGS)
            Bridge.record(context.applicationContext, "folder access removed: ${it.uri.lastPathSegment}")
        }
    }

    /** Files directly inside the folder; subfolders are not listed. */
    fun files(context: Context, tree: Uri): List<SharedFile> {
        val children = DocumentsContract.buildChildDocumentsUriUsingTree(tree, DocumentsContract.getTreeDocumentId(tree))
        val columns = arrayOf(
            DocumentsContract.Document.COLUMN_DOCUMENT_ID,
            DocumentsContract.Document.COLUMN_DISPLAY_NAME,
            DocumentsContract.Document.COLUMN_MIME_TYPE,
        )
        val result = mutableListOf<SharedFile>()
        context.contentResolver.query(children, columns, null, null, null)?.use {
            while (it.moveToNext()) {
                if (it.getString(2) == DocumentsContract.Document.MIME_TYPE_DIR) continue
                result.add(SharedFile(DocumentsContract.buildDocumentUriUsingTree(tree, it.getString(0)), it.getString(1)))
            }
        }
        return result.sortedBy { it.name.lowercase() }
    }

    fun save(context: Context, tree: Uri, name: String, input: InputStream) {
        val folder = DocumentsContract.buildDocumentUriUsingTree(tree, DocumentsContract.getTreeDocumentId(tree))
        val target = DocumentsContract.createDocument(context.contentResolver, folder, "application/octet-stream", name)
            ?: throw IOException("Android could not create $name")
        write(context, target, input)
    }

    fun write(context: Context, target: Uri, input: InputStream) {
        val output = context.contentResolver.openOutputStream(target, "wt") ?: throw IOException("Cannot write")
        output.use { input.copyTo(it) }
    }

    fun read(context: Context, source: Uri): InputStream =
        context.contentResolver.openInputStream(source) ?: throw IOException("Cannot read")

    fun displayName(context: Context, uri: Uri): String =
        context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use {
            if (it.moveToFirst()) it.getString(0) else null
        } ?: "file"
}
