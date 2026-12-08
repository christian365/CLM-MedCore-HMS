package com.example.ui.screens

import android.annotation.SuppressLint
import android.graphics.Bitmap
import android.net.http.SslError
import android.webkit.SslErrorHandler
import android.webkit.WebChromeClient
import android.webkit.WebResourceError
import android.webkit.WebResourceRequest
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Contrast
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.GridOn
import androidx.compose.material.icons.rounded.InvertColors
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.MedicalInformation
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.SettingsEthernet
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Button
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.example.R
import com.example.data.local.RadiologyStudyEntity
import com.example.data.preferences.HmsConnectionConfig
import com.example.data.remote.HmsUrlValidator
import com.example.ui.components.ClinicalStatusPill
import com.example.ui.components.EcosystemHeaderBanner
import com.example.ui.components.toneForStatus
import com.example.ui.localization.labelsFor
import com.example.ui.theme.PacsDarkroom
import com.example.ui.theme.PacsOverlayText
import com.example.ui.theme.SkyLightBright
import com.example.ui.viewmodel.HmsUiState
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToInt

@Composable
fun RadiologyPortalScreen(
    uiState: HmsUiState,
    onStatusBadgeClick: () -> Unit,
    onLogout: () -> Unit,
    onSelectStudy: (String?) -> Unit,
    modifier: Modifier = Modifier
) {
    val activeStudy = uiState.radiologyStudies.firstOrNull { it.id == uiState.selectedStudyId }
    val labels = labelsFor(uiState.connectionConfig.appLanguage)

    if (activeStudy != null) {
        BackHandler { onSelectStudy(null) }
        RadiologyStudyViewer(
            study = activeStudy,
            config = uiState.connectionConfig,
            onBack = { onSelectStudy(null) },
            onOpenServerConfig = onStatusBadgeClick,
            modifier = modifier
        )
        return
    }

    var selectedModality by remember { mutableStateOf("All") }
    val modalities = listOf("All", "CR", "MR", "CT")

    val filteredStudies = uiState.radiologyStudies.filter {
        selectedModality == "All" || it.modality == selectedModality
    }

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
        modifier = modifier.fillMaxSize()
    ) {
        item {
            EcosystemHeaderBanner(
                title = labels.radiologyPortalTitle,
                subtitle = "Native DICOM Multi-Slice Viewport + OHIF WebView Wrapper",
                config = uiState.connectionConfig,
                currentUser = uiState.currentUser,
                onStatusBadgeClick = onStatusBadgeClick,
                onLogout = onLogout
            )
        }

        item {
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.horizontalScroll(rememberScrollState())
            ) {
                modalities.forEach { mod ->
                    FilterChip(
                        selected = selectedModality == mod,
                        onClick = { selectedModality = mod },
                        label = {
                            Text(
                                when (mod) {
                                    "CR" -> "X-Ray (CR)"
                                    "MR" -> "MRI (MR)"
                                    "CT" -> "CT Scan"
                                    else -> "All Studies"
                                }
                            )
                        },
                        modifier = Modifier.testTag("modality_filter_$mod")
                    )
                }
            }
        }

        items(filteredStudies, key = { it.id }) { study ->
            RadiologyStudyCard(
                study = study,
                onOpen = { onSelectStudy(study.id) }
            )
        }

        item { Spacer(modifier = Modifier.height(16.dp)) }
    }
}

