package com.yousufjamil.myjquran.featurescreens

import android.content.Context
import android.content.res.Configuration
import android.graphics.Bitmap
import android.graphics.pdf.PdfRenderer
import android.os.ParcelFileDescriptor
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBackIos
import androidx.compose.material.icons.filled.ArrowForwardIos
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ContainedLoadingIndicator
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.core.graphics.createBitmap
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import com.yousufjamil.myjquran.R
import com.yousufjamil.myjquran.accessories.AutoResizeText
import com.yousufjamil.myjquran.accessories.LiquidGlassColumn
import com.yousufjamil.myjquran.data.dataStore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream

class PdfDocumentWrapper(
    private val renderer: PdfRenderer,
    private val fileDescriptor: ParcelFileDescriptor
) {
    private val mutex = Mutex()
    private var isClosed = false

    val pageCount: Int
        get() = if (!isClosed) renderer.pageCount else 0

    suspend fun renderPage(pageIndex: Int, scale: Int = 3): Bitmap? = mutex.withLock {
        if (isClosed) return@withLock null
        return try {
            val page = renderer.openPage(pageIndex)
            val bitmap = createBitmap(page.width * scale, page.height * scale)
            page.render(bitmap, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
            page.close()
            bitmap
        } catch (e: Exception) {
            e.printStackTrace()
            null
        }
    }

    suspend fun close() = mutex.withLock {
        if (!isClosed) {
            isClosed = true
            try {
                renderer.close()
                fileDescriptor.close()
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Preview
@Composable
fun MushafScreen() {
    val context = LocalContext.current
    var pdfWrapper by remember { mutableStateOf<PdfDocumentWrapper?>(null) }
    var initialPage by remember { mutableIntStateOf(0) }
    var isLoaded by remember { mutableStateOf(false) }
    val coroutineScope = rememberCoroutineScope()

    var showJumpDialog by remember { mutableStateOf(false) }
    var jumpInputText by remember { mutableStateOf("") }

    val LAST_PAGE_KEY = remember { intPreferencesKey("last_mushaf_page") }

    LaunchedEffect(Unit) {
        withContext(Dispatchers.IO) {
            val font = context.dataStore.data
                .map { it[stringPreferencesKey("favFont")] ?: "indopak" }
                .first()

            val savedPage = context.dataStore.data
                .map { it[LAST_PAGE_KEY] ?: 0 }
                .first()

            val fileName = if (font == "indopak") {
                "quran_urdu_15_lines.pdf"
            } else {
                "quran_arabic_15_lines.pdf"
            }

            pdfWrapper = createPdfWrapperFromAssets(context, fileName)
            initialPage = savedPage
            isLoaded = true
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            coroutineScope.launch(Dispatchers.IO) {
                pdfWrapper?.close()
            }
        }
    }

    Column(
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier.fillMaxSize()
    ) {
        val wrapper = pdfWrapper

        if (isLoaded && wrapper != null && wrapper.pageCount > 0) {
            val pageCount = wrapper.pageCount
            val pagerState = rememberPagerState(
                initialPage = initialPage.coerceIn(0, pageCount - 1),
                pageCount = { pageCount }
            )

            LaunchedEffect(pagerState) {
                snapshotFlow { pagerState.currentPage }
                    .distinctUntilChanged()
                    .collect { currentPage ->
                        context.dataStore.edit { preferences ->
                            preferences[LAST_PAGE_KEY] = currentPage
                        }
                    }
            }

            Box(modifier = Modifier.fillMaxSize()) {
                HorizontalPager(
                    state = pagerState,
                    modifier = Modifier.fillMaxSize(),
                    reverseLayout = true
                ) { pageIndex ->
                    ZoomablePdfPage(
                        pdfWrapper = wrapper,
                        pageIndex = pageIndex,
                        onNextPage = {
                            if (pagerState.currentPage < pageCount - 1) {
                                coroutineScope.launch {
                                    pagerState.animateScrollToPage(pagerState.currentPage + 1)
                                }
                            }
                        },
                        onPreviousPage = {
                            if (pagerState.currentPage > 0) {
                                coroutineScope.launch {
                                    pagerState.animateScrollToPage(pagerState.currentPage - 1)
                                }
                            }
                        }
                    )
                }

                Box(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(bottom = 16.dp)
                        .padding(start = 16.dp)
                        .height(40.dp)
                        .width(40.dp)
                        .clip(RoundedCornerShape(25.dp))
                        .background(color = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.85f))
                        .clickable {
                            if (pagerState.currentPage < pageCount - 1) {
                                coroutineScope.launch {
                                    pagerState.animateScrollToPage(pagerState.currentPage + 1)
                                }
                            }
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        painter = painterResource(R.drawable.baseline_arrow_back_ios_new_24),
                        contentDescription = "Next page"
                    )
                }

                Box(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(bottom = 16.dp)
                        .height(40.dp)
                        .clip(RoundedCornerShape(25.dp))
                        .background(color = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.85f))
                        .clickable {
                            jumpInputText = (pagerState.currentPage + 1).toString()
                            showJumpDialog = true
                        }
                        .padding(horizontal = 16.dp, vertical = 6.dp),
                    contentAlignment = Alignment.Center
                ) {
                    AutoResizeText(
                        text = "${pagerState.currentPage + 1} / $pageCount",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }

                Box(
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(bottom = 16.dp)
                        .padding(end = 16.dp)
                        .height(40.dp)
                        .width(40.dp)
                        .clip(RoundedCornerShape(25.dp))
                        .background(color = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.85f))
                        .clickable {
                            if (pagerState.currentPage > 0) {
                                coroutineScope.launch {
                                    pagerState.animateScrollToPage(pagerState.currentPage - 1)
                                }
                            }
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        painter = painterResource(R.drawable.baseline_arrow_forward_ios_24),
                        contentDescription = "Previous page"
                    )
                }

                if (showJumpDialog) {
                    AlertDialog(
                        onDismissRequest = { showJumpDialog = false },
                        title = { Text("Go to Page") },
                        text = {
                            OutlinedTextField(
                                value = jumpInputText,
                                onValueChange = { jumpInputText = it },
                                label = { Text("Page Number (1 - $pageCount)") },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
                            )
                        },
                        confirmButton = {
                            TextButton(
                                onClick = {
                                    val targetPage = jumpInputText.toIntOrNull()
                                    if (targetPage != null && targetPage in 1..pageCount) {
                                        coroutineScope.launch {
                                            pagerState.scrollToPage(targetPage - 1)
                                        }
                                    }
                                    showJumpDialog = false
                                }
                            ) {
                                Text("Go")
                            }
                        },
                        dismissButton = {
                            TextButton(onClick = { showJumpDialog = false }) {
                                Text("Cancel")
                            }
                        }
                    )
                }
            }
        } else {
            ContainedLoadingIndicator()
        }
    }
}

@Composable
fun ZoomablePdfPage(
    pdfWrapper: PdfDocumentWrapper,
    pageIndex: Int,
    onNextPage: () -> Unit,
    onPreviousPage: () -> Unit
) {
    var scale by remember { mutableFloatStateOf(1f) }
    var offset by remember { mutableStateOf(Offset.Zero) }
    val isLandscape = LocalConfiguration.current.orientation == Configuration.ORIENTATION_LANDSCAPE

    Box(
        modifier = Modifier
            .fillMaxSize()
            .pointerInput(Unit) {
                detectTransformGestures { _, pan, zoom, _ ->
                    val newScale = (scale * zoom).coerceIn(1f, 4f)
                    scale = newScale
                    if (scale > 1f) {
                        offset += pan
                    } else {
                        offset = Offset.Zero
                    }
                }
            }
            .pointerInput(Unit) {
                detectTapGestures(
                    onTap = {
                        if (scale == 1f) {
                            onNextPage()
                        }
                    },
                    onDoubleTap = {
                        if (scale > 1f) {
                            scale = 1f
                            offset = Offset.Zero
                        } else {
                            onPreviousPage()
                        }
                    }
                )
            }
    ) {
        if (isLandscape) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
            ) {
                PdfPageImage(
                    pdfWrapper = pdfWrapper,
                    pageIndex = pageIndex,
                    scaleFactor = scale,
                    offset = offset,
                    isLandscape = true
                )
            }
        } else {
            Box(modifier = Modifier.fillMaxSize()) {
                PdfPageImage(
                    pdfWrapper = pdfWrapper,
                    pageIndex = pageIndex,
                    scaleFactor = scale,
                    offset = offset,
                    isLandscape = false
                )
            }
        }
    }
}

@Composable
fun PdfPageImage(
    pdfWrapper: PdfDocumentWrapper,
    pageIndex: Int,
    scaleFactor: Float,
    offset: Offset,
    isLandscape: Boolean,
    modifier: Modifier = Modifier
) {
    var bitmap by remember(pdfWrapper, pageIndex) { mutableStateOf<Bitmap?>(null) }

    LaunchedEffect(pdfWrapper, pageIndex) {
        withContext(Dispatchers.IO) {
            val renderedBitmap = pdfWrapper.renderPage(pageIndex, scale = 3)
            if (renderedBitmap != null) {
                bitmap = renderedBitmap
            }
        }
    }

    bitmap?.let { renderedBitmap ->
        Image(
            bitmap = renderedBitmap.asImageBitmap(),
            contentDescription = "Page ${pageIndex + 1}",
            contentScale = if (isLandscape) ContentScale.FillWidth else ContentScale.FillBounds,
            modifier = modifier
                .then(
                    if (isLandscape) {
                        Modifier
                            .fillMaxWidth()
                            .wrapContentHeight()
                    } else {
                        Modifier.fillMaxSize()
                    }
                )
                .graphicsLayer {
                    scaleX = scaleFactor
                    scaleY = scaleFactor
                    translationX = offset.x
                    translationY = offset.y
                }
        )
    }
}

suspend fun createPdfWrapperFromAssets(context: Context, fileName: String): PdfDocumentWrapper? =
    withContext(Dispatchers.IO) {
        try {
            val cacheFile = File(context.cacheDir, fileName)

            if (!cacheFile.exists()) {
                context.assets.open(fileName).use { inputStream ->
                    FileOutputStream(cacheFile).use { outputStream ->
                        inputStream.copyTo(outputStream)
                    }
                }
            }

            val fileDescriptor = ParcelFileDescriptor.open(
                cacheFile,
                ParcelFileDescriptor.MODE_READ_ONLY
            )

            val renderer = PdfRenderer(fileDescriptor)
            PdfDocumentWrapper(renderer, fileDescriptor)
        } catch (e: Exception) {
            e.printStackTrace()
            null
        }
    }