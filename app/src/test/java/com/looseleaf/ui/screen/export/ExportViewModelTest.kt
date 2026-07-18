package com.looseleaf.ui.screen.export

import android.net.Uri
import com.looseleaf.domain.model.ExportFormat
import com.looseleaf.ui.component.OperationState
import java.io.File
import java.io.IOException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.mockito.Mockito

@OptIn(ExperimentalCoroutinesApi::class)
class ExportViewModelTest {

    private val dispatcher = StandardTestDispatcher()
    private lateinit var exporter: FailCapableExporter
    private lateinit var writer: RecordingWriter
    private lateinit var viewModel: ExportViewModel
    private lateinit var destination: Uri

    @Before
    fun setUp() {
        Dispatchers.setMain(dispatcher)
        exporter = FailCapableExporter()
        writer = RecordingWriter()
        // android.net.Uri is package-private abstract; mockito-inline provides a pure-JVM double.
        destination = Mockito.mock(Uri::class.java)
        viewModel = ExportViewModel(
            notebookId = 7L,
            exportNotebook = exporter::exportNotebook,
            writeOutput = writer::write
        )
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
        exporter.cleanup()
    }

    @Test
    fun `dismissed format choice does not start export`() = runTest(dispatcher) {
        viewModel.selectFormat(ExportFormat.MARKDOWN)
        viewModel.reset()
        assertEquals(OperationState.Idle, viewModel.uiState.value.operation)
        assertNull(viewModel.uiState.value.selectedFormat)
        assertEquals(0, exporter.calls)
        assertEquals(0, writer.calls)
    }

    @Test
    fun `export reaches success only after service writes output`() = runTest(dispatcher) {
        viewModel.selectFormat(ExportFormat.TEXT)
        viewModel.exportTo(destination)
        assertTrue(viewModel.uiState.value.operation is OperationState.Running)
        assertEquals(0, writer.calls)
        advanceUntilIdle()
        assertTrue(viewModel.uiState.value.operation is OperationState.Succeeded)
        assertEquals(1, exporter.calls)
        assertEquals(1, writer.calls)
        assertEquals(destination, (viewModel.uiState.value.operation as OperationState.Succeeded).value)
    }

    @Test
    fun `service exception reports recoverable failure`() = runTest(dispatcher) {
        exporter.throwOnExport = IOException("disk full")
        viewModel.selectFormat(ExportFormat.ZIP)
        viewModel.exportTo(destination)
        advanceUntilIdle()
        assertTrue(viewModel.uiState.value.operation is OperationState.Failed)
        assertEquals(0, writer.calls)
    }

    @Test
    fun `empty export result is a recoverable failure`() = runTest(dispatcher) {
        exporter.returnNull = true
        viewModel.selectFormat(ExportFormat.TEXT)
        viewModel.exportTo(destination)
        advanceUntilIdle()
        assertTrue(viewModel.uiState.value.operation is OperationState.Failed)
        assertEquals(0, writer.calls)
    }

    /**
     * Injectable exporter double: counts calls, can delay, fail, or return null.
     */
    private class FailCapableExporter {
        var calls: Int = 0
            private set
        var throwOnExport: Exception? = null
        var returnNull: Boolean = false
        var delayMillis: Long = 50L
        private val produced = mutableListOf<File>()

        suspend fun exportNotebook(notebookId: Long, format: ExportFormat): File? {
            calls++
            delay(delayMillis)
            throwOnExport?.let { throw it }
            if (returnNull) return null
            val file = File.createTempFile("export_${notebookId}_", ".${format.name.lowercase()}")
            file.writeText("notebook-$notebookId-$format")
            produced += file
            return file
        }

        fun cleanup() {
            produced.forEach { it.delete() }
            produced.clear()
        }
    }

    private class RecordingWriter {
        var calls: Int = 0
            private set
        var lastUri: Uri? = null
            private set
        var lastFile: File? = null
            private set
        var throwOnWrite: Exception? = null

        fun write(destination: Uri, source: File) {
            throwOnWrite?.let { throw it }
            calls++
            lastUri = destination
            lastFile = source
        }
    }
}
