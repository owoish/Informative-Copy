package com.informativecopy.provider

import com.informativecopy.format.InformativeFormatter
import com.informativecopy.settings.InformativeCopySettings
import com.intellij.openapi.actionSystem.AnActionEvent
import com.intellij.openapi.actionSystem.CommonDataKeys
import com.intellij.openapi.actionSystem.PlatformCoreDataKeys
import com.intellij.openapi.editor.Editor
import com.intellij.openapi.extensions.ExtensionPointName
import com.intellij.openapi.project.Project
import com.intellij.openapi.roots.ProjectFileIndex
import com.intellij.openapi.vfs.VirtualFile
import javax.swing.SwingUtilities

sealed class CopyExecution {
    data class Immediate(val text: String, val summary: String) : CopyExecution()
    data class Async(val taskTitle: String, val compute: () -> Immediate?) : CopyExecution()
}

interface ContextCopyProvider {
    val priority: Int

    fun createExecution(
        event: AnActionEvent,
        settings: InformativeCopySettings.State,
        detailed: Boolean
    ): CopyExecution?

    companion object {
        val EP_NAME: ExtensionPointName<ContextCopyProvider> =
            ExtensionPointName.create("com.informativecopy.contextProvider")
    }
}

object CopyFocusUtils {
    fun getFocusedEditor(event: AnActionEvent): Editor? {
        val editor = event.getData(CommonDataKeys.EDITOR) ?: return null
        val contextComponent = event.getData(PlatformCoreDataKeys.CONTEXT_COMPONENT) ?: return editor
        return if (SwingUtilities.isDescendingFrom(contextComponent, editor.component)) editor else null
    }

    fun isEditorFocused(event: AnActionEvent): Boolean = getFocusedEditor(event) != null
}

object CopyPathResolver {
    fun resolve(project: Project?, file: VirtualFile, settings: InformativeCopySettings.State): String {
        val basePath = resolveBasePath(project, file)
        return InformativeFormatter.normalizePath(
            fullPath = file.path,
            basePath = basePath,
            style = settings.pathStyle
        )
    }

    fun resolve(project: Project?, rawPath: String, settings: InformativeCopySettings.State): String {
        return InformativeFormatter.normalizePath(
            fullPath = rawPath,
            basePath = project?.basePath,
            style = settings.pathStyle
        )
    }

    private fun resolveBasePath(project: Project?, file: VirtualFile): String? {
        if (project == null) return null
        val projectBase = project.basePath
        if (!projectBase.isNullOrBlank()) {
            val normBase = projectBase.replace('\\', '/').trimEnd('/') + "/"
            val normFile = file.path.replace('\\', '/')
            if (normFile.startsWith(normBase, ignoreCase = true)) {
                return projectBase
            }
        }
        return try {
            ProjectFileIndex.getInstance(project).getContentRootForFile(file)?.path ?: projectBase
        } catch (_: Throwable) {
            projectBase
        }
    }
}