@Composable
private fun RadiologyStudyCard(
    study: RadiologyStudyEntity,
    onOpen: () -> Unit
) {
    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.65f)),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onOpen)
            .testTag("radiology_study_${study.id}")
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp)
        ) {
            Image(
                painter = painterResource(id = drawableForStudy(study.drawableKey)),
                contentDescription = "${study.studyTitle} thumbnail",
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .size(76.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(PacsDarkroom)
            )
            Spacer(modifier = Modifier.width(14.dp))
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Surface(
                        color = MaterialTheme.colorScheme.primary,
                        shape = RoundedCornerShape(6.dp)
                    ) {
                        Text(
                            text = "${study.modality} • ${study.bodyPart}",
                            color = MaterialTheme.colorScheme.onPrimary,
                            style = MaterialTheme.typography.labelSmall,
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                        )
                    }
                    ClinicalStatusPill(label = study.status, tone = toneForStatus(study.status))
                }
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = study.studyTitle,
                    style = MaterialTheme.typography.titleMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "${study.patientName} (${study.mrn}) • ${study.accessionNumber}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = study.impression,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun RadiologyStudyViewer(
    study: RadiologyStudyEntity,
    config: HmsConnectionConfig,
    onBack: () -> Unit,
    onOpenServerConfig: () -> Unit,
    modifier: Modifier = Modifier
) {
    var viewerMode by remember { mutableIntStateOf(0) } // 0 = DICOM, 1 = OHIF Web, 2 = Report

    Column(modifier = modifier.fillMaxSize()) {
        Surface(
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 2.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("radiology_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = "Back to Radiology Worklist"
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = study.studyTitle,
                            style = MaterialTheme.typography.titleMedium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "${study.patientName} • ${study.accessionNumber} • ${study.modality}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    ClinicalStatusPill(label = study.status, tone = toneForStatus(study.status))
                }

                Spacer(modifier = Modifier.height(6.dp))
                val modeLabels = listOf("DICOM", "OHIF Web", "Report")
                SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                    modeLabels.forEachIndexed { idx, label ->
                        SegmentedButton(
                            selected = viewerMode == idx,
                            onClick = { viewerMode = idx },
                            shape = SegmentedButtonDefaults.itemShape(index = idx, count = modeLabels.size),
                            modifier = Modifier.testTag("radiology_mode_$idx")
                        ) {
                            Text(label, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                }
            }
        }

        when (viewerMode) {
            0 -> NativeDicomViewport(study = study, modifier = Modifier.weight(1f))
            1 -> OhifWebViewWrapper(
                study = study,
                config = config,
                onOpenServerConfig = onOpenServerConfig,
                onFallbackToNative = { viewerMode = 0 },
                modifier = Modifier.weight(1f)
            )
            2 -> RadiologyReportView(study = study, modifier = Modifier.weight(1f))
        }
    }
}

@Composable
private fun NativeDicomViewport(
    study: RadiologyStudyEntity,
    modifier: Modifier = Modifier
) {
    var scale by remember(study.id) { mutableFloatStateOf(1f) }
    var offset by remember(study.id) { mutableStateOf(Offset.Zero) }
    var contrast by remember(study.id) { mutableFloatStateOf(1.0f) }
    var brightness by remember(study.id) { mutableFloatStateOf(0f) }
    var invertFilm by remember(study.id) { mutableStateOf(false) }
    var showOverlayGrid by remember(study.id) { mutableStateOf(true) }
    // Keep continuous Float state so Slider never snaps back to 1 during slow drags
    var slicePosition by remember(study.id) { mutableFloatStateOf(1f) }

    val currentSlice = slicePosition.roundToInt().coerceIn(1, study.totalSlices)
    val sliceFraction = if (study.totalSlices > 1) {
        (currentSlice - 1).toFloat() / (study.totalSlices - 1).toFloat()
    } else {
        0f
    }
    val midDistance = abs(sliceFraction - 0.5f) * 2f

    // Anatomical cross-section progression per slice
    val sliceScaleMod = when (study.modality) {
        "MR" -> 1.05f - 0.30f * (midDistance * midDistance)
        "CT" -> 1.03f - 0.18f * (midDistance * midDistance)
        else -> if (currentSlice == 2) 0.94f else 1f
    }
    val sliceShiftY = when (study.modality) {
        "MR" -> (sliceFraction - 0.5f) * 26f
        "CT" -> (sliceFraction - 0.5f) * 22f
        else -> 0f
    }
    val sliceShiftX = if (study.modality == "CR" && currentSlice == 2) 18f else 0f
    val sliceContrastMod = when (study.modality) {
        "MR" -> 1f + (sliceFraction - 0.5f) * 0.24f
        "CT" -> 1f - (sliceFraction - 0.5f) * 0.20f
        else -> if (currentSlice == 2) 1.18f else 1f
    }
    val sliceBrightnessMod = when (study.modality) {
        "MR" -> -midDistance * 16f
        "CT" -> (sliceFraction - 0.5f) * 20f
        else -> if (currentSlice == 2) -10f else 0f
    }

    val zLocationMm = when (study.modality) {
        "MR" -> sliceFraction * 96f - 48f
        "CT" -> 120f - sliceFraction * 300f
        else -> 0f
    }
    val anatomicalPlaneLabel = when (study.modality) {
        "MR" -> when {
            sliceFraction < 0.25f -> "Inferior Skull Base / Cerebellum"
            sliceFraction < 0.55f -> "Mid-Ventricular / Basal Ganglia"
            sliceFraction < 0.80f -> "Corona Radiata / Centrum Semiovale"
            else -> "Superior Vertex / High Convexity"
        }
        "CT" -> when {
            sliceFraction < 0.25f -> "Subdiaphragmatic / Hepatic Dome"
            sliceFraction < 0.55f -> "Portal Venous / Renal Hilum"
            sliceFraction < 0.80f -> "Infrarenal / Mesenteric"
            else -> "Iliac Crest / Pelvic Inlet"
        }
        else -> if (currentSlice == 1) "PA Frontal Projection" else "Lateral / Oblique Contrast View"
    }

    val colorFilter = remember(contrast, brightness, invertFilm, sliceContrastMod, sliceBrightnessMod) {
        val effContrast = contrast * sliceContrastMod
        val effBrightness = brightness + sliceBrightnessMod
        val c = if (invertFilm) -effContrast else effContrast
        val b = if (invertFilm) 255f - effBrightness else effBrightness
        val matrix = ColorMatrix(
            floatArrayOf(
                c, 0f, 0f, 0f, b,
                0f, c, 0f, 0f, b,
                0f, 0f, c, 0f, b,
                0f, 0f, 0f, 1f, 0f
            )
        )
        ColorFilter.colorMatrix(matrix)
    }

    val chipColors = FilterChipDefaults.filterChipColors(
        containerColor = Color(0xFF101C2B),
        labelColor = Color(0xFFE2E8F0),
        iconColor = SkyLightBright,
        selectedContainerColor = Color(0xFF0C4A6E),
        selectedLabelColor = Color.White,
        selectedLeadingIconColor = SkyLightBright
    )

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(PacsDarkroom)
            .verticalScroll(rememberScrollState())
            .padding(14.dp)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(1f)
                .clip(RoundedCornerShape(16.dp))
                .background(Color.Black)
                .pointerInput(study.id) {
                    detectTransformGestures { _, pan, zoom, _ ->
                        val newScale = (scale * zoom).coerceIn(1f, 4.5f)
                        scale = newScale
                        offset = if (newScale > 1f) {
                            Offset(
                                x = (offset.x + pan.x).coerceIn(-380f, 380f),
                                y = (offset.y + pan.y).coerceIn(-380f, 380f)
                            )
                        } else {
                            Offset.Zero
                        }
                    }
                }
                .testTag("native_dicom_canvas")
        ) {
            Image(
                painter = painterResource(id = drawableForStudy(study.drawableKey)),
                contentDescription = "DICOM scan slice $currentSlice for ${study.studyTitle}",
                contentScale = ContentScale.Fit,
                colorFilter = colorFilter,
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        val totalScale = scale * sliceScaleMod
                        scaleX = totalScale
                        scaleY = totalScale
                        translationX = offset.x + sliceShiftX
                        translationY = offset.y + sliceShiftY
                        if (study.modality == "CR" && currentSlice == 2) {
                            rotationY = 18f
                        }
                    }
            )

            if (showOverlayGrid) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val cx = size.width / 2f
                    val cy = size.height / 2f
                    val crosshairLen = 28.dp.toPx()
                    drawLine(
                        color = PacsOverlayText.copy(alpha = 0.55f),
                        start = Offset(cx - crosshairLen, cy),
                        end = Offset(cx + crosshairLen, cy),
                        strokeWidth = 1.5f
                    )
                    drawLine(
                        color = PacsOverlayText.copy(alpha = 0.55f),
                        start = Offset(cx, cy - crosshairLen),
                        end = Offset(cx, cy + crosshairLen),
                        strokeWidth = 1.5f
                    )

                    // Right-side calibration ruler
                    val rx = size.width - 18.dp.toPx()
                    val rTop = size.height * 0.20f
                    val rBottom = size.height * 0.68f
                    drawLine(
                        color = PacsOverlayText.copy(alpha = 0.7f),
                        start = Offset(rx, rTop),
                        end = Offset(rx, rBottom),
                        strokeWidth = 2f
                    )
                    for (i in 0..5) {
                        val ty = rTop + ((rBottom - rTop) / 5f) * i
                        drawLine(
                            color = PacsOverlayText.copy(alpha = 0.7f),
                            start = Offset(rx - 8.dp.toPx(), ty),
                            end = Offset(rx, ty),
                            strokeWidth = 2f
                        )
                    }

                    // Bottom-right Scout Slice-Plane Indicator for multi-slice CT/MR
                    if (study.totalSlices > 1) {
                        val boxW = 42.dp.toPx()
                        val boxH = 54.dp.toPx()
                        val boxLeft = size.width - boxW - 12.dp.toPx()
                        val boxTop = size.height - boxH - 28.dp.toPx()
                        drawRoundRect(
                            color = Color.Black.copy(alpha = 0.65f),
                            topLeft = Offset(boxLeft, boxTop),
                            size = Size(boxW, boxH),
                            cornerRadius = CornerRadius(6.dp.toPx(), 6.dp.toPx())
                        )
                        drawRoundRect(
                            color = PacsOverlayText.copy(alpha = 0.45f),
                            topLeft = Offset(boxLeft, boxTop),
                            size = Size(boxW, boxH),
                            cornerRadius = CornerRadius(6.dp.toPx(), 6.dp.toPx()),
                            style = Stroke(width = 1.dp.toPx())
                        )
                        // Stylized anatomy outline inside scout box
                        drawOval(
                            color = Color.White.copy(alpha = 0.35f),
                            topLeft = Offset(boxLeft + 9.dp.toPx(), boxTop + 7.dp.toPx()),
                            size = Size(boxW - 18.dp.toPx(), boxH - 14.dp.toPx()),
                            style = Stroke(width = 1.2.dp.toPx())
                        )
                        // Active slice horizontal laser line (bottom-to-top for MR, top-to-bottom for CT)
                        val lineRatio = if (study.modality == "MR") 1f - sliceFraction else sliceFraction
                        val lineY = boxTop + 8.dp.toPx() + lineRatio * (boxH - 16.dp.toPx())
                        drawLine(
                            color = SkyLightBright,
                            start = Offset(boxLeft + 3.dp.toPx(), lineY),
                            end = Offset(boxLeft + boxW - 3.dp.toPx(), lineY),
                            strokeWidth = 2.2.dp.toPx()
                        )
                    }
                }
            }

            // DICOM Top-Left Metadata HUD
            Column(
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(12.dp)
            ) {
                Text(
                    text = study.patientName.uppercase(),
                    color = PacsOverlayText,
                    style = MaterialTheme.typography.labelSmall
                )
                Text(
                    text = "${study.mrn} • ${study.modality}",
                    color = Color.White.copy(alpha = 0.85f),
                    style = MaterialTheme.typography.labelSmall
                )
                Text(
                    text = anatomicalPlaneLabel,
                    color = SkyLightBright,
                    style = MaterialTheme.typography.labelSmall
                )
            }

            // DICOM Top-Right Zoom & Slice HUD
            Column(
                horizontalAlignment = Alignment.End,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(12.dp)
            ) {
                Text(
                    text = "IMG $currentSlice/${study.totalSlices}",
                    color = PacsOverlayText,
                    style = MaterialTheme.typography.labelSmall,
                    modifier = Modifier.testTag("dicom_slice_hud")
                )
                if (study.modality != "CR") {
                    Text(
                        text = String.format(Locale.US, "Z %+.1f mm", zLocationMm),
                        color = SkyLightBright,
                        style = MaterialTheme.typography.labelSmall
                    )
                }
                Text(
                    text = String.format(Locale.US, "ZOOM %.1fx", scale),
                    color = Color.White.copy(alpha = 0.85f),
                    style = MaterialTheme.typography.labelSmall
                )
            }

            // DICOM Bottom-Left Technical HUD
            Text(
                text = "WW ${(contrast * 400).roundToInt()} • WL ${(brightness + 40).roundToInt()} • ${study.technicalParams}",
                color = Color.White.copy(alpha = 0.78f),
                style = MaterialTheme.typography.labelSmall,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(12.dp)
            )
        }

        Spacer(modifier = Modifier.height(14.dp))

        // Quick Toolbar Row
        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
        ) {
            FilterChip(
                selected = invertFilm,
                onClick = { invertFilm = !invertFilm },
                colors = chipColors,
                label = { Text("Invert") },
                leadingIcon = { Icon(Icons.Rounded.InvertColors, contentDescription = null, modifier = Modifier.size(16.dp)) },
                modifier = Modifier.testTag("dicom_invert_toggle")
            )
            FilterChip(
                selected = showOverlayGrid,
                onClick = { showOverlayGrid = !showOverlayGrid },
                colors = chipColors,
                label = { Text("HUD Grid") },
                leadingIcon = { Icon(Icons.Rounded.GridOn, contentDescription = null, modifier = Modifier.size(16.dp)) }
            )
            FilterChip(
                selected = contrast > 1.25f,
                onClick = {
                    contrast = 1.35f
                    brightness = -20f
                },
                colors = chipColors,
                label = { Text("Bone/Detail") },
                leadingIcon = { Icon(Icons.Rounded.Contrast, contentDescription = null, modifier = Modifier.size(16.dp)) }
            )
            FilterChip(
                selected = false,
                onClick = {
                    scale = 1f
                    offset = Offset.Zero
                    contrast = 1f
                    brightness = 0f
                    invertFilm = false
                    slicePosition = 1f
                },
                colors = chipColors,
                label = { Text("Reset") },
                leadingIcon = { Icon(Icons.Rounded.RestartAlt, contentDescription = null, modifier = Modifier.size(16.dp)) },
                modifier = Modifier.testTag("dicom_reset_button")
            )
        }

        Spacer(modifier = Modifier.height(10.dp))

        // Multi-Slice Stack Scrubber + Prev/Next Buttons
        if (study.totalSlices > 1) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Series Slice Stack", color = Color.White, style = MaterialTheme.typography.labelLarge)
                Text(
                    "Slice $currentSlice of ${study.totalSlices}",
                    color = SkyLightBright,
                    style = MaterialTheme.typography.labelMedium,
                    modifier = Modifier.testTag("dicom_slice_counter")
                )
            }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                IconButton(
                    onClick = {
                        slicePosition = (currentSlice - 1).coerceAtLeast(1).toFloat()
                    },
                    enabled = currentSlice > 1,
                    modifier = Modifier.testTag("dicom_prev_slice")
                ) {
                    Icon(
                        Icons.Rounded.ChevronLeft,
                        contentDescription = "Previous slice",
                        tint = if (currentSlice > 1) SkyLightBright else Color.Gray
                    )
                }
                Slider(
                    value = slicePosition,
                    onValueChange = { slicePosition = it.coerceIn(1f, study.totalSlices.toFloat()) },
                    valueRange = 1f..study.totalSlices.toFloat(),
                    colors = SliderDefaults.colors(
                        thumbColor = SkyLightBright,
                        activeTrackColor = SkyLightBright,
                        inactiveTrackColor = Color(0xFF1E3A5F)
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("dicom_slice_slider")
                )
                IconButton(
                    onClick = {
                        slicePosition = (currentSlice + 1).coerceAtMost(study.totalSlices).toFloat()
                    },
                    enabled = currentSlice < study.totalSlices,
                    modifier = Modifier.testTag("dicom_next_slice")
                ) {
                    Icon(
                        Icons.Rounded.ChevronRight,
                        contentDescription = "Next slice",
                        tint = if (currentSlice < study.totalSlices) SkyLightBright else Color.Gray
                    )
                }
            }
        }

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("Window Contrast (WW)", color = Color.White, style = MaterialTheme.typography.labelLarge)
            Text(
                "${(contrast * 400).roundToInt()}",
                color = SkyLightBright,
                style = MaterialTheme.typography.labelMedium
            )
        }
        Slider(
            value = contrast,
            onValueChange = { contrast = it },
            valueRange = 0.5f..2.2f,
            colors = SliderDefaults.colors(
                thumbColor = SkyLightBright,
                activeTrackColor = SkyLightBright,
                inactiveTrackColor = Color(0xFF1E3A5F)
            )
        )

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("Window Level (WL)", color = Color.White, style = MaterialTheme.typography.labelLarge)
            Text(
                "${(brightness + 40).roundToInt()}",
                color = SkyLightBright,
                style = MaterialTheme.typography.labelMedium
            )
        }
        Slider(
            value = brightness,
            onValueChange = { brightness = it },
            valueRange = -90f..90f,
            colors = SliderDefaults.colors(
                thumbColor = SkyLightBright,
                activeTrackColor = SkyLightBright,
                inactiveTrackColor = Color(0xFF1E3A5F)
            )
        )
    }
}

