package com.printmate.app

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.pdf.PdfDocument
import android.net.Uri
import android.os.Bundle
import android.print.PrintAttributes
import android.print.PrintDocumentAdapter
import android.print.PrintDocumentInfo
import android.print.PrintManager
import android.os.CancellationSignal
import android.os.ParcelFileDescriptor
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class MainActivity : ComponentActivity() {
    private var selectedUri by mutableStateOf<Uri?>(null)
    private var selectedName by mutableStateOf("لم يتم اختيار ملف")
    private var history by mutableStateOf(listOf<String>())
    private var paper by mutableStateOf("A4")
    private var orientation by mutableStateOf("عمودي")
    private var colorMode by mutableStateOf("ملون")

    private val filePicker = registerForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            try { contentResolver.takePersistableUriPermission(uri, android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION) } catch (_: Exception) {}
            selectedUri = uri
            selectedName = queryName(uri) ?: (uri.lastPathSegment ?: "ملف محدد")
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { PrintMateApp() }
    }

    private fun queryName(uri: Uri): String? {
        return try { contentResolver.query(uri, arrayOf(android.provider.OpenableColumns.DISPLAY_NAME), null, null, null)?.use { c -> if (c.moveToFirst()) c.getString(0) else null } } catch (_: Exception) { null }
    }

    private fun chooseFile() { filePicker.launch(arrayOf("application/pdf", "image/jpeg", "image/png", "image/webp")) }

    private fun printSelected() {
        val uri = selectedUri ?: run { android.widget.Toast.makeText(this, "اختر ملفًا أولاً", android.widget.Toast.LENGTH_SHORT).show(); return }
        try {
            val mime = contentResolver.getType(uri) ?: "application/pdf"
            val pdfFile = if (mime.startsWith("image/")) imageToPdf(uri) else copyPdf(uri)
            val manager = getSystemService(Context.PRINT_SERVICE) as PrintManager
            val jobName = "PrintMate - $selectedName"
            manager.print(jobName, LocalPdfAdapter(pdfFile), PrintAttributes.Builder()
                .setMediaSize(when (paper) { "A5" -> PrintAttributes.MediaSize.ISO_A5; "A3" -> PrintAttributes.MediaSize.ISO_A3; else -> PrintAttributes.MediaSize.ISO_A4 })
                .setColorMode(if (colorMode == "أبيض وأسود") PrintAttributes.COLOR_MODE_MONOCHROME else PrintAttributes.COLOR_MODE_COLOR)
                .setMinMargins(PrintAttributes.Margins.NO_MARGINS).build())
            val stamp = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.getDefault()).format(Date())
            history = listOf("$stamp  •  $selectedName") + history
        } catch (e: Exception) { android.widget.Toast.makeText(this, "تعذر تجهيز الملف للطباعة: ${e.message}", android.widget.Toast.LENGTH_LONG).show() }
    }

    private fun copyPdf(uri: Uri): File {
        val out = File(cacheDir, "printmate_document.pdf")
        contentResolver.openInputStream(uri).use { input -> FileOutputStream(out).use { output -> input?.copyTo(output) ?: error("لا يمكن قراءة الملف") } }
        return out
    }

    private fun imageToPdf(uri: Uri): File {
        val bitmap = contentResolver.openInputStream(uri).use { BitmapFactory.decodeStream(it) } ?: error("صيغة الصورة غير مدعومة")
        val doc = PdfDocument()
        val page = doc.startPage(PdfDocument.PageInfo.Builder(595, 842, 1).create())
        val scale = minOf(555f / bitmap.width, 802f / bitmap.height)
        val w = (bitmap.width * scale).toInt(); val h = (bitmap.height * scale).toInt()
        val left = (595 - w) / 2f; val top = (842 - h) / 2f
        page.canvas.drawBitmap(Bitmap.createScaledBitmap(bitmap, w, h, true), left, top, null)
        doc.finishPage(page)
        val out = File(cacheDir, "printmate_image.pdf")
        FileOutputStream(out).use { doc.writeTo(it) }; doc.close(); bitmap.recycle()
        return out
    }

    private inner class LocalPdfAdapter(private val file: File) : PrintDocumentAdapter() {
        override fun onLayout(oldAttributes: PrintAttributes?, newAttributes: PrintAttributes?, cancellationSignal: CancellationSignal?, callback: LayoutResultCallback, extras: Bundle?) {
            if (cancellationSignal?.isCanceled == true) { callback.onLayoutCancelled(); return }
            val info = PrintDocumentInfo.Builder(file.name).setContentType(PrintDocumentInfo.CONTENT_TYPE_DOCUMENT).setPageCount(PrintDocumentInfo.PAGE_COUNT_UNKNOWN).build()
            callback.onLayoutFinished(info, true)
        }
        override fun onWrite(pages: Array<out android.print.PageRange>?, destination: ParcelFileDescriptor, cancellationSignal: CancellationSignal?, callback: WriteResultCallback) {
            try { FileOutputStream(destination.fileDescriptor).use { out -> file.inputStream().use { it.copyTo(out) } }; callback.onWriteFinished(arrayOf(android.print.PageRange.ALL_PAGES)) }
            catch (e: Exception) { callback.onWriteFailed(e.message) }
        }
    }

    @Composable private fun PrintMateApp() {
        var page by remember { mutableStateOf("الرئيسية") }
        MaterialTheme(colorScheme = lightColorScheme(primary = androidx.compose.ui.graphics.Color(0xFF315C9B), background = androidx.compose.ui.graphics.Color(0xFFF5F7FB))) {
            Scaffold(bottomBar = { NavigationBar { listOf("الرئيسية", "الملفات", "الإعدادات", "السجل").forEach { item -> NavigationBarItem(selected = page == item, onClick = { page = item }, icon = { Icon(when(item){"الرئيسية"->Icons.Default.Home;"الملفات"->Icons.Default.Folder;"الإعدادات"->Icons.Default.Settings;else->Icons.Default.History}, contentDescription = item) }, label = { Text(item) }) } } }) { padding ->
                Column(Modifier.fillMaxSize().padding(padding).padding(18.dp)) {
                    Text("PrintMate", style = MaterialTheme.typography.headlineMedium, color = MaterialTheme.colorScheme.primary)
                    Text("إدارة وطباعة ملفاتك بسهولة", style = MaterialTheme.typography.bodyMedium)
                    Spacer(Modifier.height(18.dp))
                    when(page) {
                        "الرئيسية" -> HomeScreen()
                        "الملفات" -> FilesScreen()
                        "الإعدادات" -> SettingsScreen()
                        "السجل" -> HistoryScreen()
                    }
                }
            }
        }
    }

    @Composable private fun HomeScreen() {
        Card(Modifier.fillMaxWidth()) { Column(Modifier.padding(18.dp)) {
            Text("جاهز للطباعة؟", style = MaterialTheme.typography.titleLarge)
            Spacer(Modifier.height(8.dp)); Text(selectedName)
            Spacer(Modifier.height(16.dp))
            Button(onClick = { chooseFile() }, modifier = Modifier.fillMaxWidth()) { Icon(Icons.Default.FolderOpen, null); Spacer(Modifier.width(8.dp)); Text("اختيار ملف PDF أو صورة") }
            Spacer(Modifier.height(8.dp))
            Button(onClick = { printSelected() }, enabled = selectedUri != null, modifier = Modifier.fillMaxWidth()) { Icon(Icons.Default.Print, null); Spacer(Modifier.width(8.dp)); Text("طباعة الآن") }
        } }
        Spacer(Modifier.height(14.dp))
        Text("ملاحظة: الطباعة تتم عبر خدمة الطباعة المثبتة على جهاز Android. أضف طابعتك من إعدادات الطباعة بالنظام.")
        Spacer(Modifier.height(12.dp))
        OutlinedButton(onClick = { startActivity(android.content.Intent(android.provider.Settings.ACTION_PRINT_SETTINGS)) }, modifier = Modifier.fillMaxWidth()) { Text("إدارة الطابعات") }
    }

    @Composable private fun FilesScreen() {
        Text("الملف المحدد", style = MaterialTheme.typography.titleLarge)
        Spacer(Modifier.height(12.dp)); Text(selectedName)
        Spacer(Modifier.height(12.dp))
        Button(onClick = { chooseFile() }, modifier = Modifier.fillMaxWidth()) { Text("تصفح ملفات الجهاز") }
        Spacer(Modifier.height(8.dp))
        Button(onClick = { printSelected() }, enabled = selectedUri != null, modifier = Modifier.fillMaxWidth()) { Text("إرسال للطباعة") }
    }

    @Composable private fun SettingsScreen() {
        Text("إعدادات الطباعة", style = MaterialTheme.typography.titleLarge)
        Spacer(Modifier.height(12.dp))
        Text("حجم الورق")
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) { listOf("A4", "A5", "A3").forEach { FilterChip(selected = paper == it, onClick = { paper = it }, label = { Text(it) }) } }
        Spacer(Modifier.height(10.dp)); Text("اتجاه الصفحة")
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) { listOf("عمودي", "أفقي").forEach { FilterChip(selected = orientation == it, onClick = { orientation = it }, label = { Text(it) }) } }
        Spacer(Modifier.height(10.dp)); Text("الألوان")
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) { listOf("ملون", "أبيض وأسود").forEach { FilterChip(selected = colorMode == it, onClick = { colorMode = it }, label = { Text(it) }) } }
        Spacer(Modifier.height(12.dp)); OutlinedButton(onClick = { startActivity(android.content.Intent(android.provider.Settings.ACTION_PRINT_SETTINGS)) }, modifier = Modifier.fillMaxWidth()) { Text("فتح إعدادات الطباعة في Android") }
    }

    @Composable private fun HistoryScreen() {
        Text("سجل الطباعة", style = MaterialTheme.typography.titleLarge)
        Spacer(Modifier.height(12.dp))
        if (history.isEmpty()) Text("لا توجد عمليات طباعة في هذه الجلسة بعد")
        LazyColumn { items(history) { item -> ListItem(headlineContent = { Text(item) }, leadingContent = { Icon(Icons.Default.Print, null) }) } }
    }
}
