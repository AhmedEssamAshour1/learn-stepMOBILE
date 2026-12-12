package com.example.ui.components

import android.annotation.SuppressLint
import android.webkit.WebView
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.example.model.ExecutionResult
import com.example.model.SqlTableResult
import com.example.model.TrackId
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.StepLearnThemeTokens

/**
 * 100% offline live preview panel supporting:
 * - Sandboxed local WebView for HTML, CSS, JS, and fast Angular 22 simulation
 * - Native Android in-memory SQLite tables for Database/SQL
 * - Built-in C# interpreter console output
 */
@SuppressLint("SetJavaScriptEnabled")
@Composable
fun LivePreviewPane(
    trackId: TrackId,
    executionResult: ExecutionResult,
    modifier: Modifier = Modifier,
    webViewHeight: Dp = 290.dp
) {
    val extended = StepLearnThemeTokens.colors
    val headerTitle = when (trackId) {
        TrackId.HTML, TrackId.CSS -> "المعاينة الحية (WebView محلي)"
        TrackId.JS -> "وحدة التحكم والتنفيذ (JS)"
        TrackId.ANGULAR -> "محاكي Angular 22 المحلي"
        TrackId.DATABASE -> "نتائج SQLite المحلية (In-Memory)"
        TrackId.CSHARP -> "مخرجات مفسر C# المحلي"
    }

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(MaterialTheme.colorScheme.surfaceVariant)
                    .padding(horizontal = 12.dp, vertical = 9.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = headerTitle,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = extended.successContainer
                ) {
                    Text(
                        text = "محلي 100% دون إنترنت",
                        style = MaterialTheme.typography.labelSmall,
                        color = extended.success,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                    )
                }
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outline)

            val htmlDoc = executionResult.htmlDocument
            if (!htmlDoc.isNullOrBlank()) {
                AndroidView(
                    factory = { ctx ->
                        WebView(ctx).apply {
                            settings.javaScriptEnabled = true
                            settings.domStorageEnabled = false
                            settings.allowFileAccess = false
                            settings.allowContentAccess = false
                            settings.blockNetworkLoads = true
                        }
                    },
                    update = { webView ->
                        webView.loadDataWithBaseURL(
                            "https://steplearn.local/",
                            htmlDoc,
                            "text/html",
                            "UTF-8",
                            null
                        )
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(webViewHeight)
                        .testTag("workbench_webview_preview")
                )
            } else {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 200.dp)
                        .padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if (executionResult.errorMessage != null) {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = extended.educationalErrorContainer,
                            border = BorderStroke(1.dp, extended.educationalError.copy(alpha = 0.45f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = executionResult.errorMessage,
                                style = MaterialTheme.typography.bodySmall,
                                color = extended.educationalError,
                                modifier = Modifier.padding(10.dp)
                            )
                        }
                    }

                    executionResult.sqlTables.forEach { table ->
                        SqlResultTableView(table = table)
                    }

                    if (executionResult.consoleLines.isNotEmpty()) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = extended.codeSurface,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                                Column(
                                    modifier = Modifier.padding(12.dp),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    executionResult.consoleLines.forEach { line ->
                                        Text(
                                            text = "> $line",
                                            style = MaterialTheme.typography.bodySmall.copy(
                                                fontFamily = JetBrainsMonoFontFamily
                                            ),
                                            color = extended.codeAccent
                                        )
                                    }
                                }
                            }
                        }
                    }

                    if (executionResult.statusMessage.isNotBlank() &&
                        executionResult.errorMessage == null &&
                        executionResult.sqlTables.isEmpty() &&
                        executionResult.consoleLines.isEmpty()
                    ) {
                        Text(
                            text = executionResult.statusMessage,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }
}

/**
 * Draggable Material 3 Quick Peek Sheet to inspect live preview/output without losing editor scroll or cursor.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun QuickPeekPreviewSheet(
    trackId: TrackId,
    executionResult: ExecutionResult,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = false)
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface,
        modifier = Modifier.testTag("quick_peek_preview_sheet")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = "معاينة سريعة للنتيجة",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "اسحب للأسفل للعودة فورًا لموضع المؤشر في الكود",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = trackId.accentColor.copy(alpha = 0.16f)
                ) {
                    Text(
                        text = trackId.shortCode,
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontFamily = JetBrainsMonoFontFamily,
                            fontWeight = FontWeight.Bold
                        ),
                        color = trackId.accentColor,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            }

            LivePreviewPane(
                trackId = trackId,
                executionResult = executionResult,
                webViewHeight = 320.dp
            )

            Spacer(modifier = Modifier.height(12.dp))
        }
    }
}

@Composable
private fun SqlResultTableView(table: SqlTableResult) {
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = MaterialTheme.colorScheme.surfaceVariant,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState())
    ) {
        Column(modifier = Modifier.padding(8.dp)) {
            Row(
                modifier = Modifier
                    .background(MaterialTheme.colorScheme.primaryContainer, RoundedCornerShape(6.dp))
                    .padding(horizontal = 8.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                table.columns.forEach { col ->
                    Text(
                        text = col,
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontFamily = JetBrainsMonoFontFamily,
                            fontWeight = FontWeight.Bold
                        ),
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.widthIn(min = 84.dp)
                    )
                }
            }
            table.rows.forEachIndexed { rowIdx, row ->
                Row(
                    modifier = Modifier
                        .background(
                            if (rowIdx % 2 == 0) Color.Transparent else MaterialTheme.colorScheme.surface.copy(alpha = 0.4f)
                        )
                        .padding(horizontal = 8.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    row.forEach { cell ->
                        Text(
                            text = cell,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.widthIn(min = 84.dp)
                        )
                    }
                }
            }
        }
    }
}
