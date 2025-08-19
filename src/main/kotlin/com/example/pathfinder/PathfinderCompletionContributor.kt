package com.example.pathfinder

import com.intellij.codeInsight.completion.*
import com.intellij.codeInsight.lookup.LookupElement
import com.intellij.codeInsight.lookup.LookupElementBuilder
import com.intellij.icons.AllIcons
import com.intellij.openapi.project.Project
import com.intellij.openapi.roots.ProjectRootManager
import com.intellij.openapi.vfs.VirtualFile
import com.intellij.patterns.PlatformPatterns
import com.intellij.psi.search.FilenameIndex
import com.intellij.psi.search.GlobalSearchScope
import com.intellij.util.ProcessingContext
import org.intellij.plugins.markdown.lang.MarkdownLanguage
import javax.swing.Icon

class PathfinderCompletionContributor : CompletionContributor() {
    init {
        // Register the completion provider for Markdown files
        extend(
            CompletionType.BASIC,
            PlatformPatterns.psiElement()
                .withLanguage(MarkdownLanguage.INSTANCE),
            PathfinderCompletionProvider()
        )
    }
    
    private class PathfinderCompletionProvider : CompletionProvider<CompletionParameters>() {
        override fun addCompletions(
            parameters: CompletionParameters,
            context: ProcessingContext,
            result: CompletionResultSet
        ) {
            val project = parameters.position.project
            val editor = parameters.editor
            val document = editor.document
            val offset = parameters.offset
            
            // Look for @ symbol before the current position (including typed prefix)
            val text = document.text
            var searchOffset = offset - 1
            
            // Find the @ symbol, accounting for any text typed after it
            while (searchOffset >= 0) {
                if (text[searchOffset] == '@') {
                    // Found the @ symbol, get the prefix (text after @)
                    val prefix = if (searchOffset + 1 < offset) {
                        text.substring(searchOffset + 1, offset)
                    } else {
                        ""
                    }
                    
                    // Create result set with the prefix for proper filtering
                    val newResult = result.withPrefixMatcher(prefix)
                    addFileCompletions(project, newResult, searchOffset)
                    return
                } else if (text[searchOffset] == ' ' || text[searchOffset] == '\n' || text[searchOffset] == '\r') {
                    // Stop if we hit whitespace without finding @
                    break
                }
                searchOffset--
            }
        }
        
        private fun addFileCompletions(project: Project, result: CompletionResultSet, atSymbolOffset: Int) {
            val scope = GlobalSearchScope.projectScope(project)
            
            // Get all file names in the project
            val allFileNames = try {
                com.intellij.util.indexing.FileBasedIndex.getInstance()
                    .getAllKeys(FilenameIndex.NAME, project)
            } catch (e: Exception) {
                // Fallback to empty set if there's an issue
                emptySet<String>()
            }
            
            val projectBasePath = project.basePath
            val contentRoots = ProjectRootManager.getInstance(project).contentRoots
            
            for (fileName in allFileNames) {
                try {
                    val psiFiles = FilenameIndex.getFilesByName(project, fileName, scope)
                    
                    for (psiFile in psiFiles) {
                        val virtualFile = psiFile.virtualFile ?: continue
                        val relativePath = getRelativePath(virtualFile, contentRoots, projectBasePath) ?: continue
                        
                        val icon = getFileIcon(virtualFile)
                        val lookupElement = LookupElementBuilder.create(relativePath)
                            .withIcon(icon)
                            .withTypeText(virtualFile.extension ?: "file")
                            .withInsertHandler(PathfinderInsertHandler(atSymbolOffset))
                        
                        result.addElement(lookupElement)
                    }
                } catch (e: Exception) {
                    // Skip files that cause issues
                    continue
                }
            }
        }
        
        private fun getRelativePath(file: VirtualFile, contentRoots: Array<VirtualFile>, projectBasePath: String?): String? {
            // Try to get path relative to content roots
            for (root in contentRoots) {
                val relativePath = com.intellij.openapi.vfs.VfsUtilCore.getRelativePath(file, root)
                if (relativePath != null) {
                    return relativePath
                }
            }
            
            // Fallback to project base path
            if (projectBasePath != null) {
                val projectBaseVirtualFile = com.intellij.openapi.vfs.LocalFileSystem.getInstance()
                    .findFileByPath(projectBasePath)
                if (projectBaseVirtualFile != null) {
                    return com.intellij.openapi.vfs.VfsUtilCore.getRelativePath(file, projectBaseVirtualFile)
                }
            }
            
            return null
        }
        
        private fun getFileIcon(file: VirtualFile): Icon {
            return when (file.extension?.lowercase()) {
                "kt", "kts" -> AllIcons.Nodes.Class
                "java" -> AllIcons.FileTypes.Java
                "xml" -> AllIcons.FileTypes.Xml
                "json" -> AllIcons.FileTypes.Json
                "md", "markdown" -> AllIcons.FileTypes.Text
                "yaml", "yml" -> AllIcons.FileTypes.Yaml
                "properties" -> AllIcons.FileTypes.Properties
                "txt" -> AllIcons.FileTypes.Text
                "gradle" -> AllIcons.FileTypes.Config
                else -> if (file.isDirectory) AllIcons.Nodes.Folder else AllIcons.FileTypes.Any_type
            }
        }
    }
    
    private class PathfinderInsertHandler(private val atSymbolOffset: Int) : InsertHandler<LookupElement> {
        override fun handleInsert(context: InsertionContext, item: LookupElement) {
            val document = context.document
            val startOffset = context.startOffset
            val editor = context.editor
            
            // Find the @ symbol and any text after it to replace
            val text = document.text
            var endOffset = startOffset
            
            // Find where the prefix ends (could have been partially typed)
            while (endOffset < text.length && 
                   !text[endOffset].isWhitespace() && 
                   text[endOffset] != '@' &&
                   text[endOffset] != ',' &&
                   text[endOffset] != ')' &&
                   text[endOffset] != ']' &&
                   text[endOffset] != '}') {
                endOffset++
            }
            
            // Delete from @ symbol to the end of what was typed
            if (atSymbolOffset < startOffset) {
                document.deleteString(atSymbolOffset, endOffset)
                // Insert the path at the @ position
                val insertedPath = item.lookupString
                document.insertString(atSymbolOffset, insertedPath)
                
                // Move caret to the end of the inserted path
                val newCaretPosition = atSymbolOffset + insertedPath.length
                editor.caretModel.moveToOffset(newCaretPosition)
            }
        }
    }
}