@SuppressLint("SetJavaScriptEnabled")
@Composable
private fun OhifWebViewWrapper(
    study: RadiologyStudyEntity,
    config: HmsConnectionConfig,
    onOpenServerConfig: () -> Unit,
    onFallbackToNative: () -> Unit,
    modifier: Modifier = Modifier
) {
    val targetUrl = remember(config, study.studyInstanceUid) {
        config.buildOhifStudyUrl(study.studyInstanceUid)
    }
    val isSafeUrl = remember(targetUrl) { HmsUrlValidator.isSafeWebUrl(targetUrl) }

    var loadingProgress by remember { mutableIntStateOf(0) }
    var loadError by remember { mutableStateOf<String?>(null) }
    var webViewRef by remember { mutableStateOf<WebView?>(null) }

    DisposableEffect(Unit) {
        onDispose {
            webViewRef?.destroy()
        }
    }

    Column(modifier = modifier.fillMaxSize()) {
        Surface(
            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 6.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Lock,
                    contentDescription = null,
                    tint = if (config.useHttps) SkyLightBright else MaterialTheme.colorScheme.error,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = targetUrl,
                    style = MaterialTheme.typography.labelSmall,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                IconButton(
                    onClick = {
                        loadError = null
                        webViewRef?.reload()
                    },
                    modifier = Modifier.testTag("ohif_reload_button")
                ) {
                    Icon(Icons.Rounded.Refresh, contentDescription = "Reload OHIF Viewer")
                }
                IconButton(
                    onClick = onOpenServerConfig,
                    modifier = Modifier.testTag("ohif_server_config_button")
                ) {
                    Icon(Icons.Rounded.SettingsEthernet, contentDescription = "HMS Link Admin Settings")
                }
            }
        }

        if (loadingProgress in 1..99) {
            LinearProgressIndicator(
                progress = { loadingProgress / 100f },
                modifier = Modifier.fillMaxWidth()
            )
        }

        if (!isSafeUrl || !config.useHttps || loadError != null) {
            Surface(
                color = MaterialTheme.colorScheme.surface,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(20.dp)
            ) {
                Column(
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.fillMaxSize()
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Language,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.secondary,
                        modifier = Modifier.size(48.dp)
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    Text(
                        text = "OHIF Viewer Endpoint Ready",
                        style = MaterialTheme.typography.titleLarge
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = when {
                            !isSafeUrl -> "Configured OHIF URL is invalid. Ask an Administrator to update it in the Admin Portal."
                            !config.useHttps -> "HTTPS/TLS is disabled. Ask an Administrator to enable HTTPS in the Admin Portal."
                            else -> "Could not reach ${config.ohifHost}:${config.ohifPort} (${loadError}). Once your HMS & OHIF server ports are online, this WebView loads StudyInstanceUIDs=${study.studyInstanceUid.take(24)}..."
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(16.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        OutlinedButton(onClick = onOpenServerConfig) {
                            Text("Admin HMS Link")
                        }
                        Button(onClick = onFallbackToNative) {
                            Text("Use Native DICOM")
                        }
                    }
                }
            }
        } else {
            AndroidView(
                factory = { ctx ->
                    WebView(ctx).apply {
                        settings.javaScriptEnabled = true
                        settings.domStorageEnabled = true
                        settings.allowFileAccess = false
                        settings.allowContentAccess = false
                        settings.mixedContentMode = WebSettings.MIXED_CONTENT_NEVER_ALLOW
                        settings.useWideViewPort = true
                        settings.loadWithOverviewMode = true
                        webChromeClient = object : WebChromeClient() {
                            override fun onProgressChanged(view: WebView?, newProgress: Int) {
                                loadingProgress = newProgress
                            }
                        }
                        webViewClient = object : WebViewClient() {
                            override fun shouldOverrideUrlLoading(
                                view: WebView?,
                                request: WebResourceRequest?
                            ): Boolean {
                                val reqUrl = request?.url?.toString() ?: return true
                                return !HmsUrlValidator.isSafeWebUrl(reqUrl)
                            }

                            override fun onPageStarted(view: WebView?, url: String?, favicon: Bitmap?) {
                                loadError = null
                            }

                            override fun onReceivedError(
                                view: WebView?,
                                request: WebResourceRequest?,
                                error: WebResourceError?
                            ) {
                                if (request?.isForMainFrame == true) {
                                    loadError = error?.description?.toString() ?: "Server unreachable"
                                }
                            }

                            override fun onReceivedSslError(
                                view: WebView?,
                                handler: SslErrorHandler?,
                                error: SslError?
                            ) {
                                handler?.cancel()
                                loadError = "TLS certificate validation failed"
                            }
                        }
                        loadUrl(targetUrl)
                        webViewRef = this
                    }
                },
                update = { view ->
                    if (view.url != targetUrl) {
                        view.loadUrl(targetUrl)
                    }
                },
                modifier = Modifier
                    .fillMaxSize()
                    .testTag("ohif_webview")
            )
        }
    }
}

@Composable
private fun RadiologyReportView(
    study: RadiologyStudyEntity,
    modifier: Modifier = Modifier
) {
    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
        modifier = modifier.fillMaxSize()
    ) {
        item {
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.65f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            Icons.Rounded.MedicalInformation,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.secondary
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("DICOM Study Metadata", style = MaterialTheme.typography.titleMedium)
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    ReportMetaRow("Patient", "${study.patientName} (${study.mrn})")
                    ReportMetaRow("Accession #", study.accessionNumber)
                    ReportMetaRow("Modality", "${study.modality} • ${study.bodyPart}")
                    ReportMetaRow("Study UID", study.studyInstanceUid)
                    ReportMetaRow("Referring MD", study.referringPhysician)
                    ReportMetaRow("Acquisition", study.technicalParams)
                }
            }
        }

        item {
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.65f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            Icons.Rounded.Description,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Diagnostic Findings", style = MaterialTheme.typography.titleMedium)
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = study.findings,
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(modifier = Modifier.height(14.dp))
                    Text("Impression", style = MaterialTheme.typography.titleMedium)
                    Spacer(modifier = Modifier.height(6.dp))
                    Surface(
                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = study.impression,
                            style = MaterialTheme.typography.bodyLarge,
                            fontWeight = FontWeight.Medium,
                            modifier = Modifier.padding(12.dp)
                        )
                    }
                    Spacer(modifier = Modifier.height(14.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            Icons.Rounded.VerifiedUser,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.secondary,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "Electronically Signed by ${study.radiologistName} (${study.status})",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ReportMetaRow(label: String, value: String) {
    Row(
        horizontalArrangement = Arrangement.SpaceBetween,
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 3.dp)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.width(104.dp)
        )
        Text(
            text = value,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f)
        )
    }
}

private fun drawableForStudy(key: String): Int = when (key) {
    "brain_mri" -> R.drawable.img_radiology_brain_mri_1796761496608
    "abdomen_ct" -> R.drawable.img_radiology_abdomen_ct_1796761496849
    else -> R.drawable.img_radiology_chest_xray_1796761495937
}
