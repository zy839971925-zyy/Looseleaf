package com.looseleaf.domain.service

import com.looseleaf.domain.model.ImportSource
import net.lingala.zip4j.ZipFile
import net.lingala.zip4j.exception.ZipException
import net.lingala.zip4j.model.FileHeader
import org.apache.pdfbox.Loader
import org.apache.pdfbox.pdmodel.PDDocument
import org.apache.pdfbox.text.PDFTextStripper
import org.apache.poi.xwpf.usermodel.XWPFDocument
import java.io.File
import java.io.FileInputStream

/**
 * 内容导入引擎
 * 支持 TXT、MD、PDF、Word、ZIP 格式
 *
 * Open so unit tests can inject fail-capable doubles without subclassing final types.
 */
open class ContentImportEngine {

    private val splitEngine = ContentSplitEngine()

    /**
     * 从文件导入
     * @param onProgress progress callback in `0f..100f`
     * @return 列表 of (filename, content)
     */
    open suspend fun importFromFile(
        file: File,
        notebookId: Long,
        onProgress: (Float) -> Unit = {}
    ): List<ImportChunk> {
        onProgress(0f)
        return when (file.extension.lowercase()) {
            "txt", "md" -> importPlainText(file)
            "pdf" -> importPdf(file)
            "docx" -> importWord(file)
            "doc" -> throw IllegalArgumentException("仅支持 .docx 格式的 Word 文档，不支持旧版 .doc")
            "zip" -> importZip(file, onProgress)
            else -> throw IllegalArgumentException("不支持的文件格式: ${file.extension}")
        }.also {
            onProgress(100f)
        }
    }

    /**
     * 从剪贴板导入
     */
    open fun importFromClipboard(
        content: String,
        source: ImportSource = ImportSource.CLIPBOARD
    ): List<ImportChunk> {
        return listOf(ImportChunk(
            title = "剪贴板导入",
            content = content,
            sortOrder = 0
        ))
    }

    /**
     * 直接输入
     */
    open fun importDirectInput(
        content: String,
        title: String = ""
    ): List<ImportChunk> {
        return listOf(ImportChunk(
            title = title.ifEmpty { "直接输入" },
            content = content,
            sortOrder = 0
        ))
    }

    /**
     * 拆分导入
     */
    open fun importAndSplit(
        content: String,
        mode: com.looseleaf.domain.model.SplitMode,
        emptyLineThreshold: Int = 2,
        useMarkdownHeaders: Boolean = true,
        useChineseChapterPattern: Boolean = true,
        deduplicate: Boolean = false
    ): List<ImportChunk> {
        val chunks = splitEngine.split(
            content = content,
            mode = mode,
            emptyLineThreshold = emptyLineThreshold,
            useMarkdownHeaders = useMarkdownHeaders,
            useChineseChapterPattern = useChineseChapterPattern,
            deduplicate = deduplicate
        )
        return chunks.mapIndexed { index, chunk ->
            ImportChunk(
                title = chunk.title,
                content = chunk.content,
                sortOrder = index
            )
        }
    }

    /**
     * 导入纯文本文件（TXT/MD）
     */
    private fun importPlainText(file: File): List<ImportChunk> {
        val content = file.readText(Charsets.UTF_8)
        return listOf(ImportChunk(
            title = file.nameWithoutExtension,
            content = content,
            sortOrder = 0
        ))
    }

    /**
     * 导入 PDF 文件
     */
    private fun importPdf(file: File): List<ImportChunk> {
        val document = Loader.loadPDF(file)
        val stripper = PDFTextStripper()
        val content = stripper.getText(document)
        document.close()
        return listOf(ImportChunk(
            title = file.nameWithoutExtension,
            content = content,
            sortOrder = 0
        ))
    }

    /**
     * 导入 Word 文档
     */
    private fun importWord(file: File): List<ImportChunk> {
        val document = XWPFDocument(FileInputStream(file))
        val content = StringBuilder()
        document.paragraphs.forEach { paragraph ->
            content.append(paragraph.text).append("\n")
        }
        document.close()
        return listOf(ImportChunk(
            title = file.nameWithoutExtension,
            content = content.toString(),
            sortOrder = 0
        ))
    }

    /**
     * 导入 ZIP 压缩包
     * 仅识别包内一级目录下的文件，不支持嵌套解压
     */
    private fun importZip(
        file: File,
        onProgress: (Float) -> Unit = {}
    ): List<ImportChunk> {
        val chunks = mutableListOf<ImportChunk>()
        val zipFile = ZipFile(file)
        val fileHeaders = zipFile.fileHeaders.filter { header ->
            !header.isDirectory &&
                header.fileName.substringAfterLast('.', "").lowercase() in
                listOf("txt", "md", "pdf", "docx", "doc")
        }
        val total = fileHeaders.size.coerceAtLeast(1)

        fileHeaders.forEachIndexed { index, header ->
            val ext = header.fileName.substringAfterLast('.', "").lowercase()

            // 读取文件内容
            val inputStream = zipFile.getInputStream(header)
            val tempFile = File.createTempFile("looseleaf_import_", ".$ext")
            tempFile.outputStream().use { out ->
                inputStream.copyTo(out)
            }
            inputStream.close()

            try {
                chunks.addAll(
                    when (ext) {
                        in listOf("txt", "md") -> importPlainText(tempFile)
                        "pdf" -> importPdf(tempFile)
                        in listOf("docx", "doc") -> importWord(tempFile)
                        else -> emptyList()
                    }
                )
            } finally {
                tempFile.delete()
            }
            // Leave headroom under 100 so the outer importFromFile can finish at 100.
            onProgress(((index + 1f) / total) * 90f)
        }

        return if (chunks.isEmpty()) {
            listOf(ImportChunk("ZIP 导入", "未找到支持的文件", 0))
        } else chunks
    }
}

/**
 * 导入的数据块
 */
data class ImportChunk(
    val title: String,
    val content: String,
    val sortOrder: Int
)
