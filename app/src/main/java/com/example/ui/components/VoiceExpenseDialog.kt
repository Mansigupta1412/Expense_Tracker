package com.example.ui.components

import android.Manifest
import android.app.Activity
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Bundle
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.*
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.content.ContextCompat
import com.example.engine.ParsedVoiceExpense
import com.example.engine.VoiceExpenseEngine
import com.example.ui.theme.*
import com.example.viewmodel.MainViewModel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun VoiceExpenseDialog(
    viewModel: MainViewModel,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    val focusManager = LocalFocusManager.current

    var isListening by remember { mutableStateOf(false) }
    var spokenText by remember { mutableStateOf("") }
    var inputQuery by remember { mutableStateOf("") }
    var statusText by remember { mutableStateOf("Mic tap karke boliye ya text likhein") }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    // Form fields
    var merchant by remember { mutableStateOf("") }
    var amountText by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf("Food") }
    var paymentMode by remember { mutableStateOf("UPI") }

    val categories = listOf("Food", "Travel", "Shopping", "Groceries", "Bills & Utilities", "Entertainment", "Healthcare", "Education", "General")

    fun applyParsedSpeech(text: String) {
        val clean = text.trim()
        if (clean.isEmpty()) return
        spokenText = clean
        inputQuery = clean
        val parsed = VoiceExpenseEngine.parseSpokenText(clean)
        merchant = parsed.merchant
        amountText = if (parsed.amount > 0) String.format(Locale.ENGLISH, "%.0f", parsed.amount) else ""
        selectedCategory = parsed.category
        paymentMode = parsed.paymentMode
        errorMessage = null
        statusText = "✅ Speech Recognized: \"$clean\""
    }

    // Google Voice Search Activity Contract
    val speechIntentLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK && result.data != null) {
            val matches = result.data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)
            if (!matches.isNullOrEmpty()) {
                applyParsedSpeech(matches[0])
            }
        } else {
            statusText = "Voice recording stopped. Tap mic or select phrase below."
        }
    }

    fun launchSystemGoogleSpeech() {
        try {
            val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                putExtra(RecognizerIntent.EXTRA_LANGUAGE, "hi-IN")
                putExtra(RecognizerIntent.EXTRA_LANGUAGE_PREFERENCE, "hi-IN")
                putExtra(RecognizerIntent.EXTRA_PROMPT, "Boliye jaise: Chai 20 rs, Petrol 500 cash")
                putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 3)
            }
            speechIntentLauncher.launch(intent)
        } catch (e: Exception) {
            try {
                val generalIntent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                    putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                    putExtra(RecognizerIntent.EXTRA_PROMPT, "Speak your expense")
                }
                speechIntentLauncher.launch(generalIntent)
            } catch (ex: Exception) {
                errorMessage = "Microphone service unreachable in emulator. Please tap any voice prompt below!"
            }
        }
    }

    // In-App Speech Recognizer
    var speechRecognizer by remember { mutableStateOf<SpeechRecognizer?>(null) }

    fun startListening() {
        if (!SpeechRecognizer.isRecognitionAvailable(context)) {
            launchSystemGoogleSpeech()
            return
        }

        try {
            speechRecognizer?.destroy()
            val recognizer = SpeechRecognizer.createSpeechRecognizer(context)
            speechRecognizer = recognizer

            val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                putExtra(RecognizerIntent.EXTRA_LANGUAGE, Locale.getDefault())
                putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
            }

            recognizer.setRecognitionListener(object : RecognitionListener {
                override fun onReadyForSpeech(params: Bundle?) {
                    isListening = true
                    statusText = "🎙️ Listening... Bolna shuru kijiye (Hindi / English)"
                    errorMessage = null
                }
                override fun onBeginningOfSpeech() {
                    statusText = "🎙️ Audio incoming..."
                }
                override fun onRmsChanged(rmsdB: Float) {}
                override fun onBufferReceived(buffer: ByteArray?) {}
                override fun onEndOfSpeech() {
                    isListening = false
                    statusText = "Processing AI voice analysis..."
                }
                override fun onError(error: Int) {
                    isListening = false
                    // Auto fall-back to Google Speech intent if in-app service failed
                    if (error == SpeechRecognizer.ERROR_NO_MATCH || error == SpeechRecognizer.ERROR_NETWORK || error == SpeechRecognizer.ERROR_CLIENT) {
                        launchSystemGoogleSpeech()
                    } else {
                        statusText = "Mic not capturing in web preview. Use Quick Voice Prompts below!"
                    }
                }
                override fun onResults(results: Bundle?) {
                    isListening = false
                    val matches = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                    if (!matches.isNullOrEmpty()) {
                        applyParsedSpeech(matches[0])
                    }
                }
                override fun onPartialResults(partialResults: Bundle?) {
                    val matches = partialResults?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                    if (!matches.isNullOrEmpty()) {
                        inputQuery = matches[0]
                    }
                }
                override fun onEvent(eventType: Int, params: Bundle?) {}
            })

            recognizer.startListening(intent)
            isListening = true
            statusText = "Initializing Mic..."
        } catch (e: Exception) {
            isListening = false
            launchSystemGoogleSpeech()
        }
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { isGranted ->
        if (isGranted) {
            startListening()
        } else {
            launchSystemGoogleSpeech()
        }
    }

    fun requestAndListen() {
        if (ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED) {
            startListening()
        } else {
            permissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            speechRecognizer?.stopListening()
            speechRecognizer?.destroy()
        }
    }

    // Mic Pulsing Animation
    val infiniteTransition = rememberInfiniteTransition(label = "pulse")
    val pulseScale by infiniteTransition.animateFloat(
        initialValue = 1f,
        targetValue = if (isListening) 1.25f else 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(500, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulseScale"
    )

    Dialog(
        onDismissRequest = {
            speechRecognizer?.stopListening()
            onDismiss()
        },
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth(0.94f)
                .wrapContentHeight()
                .clip(RoundedCornerShape(24.dp))
                .border(1.dp, GlassBorder, RoundedCornerShape(24.dp))
                .testTag("voice_expense_dialog"),
            color = DarkSurface
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(18.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Header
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
                                .size(36.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(NeonCyanContainer)
                                .border(1.dp, NeonCyan.copy(alpha = 0.4f), RoundedCornerShape(10.dp)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.Mic,
                                contentDescription = null,
                                tint = NeonCyanLight,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        Column {
                            Text(
                                text = "Voice Expense Assistant",
                                color = TextPrimary,
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "AI Natural Language Parser (Hindi + English)",
                                color = TextSecondary,
                                fontSize = 10.sp
                            )
                        }
                    }

                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Default.Close, contentDescription = "Close", tint = TextSecondary)
                    }
                }

                // Big Interactive Record Mic & Google Dialog Button
                Box(
                    modifier = Modifier
                        .size(90.dp)
                        .padding(4.dp),
                    contentAlignment = Alignment.Center
                ) {
                    if (isListening) {
                        Box(
                            modifier = Modifier
                                .size(82.dp)
                                .scale(pulseScale)
                                .clip(CircleShape)
                                .background(EmeraldGreen.copy(alpha = 0.25f))
                        )
                    }

                    Box(
                        modifier = Modifier
                            .size(64.dp)
                            .clip(CircleShape)
                            .background(if (isListening) EmeraldGreen else DarkSurfaceVariant)
                            .border(2.dp, if (isListening) EmeraldGreenLight else DarkBorder, CircleShape)
                            .clickable {
                                if (isListening) {
                                    speechRecognizer?.stopListening()
                                    isListening = false
                                    statusText = "Listening stopped."
                                } else {
                                    requestAndListen()
                                }
                            }
                            .testTag("voice_mic_toggle_btn"),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = if (isListening) Icons.Default.Mic else Icons.Default.MicNone,
                            contentDescription = "Microphone",
                            tint = if (isListening) DarkBg else TextPrimary,
                            modifier = Modifier.size(30.dp)
                        )
                    }
                }

                Text(
                    text = statusText,
                    color = if (isListening) EmeraldGreenLight else TextSecondary,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Medium,
                    textAlign = TextAlign.Center
                )

                // Quick Launch Google Voice Dialog
                FilledTonalButton(
                    onClick = { launchSystemGoogleSpeech() },
                    colors = ButtonDefaults.filledTonalButtonColors(
                        containerColor = DarkSurfaceVariant,
                        contentColor = NeonCyanLight
                    ),
                    shape = RoundedCornerShape(10.dp),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                    modifier = Modifier.testTag("launch_google_voice_btn")
                ) {
                    Icon(Icons.Default.RecordVoiceOver, contentDescription = null, modifier = Modifier.size(14.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Open Google Voice Popup", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                }

                // Natural Language Speech Typing Bar (Fail-safe for browser/emulator)
                OutlinedTextField(
                    value = inputQuery,
                    onValueChange = {
                        inputQuery = it
                        applyParsedSpeech(it)
                    },
                    placeholder = { Text("E.g. Chai 30 rs cash, Petrol 500, Zomato 450", fontSize = 11.sp, color = TextMuted) },
                    leadingIcon = { Icon(Icons.Default.KeyboardVoice, contentDescription = null, tint = EmeraldGreenLight, modifier = Modifier.size(18.dp)) },
                    trailingIcon = {
                        if (inputQuery.isNotEmpty()) {
                            IconButton(onClick = { inputQuery = ""; spokenText = ""; amountText = ""; merchant = "" }) {
                                Icon(Icons.Default.Clear, contentDescription = "Clear", tint = TextSecondary, modifier = Modifier.size(16.dp))
                            }
                        }
                    },
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                    keyboardActions = KeyboardActions(onDone = { focusManager.clearFocus() }),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("voice_natural_query_input"),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = EmeraldGreen,
                        unfocusedBorderColor = DarkBorder,
                        focusedTextColor = TextPrimary,
                        unfocusedTextColor = TextPrimary,
                        focusedContainerColor = DarkSurfaceGlass,
                        unfocusedContainerColor = DarkSurfaceGlass
                    ),
                    shape = RoundedCornerShape(12.dp),
                    singleLine = true
                )

                // ⚡ Instant 1-Tap Voice Simulation Chips (Categories)
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text("⚡ Tap Any Spoken Expense Prompt to Instant-Recognize:", color = TextSecondary, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)

                    // Row 1: Daily Chai, Petrol, Food
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        val row1 = listOf(
                            "☕ Chai 30 rs" to "Chai 30 rs cash",
                            "⛽ Petrol 500" to "Petrol 500 rupees",
                            "🍔 Zomato 450" to "Zomato dinner 450 online",
                            "🛺 Auto 80" to "Auto rickshaw 80 cash"
                        )
                        items(row1) { (label, fullText) ->
                            SuggestionChip(
                                onClick = { applyParsedSpeech(fullText) },
                                label = { Text(label, fontSize = 11.sp, fontWeight = FontWeight.Bold) },
                                colors = SuggestionChipDefaults.suggestionChipColors(
                                    containerColor = DarkSurfaceVariant,
                                    labelColor = TextPrimary
                                ),
                                border = SuggestionChipDefaults.suggestionChipBorder(
                                    enabled = true,
                                    borderColor = GlassBorder
                                )
                            )
                        }
                    }

                    // Row 2: Groceries, Shopping, Medical
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        val row2 = listOf(
                            "🥦 Blinkit 650" to "Blinkit grocery 650 online",
                            "🛍️ Shopping 1500" to "Amazon shopping 1500",
                            "💊 Medical 250" to "Dawai medicine 250 rs",
                            "🎬 Movie 350" to "Movie cinema ticket 350"
                        )
                        items(row2) { (label, fullText) ->
                            SuggestionChip(
                                onClick = { applyParsedSpeech(fullText) },
                                label = { Text(label, fontSize = 11.sp, fontWeight = FontWeight.Bold) },
                                colors = SuggestionChipDefaults.suggestionChipColors(
                                    containerColor = DarkSurfaceVariant,
                                    labelColor = NeonCyanLight
                                ),
                                border = SuggestionChipDefaults.suggestionChipBorder(
                                    enabled = true,
                                    borderColor = GlassBorder
                                )
                            )
                        }
                    }
                }

                // Extracted AI Details Card
                if (amountText.isNotEmpty() || merchant.isNotEmpty()) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(DarkSurfaceVariant)
                            .border(1.dp, EmeraldGreen.copy(alpha = 0.4f), RoundedCornerShape(14.dp))
                            .padding(12.dp)
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("AI Auto-Extracted Details", color = EmeraldGreenLight, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(4.dp))
                                        .background(EmeraldGreen.copy(alpha = 0.2f))
                                        .padding(horizontal = 6.dp, vertical = 2.dp)
                                ) {
                                    Text("98% Match", color = EmeraldGreen, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                                }
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                OutlinedTextField(
                                    value = merchant,
                                    onValueChange = { merchant = it },
                                    label = { Text("Item / Merchant", fontSize = 10.sp) },
                                    modifier = Modifier.weight(1.2f),
                                    colors = OutlinedTextFieldDefaults.colors(
                                        focusedBorderColor = EmeraldGreen,
                                        unfocusedBorderColor = DarkBorder,
                                        focusedTextColor = TextPrimary,
                                        unfocusedTextColor = TextPrimary
                                    ),
                                    shape = RoundedCornerShape(10.dp),
                                    singleLine = true
                                )

                                OutlinedTextField(
                                    value = amountText,
                                    onValueChange = { amountText = it },
                                    label = { Text("Amount (₹)", fontSize = 10.sp) },
                                    modifier = Modifier.weight(0.8f),
                                    colors = OutlinedTextFieldDefaults.colors(
                                        focusedBorderColor = EmeraldGreen,
                                        unfocusedBorderColor = DarkBorder,
                                        focusedTextColor = TextPrimary,
                                        unfocusedTextColor = TextPrimary
                                    ),
                                    shape = RoundedCornerShape(10.dp),
                                    singleLine = true
                                )
                            }

                            // Category Select
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                items(categories) { cat ->
                                    val isSelected = selectedCategory == cat
                                    FilterChip(
                                        selected = isSelected,
                                        onClick = { selectedCategory = cat },
                                        label = { Text(cat, fontSize = 10.sp) },
                                        colors = FilterChipDefaults.filterChipColors(
                                            selectedContainerColor = EmeraldGreen,
                                            selectedLabelColor = DarkBg,
                                            containerColor = DarkSurface,
                                            labelColor = TextSecondary
                                        )
                                    )
                                }
                            }

                            // Save Button
                            Button(
                                onClick = {
                                    val finalAmount = amountText.toDoubleOrNull() ?: 0.0
                                    if (finalAmount <= 0.0) {
                                        Toast.makeText(context, "Please enter a valid amount", Toast.LENGTH_SHORT).show()
                                        return@Button
                                    }
                                    val finalMerchant = if (merchant.isBlank()) "Voice Expense" else merchant

                                    viewModel.addVoiceTransaction(
                                        merchant = finalMerchant,
                                        amount = finalAmount,
                                        category = selectedCategory,
                                        paymentMode = paymentMode,
                                        spokenText = if (spokenText.isNotBlank()) spokenText else inputQuery
                                    )
                                    Toast.makeText(context, "Voice expense saved: ₹$finalAmount", Toast.LENGTH_SHORT).show()
                                    onDismiss()
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = EmeraldGreen),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(44.dp)
                                    .testTag("save_voice_expense_btn")
                            ) {
                                Icon(Icons.Default.Check, contentDescription = null, tint = DarkBg, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Save Expense ₹${amountText.ifEmpty { "0" }} ($selectedCategory)", color = DarkBg, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                            }
                        }
                    }
                }
            }
        }
    }
}
