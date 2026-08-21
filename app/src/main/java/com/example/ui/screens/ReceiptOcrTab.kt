package com.example.ui.screens
import androidx.compose.ui.text.style.TextOverflow

import android.Manifest
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.*
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import coil.compose.AsyncImage
import com.example.data.TransactionType
import com.example.engine.*
import com.example.ui.components.MetricCard
import com.example.ui.components.MetricCardWithProgress
import com.example.ui.components.AddSplitBillDialog
import com.example.ui.components.CameraScanDialog
import com.example.ui.theme.*
import com.example.viewmodel.MainViewModel
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ReceiptOcrTab(
    viewModel: MainViewModel,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val metrics by viewModel.dashboardMetrics.collectAsState()
    var showLiveCameraDialog by remember { mutableStateOf(false) }
    var showSplitDialog by remember { mutableStateOf(false) }
    var capturedBitmap by remember { mutableStateOf<Bitmap?>(null) }
    var selectedImageUri by remember { mutableStateOf<Uri?>(null) }
    var isImageProcessing by remember { mutableStateOf(false) }
    var showRawTextExpanded by remember { mutableStateOf(false) }

    var selectedSample by remember { mutableStateOf<SampleReceipt?>(OcrEngine.sampleReceipts.firstOrNull()) }
    var rawReceiptText by remember { mutableStateOf(OcrEngine.sampleReceipts.firstOrNull()?.ocrText ?: "") }
    var selectedCurrency by remember { mutableStateOf("INR") }
    var customCurrencyExpanded by remember { mutableStateOf(false) }

    // Parsed State
    var scanResult by remember {
        mutableStateOf<ReceiptScanResult?>(
            OcrEngine.parseReceiptText(rawReceiptText, "INR")
        )
    }

    // Editable overrides
    var editableMerchant by remember { mutableStateOf("") }
    var editableAmount by remember { mutableStateOf("") }
    var editableCategory by remember { mutableStateOf("Food") }
    var editablePaymentSource by remember { mutableStateOf("Google Pay UPI") }
    var editableIsExpense by remember { mutableStateOf(true) }

    fun applyExtractedText(text: String, bitmap: Bitmap? = null, uri: Uri? = null) {
        rawReceiptText = text
        capturedBitmap = bitmap
        selectedImageUri = uri
        selectedSample = null
        val res = OcrEngine.parseReceiptText(text, if (text.contains("$")) "USD" else "INR")
        scanResult = res
        selectedCurrency = res.originalCurrency
        editableMerchant = res.merchantName
        editableAmount = if (res.totalAmount > 0) res.totalAmount.toString() else ""
        editableCategory = res.category
        editablePaymentSource = res.paymentSource
        editableIsExpense = res.isExpense
    }

    // Direct Native Camera Snapshot Launcher
    val directCameraLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicturePreview()
    ) { bitmap: Bitmap? ->
        if (bitmap != null) {
            isImageProcessing = true
            OcrImageProcessor.processBitmap(
                bitmap = bitmap,
                onSuccess = { text ->
                    isImageProcessing = false
                    applyExtractedText(text, bitmap, null)
                    Toast.makeText(context, "✅ Bill scanned & details extracted!", Toast.LENGTH_SHORT).show()
                },
                onError = { e ->
                    isImageProcessing = false
                    Toast.makeText(context, "OCR Error: ${e.message}", Toast.LENGTH_SHORT).show()
                }
            )
        }
    }

    // Camera Permission Launcher for direct camera
    val cameraPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { isGranted ->
        if (isGranted) {
            directCameraLauncher.launch(null)
        } else {
            Toast.makeText(context, "Camera permission required to take photo", Toast.LENGTH_SHORT).show()
        }
    }

    // Direct Screenshot & Gallery Picker
    val galleryLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        if (uri != null) {
            isImageProcessing = true
            OcrImageProcessor.processUri(
                context = context,
                uri = uri,
                onSuccess = { text ->
                    isImageProcessing = false
                    applyExtractedText(text, null, uri)
                    Toast.makeText(context, "✅ Screenshot details extracted successfully!", Toast.LENGTH_SHORT).show()
                },
                onError = { e ->
                    isImageProcessing = false
                    Toast.makeText(context, "OCR Error: ${e.message}", Toast.LENGTH_SHORT).show()
                }
            )
        }
    }

    LaunchedEffect(selectedSample) {
        selectedSample?.let { sample ->
            rawReceiptText = sample.ocrText
            selectedCurrency = sample.originalCurrency
            val res = OcrEngine.parseReceiptText(sample.ocrText, sample.originalCurrency)
            scanResult = res
            editableMerchant = res.merchantName
            editableAmount = res.totalAmount.toString()
            editableCategory = res.category
            editablePaymentSource = res.paymentSource
            editableIsExpense = res.isExpense
        }
    }

    if (showLiveCameraDialog) {
        CameraScanDialog(
            onDismiss = { showLiveCameraDialog = false },
            onReceiptTextExtracted = { extractedText, bitmap ->
                applyExtractedText(extractedText, bitmap, null)
                Toast.makeText(context, "✅ Receipt scanned successfully!", Toast.LENGTH_SHORT).show()
            }
        )
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
        contentPadding = PaddingValues(top = 8.dp, bottom = 90.dp)
    ) {
        // Receipt OCR Header Metrics
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                MetricCard(
                    title = "Receipts Scanned",
                    value = "12",
                    subtitle = "This Month",
                    icon = Icons.Default.DocumentScanner,
                    iconColor = NeonCyan,
                    iconBg = NeonCyanContainer,
                    modifier = Modifier.weight(1f)
                )

                MetricCard(
                    title = "Scan Accuracy",
                    value = "98.5%",
                    subtitle = "AI Engine Confidence",
                    icon = Icons.Default.VerifiedUser,
                    iconColor = EmeraldGreen,
                    iconBg = EmeraldGreenContainer,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        // Hero Scan Card
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = DarkSurface),
                shape = RoundedCornerShape(18.dp),
                border = CardDefaults.outlinedCardBorder().copy(brush = androidx.compose.ui.graphics.SolidColor(NeonCyan))
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(38.dp)
                                    .clip(CircleShape)
                                    .background(NeonCyanContainer),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.DocumentScanner,
                                    contentDescription = null,
                                    tint = NeonCyanLight,
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                            Column {
                                Text(
                                    text = "Scan Bill & Screenshot",
                                    color = TextPrimary,
                                    fontSize = 16.sp,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = "AI-powered instant OCR extraction",
                                    color = TextSecondary,
                                    fontSize = 11.sp
                                )
                            }
                        }

                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .background(EmeraldGreenContainer)
                                .padding(horizontal = 8.dp, vertical = 3.dp)
                        ) {
                            Text(
                                text = "ON-DEVICE AI",
                                color = EmeraldGreenLight,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }

                    Text(
                        text = "Take a photo of any paper receipt or select a UPI / Banking screenshot (Google Pay, PhonePe, Paytm, HDFC, SBI) to auto-extract transaction details clearly.",
                        color = TextSecondary,
                        fontSize = 12.sp,
                        lineHeight = 16.sp
                    )

                    // Primary 2 Big Action Buttons: Open Camera & Upload Screenshot
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        // 1. Direct Open Camera Button
                        Button(
                            onClick = {
                                val hasCam = ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED
                                if (hasCam) {
                                    directCameraLauncher.launch(null)
                                } else {
                                    cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
                                }
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = EmeraldGreen),
                            shape = RoundedCornerShape(12.dp),
                            contentPadding = PaddingValues(horizontal = 8.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("direct_open_camera_btn")
                        ) {
                            Icon(
                                imageVector = Icons.Default.CameraAlt,
                                contentDescription = null,
                                tint = DarkBg,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(4.dp))
                            Text(
                                text = "Camera",
                                color = DarkBg,
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        // 2. Select Screenshot / Gallery Image Button
                        Button(
                            onClick = { galleryLauncher.launch("image/*") },
                            colors = ButtonDefaults.buttonColors(containerColor = NeonCyan),
                            shape = RoundedCornerShape(12.dp),
                            contentPadding = PaddingValues(horizontal = 8.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("upload_screenshot_btn")
                        ) {
                            Icon(
                                imageVector = Icons.Default.PhotoLibrary,
                                contentDescription = null,
                                tint = DarkBg,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(4.dp))
                            Text(
                                text = "Screenshot",
                                color = DarkBg,
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    // Optional Live Viewfinder Scanner link
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { showLiveCameraDialog = true }
                            .padding(vertical = 2.dp),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Default.CenterFocusStrong,
                            contentDescription = null,
                            tint = TextMuted,
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = "Or open Live Viewfinder Overlay Scanner",
                            color = TextMuted,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Medium
                        )
                    }

                    // Loading State
                    if (isImageProcessing) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(8.dp))
                                .background(DarkSurfaceVariant)
                                .padding(12.dp)
                        ) {
                            CircularProgressIndicator(modifier = Modifier.size(20.dp), color = NeonCyan, strokeWidth = 2.dp)
                            Text("Reading screenshot & parsing transaction details...", color = NeonCyanLight, fontSize = 12.sp, fontWeight = FontWeight.Medium)
                        }
                    }

                    // Scanned Image Preview Thumbnail
                    if (capturedBitmap != null || selectedImageUri != null) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .background(DarkSurfaceVariant)
                                .border(1.dp, EmeraldGreen, RoundedCornerShape(10.dp))
                                .padding(10.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    if (capturedBitmap != null) {
                                        Image(
                                            bitmap = capturedBitmap!!.asImageBitmap(),
                                            contentDescription = "Image Preview",
                                            modifier = Modifier
                                                .size(54.dp)
                                                .clip(RoundedCornerShape(6.dp)),
                                            contentScale = ContentScale.Crop
                                        )
                                    } else if (selectedImageUri != null) {
                                        AsyncImage(
                                            model = selectedImageUri,
                                            contentDescription = "Image Preview",
                                            modifier = Modifier
                                                .size(54.dp)
                                                .clip(RoundedCornerShape(6.dp)),
                                            contentScale = ContentScale.Crop
                                        )
                                    }

                                    Column {
                                        Text("Attached Image / Screenshot", color = TextPrimary, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                        Text("Details extracted & displayed clearly below", color = EmeraldGreenLight, fontSize = 11.sp)
                                    }
                                }

                                IconButton(
                                    onClick = {
                                        capturedBitmap = null
                                        selectedImageUri = null
                                    },
                                    modifier = Modifier.size(32.dp)
                                ) {
                                    Icon(Icons.Default.Close, contentDescription = "Clear", tint = TextMuted, modifier = Modifier.size(16.dp))
                                }
                            }
                        }
                    }

                    // Sample Screenshots & Receipts Chips
                    Divider(color = DarkBorder, thickness = 1.dp)
                    Text(
                        text = "Or preview sample UPI screenshots / bills:",
                        color = TextMuted,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Medium
                    )

                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        items(OcrEngine.sampleReceipts) { sample ->
                            val isSelected = selectedSample?.id == sample.id
                            FilterChip(
                                selected = isSelected,
                                onClick = {
                                    capturedBitmap = null
                                    selectedImageUri = null
                                    selectedSample = sample
                                },
                                label = {
                                    Text(
                                        text = "${if (sample.isScreenshot) "📱 " else "🧾 "}${sample.title} (₹${sample.originalAmount.toInt()})",
                                        fontSize = 11.sp
                                    )
                                },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = NeonCyanContainer,
                                    selectedLabelColor = NeonCyanLight,
                                    containerColor = DarkSurfaceVariant,
                                    labelColor = TextPrimary
                                )
                            )
                        }
                    }
                }
            }
        }

        // Extracted Transaction Details Breakdown Card (HIGH CONTRAST & CRYSTAL CLEAR)
        val currentScan = scanResult
        if (currentScan != null) {
            item {
                val rate = OcrEngine.getRate(selectedCurrency)
                val totalOriginal = editableAmount.toDoubleOrNull() ?: currentScan.totalAmount
                val convertedInr = totalOriginal * rate

                Card(
                    colors = CardDefaults.cardColors(containerColor = DarkSurfaceVariant),
                    shape = RoundedCornerShape(18.dp),
                    border = CardDefaults.outlinedCardBorder().copy(brush = androidx.compose.ui.graphics.SolidColor(EmeraldGreen))
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        // Header with Type Tag & Confidence
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(6.dp))
                                        .background(if (editableIsExpense) CoralRed.copy(alpha = 0.2f) else EmeraldGreenContainer)
                                        .padding(horizontal = 8.dp, vertical = 3.dp)
                                ) {
                                    Text(
                                        text = if (editableIsExpense) "DEBIT / KHARCHA" else "CREDIT / AAMDANI",
                                        color = if (editableIsExpense) CoralRed else EmeraldGreenLight,
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }

                                if (currentScan.isScreenshot) {
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(6.dp))
                                            .background(NeonCyanContainer)
                                            .padding(horizontal = 6.dp, vertical = 3.dp)
                                    ) {
                                        Text(
                                            text = "UPI SCREENSHOT",
                                            color = NeonCyanLight,
                                            fontSize = 9.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }
                            }

                            Text(
                                text = "Confidence: ${currentScan.confidence}%",
                                color = EmeraldGreenLight,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }

                        // Big High-Contrast Amount Box
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .background(DarkBg)
                                .border(1.dp, GlassBorder, RoundedCornerShape(14.dp))
                                .padding(16.dp)
                        ) {
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text(
                                    text = if (editableIsExpense) "Amount Paid (Kharcha)" else "Amount Received (Aamdani)",
                                    color = TextSecondary,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Medium
                                )
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "₹${String.format(Locale.ENGLISH, "%,.2f", convertedInr)}",
                                        color = if (editableIsExpense) TextPrimary else EmeraldGreenLight,
                                        fontSize = 28.sp,
                                        fontWeight = FontWeight.Black
                                    )

                                    if (selectedCurrency != "INR") {
                                        Text(
                                            text = "($selectedCurrency ${String.format(Locale.ENGLISH, "%,.2f", totalOriginal)})",
                                            color = WarningAmber,
                                            fontSize = 13.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }
                            }
                        }

                        // Structured Extracted Information Table
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(DarkSurface)
                                .border(1.dp, DarkBorder, RoundedCornerShape(12.dp))
                                .padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            // Paid To / Merchant
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("Paid To / Store:", color = TextSecondary, fontSize = 12.sp)
                                Text(
                                    text = editableMerchant.ifBlank { "Unidentified" },
                                    color = TextPrimary,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }

                            Divider(color = DarkBorder, thickness = 0.5.dp)

                            // App / Bank Source
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("Payment Source:", color = TextSecondary, fontSize = 12.sp)
                                Text(
                                    text = editablePaymentSource,
                                    color = NeonCyanLight,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }

                            // UPI Ref ID if found
                            if (currentScan.upiRefId.isNotBlank()) {
                                Divider(color = DarkBorder, thickness = 0.5.dp)
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text("UPI Ref / UTR:", color = TextSecondary, fontSize = 12.sp)
                                    Text(
                                        text = currentScan.upiRefId,
                                        color = TextPrimary,
                                        fontSize = 11.sp,
                                        fontFamily = FontFamily.Monospace,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }

                            Divider(color = DarkBorder, thickness = 0.5.dp)

                            // Date & Time
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("Date & Time:", color = TextSecondary, fontSize = 12.sp)
                                Text(
                                    text = "${currentScan.date} ${currentScan.time}".trim(),
                                    color = TextPrimary,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Medium
                                )
                            }

                            Divider(color = DarkBorder, thickness = 0.5.dp)

                            // Category
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("Category:", color = TextSecondary, fontSize = 12.sp)
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(6.dp))
                                        .background(DarkSurfaceVariant)
                                        .padding(horizontal = 8.dp, vertical = 2.dp)
                                ) {
                                    Text(
                                        text = editableCategory,
                                        color = EmeraldGreenLight,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }

                        // Editable Quick Adjustments
                        Text(
                            text = "Edit / Customize Details:",
                            color = TextSecondary,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold
                        )

                        OutlinedTextField(
                            value = editableMerchant,
                            onValueChange = { editableMerchant = it },
                            label = { Text("Merchant / Person Name") },
                            modifier = Modifier.fillMaxWidth(),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = NeonCyan,
                                unfocusedBorderColor = DarkBorder,
                                focusedTextColor = TextPrimary,
                                unfocusedTextColor = TextPrimary
                            ),
                            shape = RoundedCornerShape(10.dp)
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedTextField(
                                value = editableAmount,
                                onValueChange = { editableAmount = it },
                                label = { Text("Amount (₹)") },
                                modifier = Modifier.weight(1f),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedBorderColor = NeonCyan,
                                    unfocusedBorderColor = DarkBorder,
                                    focusedTextColor = TextPrimary,
                                    unfocusedTextColor = TextPrimary
                                ),
                                shape = RoundedCornerShape(10.dp)
                            )

                            OutlinedTextField(
                                value = editableCategory,
                                onValueChange = { editableCategory = it },
                                label = { Text("Category") },
                                modifier = Modifier.weight(1f),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedBorderColor = NeonCyan,
                                    unfocusedBorderColor = DarkBorder,
                                    focusedTextColor = TextPrimary,
                                    unfocusedTextColor = TextPrimary
                                ),
                                shape = RoundedCornerShape(10.dp)
                            )
                        }

                        // Save to Ledger Button
                        Button(
                            onClick = {
                                val finalScan = currentScan.copy(
                                    merchantName = editableMerchant.ifBlank { "Scanned Transaction" },
                                    totalAmount = totalOriginal,
                                    convertedAmountInr = convertedInr,
                                    originalCurrency = selectedCurrency,
                                    category = editableCategory.ifBlank { "Others" },
                                    paymentSource = editablePaymentSource,
                                    isExpense = editableIsExpense
                                )
                                viewModel.addReceiptTransaction(finalScan)
                                Toast.makeText(
                                    context,
                                    "✅ Saved ₹${convertedInr.toInt()} (${finalScan.merchantName}) to Ledger!",
                                    Toast.LENGTH_SHORT
                                ).show()
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = EmeraldGreen),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("save_scanned_receipt_btn")
                        ) {
                            Icon(
                                imageVector = Icons.Default.CheckCircle,
                                contentDescription = null,
                                tint = DarkBg,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = "Save ₹${String.format(Locale.ENGLISH, "%,.0f", convertedInr)} to Ledger",
                                color = DarkBg,
                                fontWeight = FontWeight.Bold,
                                fontSize = 15.sp
                            )
                        }

                        // Split with Friends Button
                        OutlinedButton(
                            onClick = { showSplitDialog = true },
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = NeonCyanLight),
                            border = CardDefaults.outlinedCardBorder().copy(brush = androidx.compose.ui.graphics.SolidColor(NeonCyan)),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(44.dp)
                                .testTag("split_scanned_receipt_btn")
                        ) {
                            Icon(Icons.Default.Group, contentDescription = null, tint = NeonCyanLight, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text("👥 Split This Bill with Friends & Set Alert", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                        }

                        // Collapsible OCR Scanned Raw Text
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { showRawTextExpanded = !showRawTextExpanded }
                                .padding(vertical = 4.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = if (showRawTextExpanded) "Hide OCR Raw Text ▲" else "View OCR Raw Text ▼",
                                color = TextMuted,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Medium
                            )
                        }

                        if (showRawTextExpanded) {
                            OutlinedTextField(
                                value = rawReceiptText,
                                onValueChange = {
                                    rawReceiptText = it
                                    val res = OcrEngine.parseReceiptText(it, selectedCurrency)
                                    scanResult = res
                                    editableMerchant = res.merchantName
                                    editableAmount = res.totalAmount.toString()
                                    editableCategory = res.category
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(110.dp),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedBorderColor = NeonCyan,
                                    unfocusedBorderColor = DarkBorder,
                                    focusedTextColor = TextPrimary,
                                    unfocusedTextColor = TextPrimary
                                ),
                                textStyle = LocalTextStyle.current.copy(
                                    fontFamily = FontFamily.Monospace,
                                    fontSize = 11.sp,
                                    lineHeight = 14.sp
                                ),
                                shape = RoundedCornerShape(8.dp)
                            )
                        }
                    }
                }
            }
        }
    }

    if (showSplitDialog) {
        val totalOriginal = editableAmount.toDoubleOrNull() ?: (scanResult?.totalAmount ?: 0.0)
        val rate = OcrEngine.supportedCurrencies.find { it.code == selectedCurrency }?.rateToInr ?: 1.0
        val convertedAmount = totalOriginal * rate

        AddSplitBillDialog(
            initialTitle = editableMerchant.ifBlank { "Scanned Expense" },
            initialAmount = if (convertedAmount > 0.0) convertedAmount else totalOriginal,
            onDismiss = { showSplitDialog = false },
            onSave = { title, totalAmt, dueDate, members, myUpiId, category, notes ->
                viewModel.addSplitBill(
                    title = title,
                    totalAmount = totalAmt,
                    dueDate = dueDate,
                    members = members,
                    myUpiId = myUpiId,
                    category = category,
                    notes = notes
                )
                showSplitDialog = false
                Toast.makeText(context, "✅ Split Bill created with Due Date alerts!", Toast.LENGTH_SHORT).show()
            }
        )
    }
}
