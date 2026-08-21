package com.example.ui.screens

import android.content.Context
import android.view.HapticFeedbackConstants
import android.widget.Toast
import androidx.compose.animation.*
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Event
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.filled.Sms
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material3.*
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.DatePickerDefaults
import androidx.compose.material3.rememberDatePickerState
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.result.PickVisualMediaRequest
import coil.compose.AsyncImage
import androidx.compose.ui.layout.ContentScale
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ui.theme.*

enum class AuthState { LOGIN, OTP, SET_PIN, PROFILE_SETUP, ENTER_PIN }

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AuthScreen(
    onAuthSuccess: () -> Unit
) {
    val context = LocalContext.current
    val view = LocalView.current
    val prefs = context.getSharedPreferences("auth_prefs", Context.MODE_PRIVATE)
    
    val isLoggedIn = prefs.getBoolean("is_logged_in", false)
    val savedPin = prefs.getString("user_pin", "") ?: ""

    var authState by remember { mutableStateOf(if (isLoggedIn && savedPin.isNotEmpty()) AuthState.ENTER_PIN else AuthState.LOGIN) }
    var isSignUp by remember { mutableStateOf(false) }
    
    var phoneNumber by remember { mutableStateOf("") }
    var otpCode by remember { mutableStateOf("") }
    var newPin by remember { mutableStateOf("") }
    var confirmPin by remember { mutableStateOf("") }
    var enteredPin by remember { mutableStateOf("") }
    var userName by remember { mutableStateOf("") }
    var userDob by remember { mutableStateOf("") }
    var userEmail by remember { mutableStateOf("") }
    var userAvatarUri by remember { mutableStateOf("") }
    var showDatePicker by remember { mutableStateOf(false) }
    val datePickerState = rememberDatePickerState()
    var errorMessage by remember { mutableStateOf<String?>(null) }
    
    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            userAvatarUri = uri.toString()
        }
    }

    fun playClick() {
        view.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)
        try {
            val vibrator = context.getSystemService(Context.VIBRATOR_SERVICE) as android.os.Vibrator
            if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.O) {
                vibrator.vibrate(android.os.VibrationEffect.createOneShot(50, android.os.VibrationEffect.DEFAULT_AMPLITUDE))
            } else {
                @Suppress("DEPRECATION")
                vibrator.vibrate(50)
            }
        } catch (e: Exception) {
            // Ignore
        }
    }

    if (errorMessage != null) {
        AlertDialog(
            onDismissRequest = { errorMessage = null },
            title = { Text("Invalid Input", color = CoralRed, fontWeight = FontWeight.Bold) },
            text = { Text(errorMessage ?: "", color = TextPrimary) },
            confirmButton = {
                TextButton(onClick = { errorMessage = null }) {
                    Text("OK", color = NeonCyan)
                }
            },
            containerColor = DarkSurfaceGlass,
            titleContentColor = CoralRed,
            textContentColor = TextPrimary
        )
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(DarkBg)
            .systemBarsPadding(),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(20.dp)
        ) {
            // App Logo
            Box(
                modifier = Modifier
                    .size(80.dp)
                    .clip(RoundedCornerShape(20.dp))
                    .background(DarkSurfaceGlass)
                    .border(2.dp, NeonCyan, RoundedCornerShape(20.dp)),
                contentAlignment = Alignment.Center
            ) {
                Image(
                    painter = painterResource(id = R.drawable.ic_launcher_foreground),
                    contentDescription = "App Logo",
                    modifier = Modifier.size(80.dp)
                )
            }
            
            Text(
                text = "TrackFlow",
                color = TextPrimary,
                fontSize = 24.sp,
                fontWeight = FontWeight.Bold
            )

            AnimatedContent(
                targetState = authState,
                transitionSpec = {
                    slideInHorizontally(initialOffsetX = { it }) + fadeIn() togetherWith slideOutHorizontally(targetOffsetX = { -it }) + fadeOut()
                },
                label = "auth_transition"
            ) { state ->
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    when (state) {
                        AuthState.LOGIN -> {
                            Text("Your Money, In Motion", color = TextSecondary, fontSize = 14.sp)
                            
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .clip(RoundedCornerShape(24.dp))
                                    .background(DarkSurfaceGlass)
                                    .border(1.dp, GlassBorder, RoundedCornerShape(24.dp)),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .fillMaxHeight()
                                        .clip(RoundedCornerShape(24.dp))
                                        .background(if (!isSignUp) EmeraldGreen.copy(alpha = 0.2f) else Color.Transparent)
                                        .clickable { playClick(); isSignUp = false },
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text("Sign In", color = if (!isSignUp) EmeraldGreen else TextSecondary, fontWeight = FontWeight.Bold)
                                }
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .fillMaxHeight()
                                        .clip(RoundedCornerShape(24.dp))
                                        .background(if (isSignUp) NeonCyan.copy(alpha = 0.2f) else Color.Transparent)
                                        .clickable { playClick(); isSignUp = true },
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text("Sign Up", color = if (isSignUp) NeonCyan else TextSecondary, fontWeight = FontWeight.Bold)
                                }
                            }

                            OutlinedTextField(
                                value = phoneNumber,
                                onValueChange = { phoneNumber = it },
                                label = { Text("Phone Number", color = TextSecondary) },
                                leadingIcon = { Icon(imageVector = Icons.Default.Phone, contentDescription = null, tint = TextMuted) },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                                modifier = Modifier.fillMaxWidth(),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedBorderColor = NeonCyan,
                                    unfocusedBorderColor = DarkBorder,
                                    focusedTextColor = TextPrimary,
                                    unfocusedTextColor = TextPrimary
                                ),
                                shape = RoundedCornerShape(12.dp),
                                singleLine = true
                            )

                            Button(
                                onClick = { 
                                    playClick()
                                    val phoneRegex = "^[+]?[0-9]{10,13}$".toRegex()
                                    if (phoneNumber.matches(phoneRegex)) {
                                        authState = AuthState.OTP 
                                    } else {
                                        errorMessage = "Please enter a valid 10-digit mobile number."
                                    }
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = EmeraldGreen),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.fillMaxWidth().height(54.dp)
                            ) {
                                Text("Send OTP", color = DarkBg, fontWeight = FontWeight.ExtraBold, fontSize = 16.sp)
                            }
                            
                            // Google Login Button (Simulated)
                            Button(
                                onClick = { playClick(); onAuthSuccess() },
                                colors = ButtonDefaults.buttonColors(containerColor = Color.White),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.fillMaxWidth().height(50.dp)
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                    Text("G", color = Color.Black, fontWeight = FontWeight.ExtraBold, fontSize = 18.sp)
                                    Text(if (isSignUp) "Sign up with Google" else "Log in with Google", color = Color.Black, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                                }
                            }
                        }
                        
                        AuthState.OTP -> {
                            Text("Verify Phone Number", color = TextSecondary, fontSize = 14.sp)
                            Text("We have sent a 4-digit code to $phoneNumber", color = NeonCyan, fontSize = 12.sp, textAlign = TextAlign.Center)
                            
                            OutlinedTextField(
                                value = otpCode,
                                onValueChange = { if (it.length <= 4) otpCode = it },
                                label = { Text("Enter 4-digit OTP", color = TextSecondary) },
                                leadingIcon = { Icon(imageVector = Icons.Default.Sms, contentDescription = null, tint = TextMuted) },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                modifier = Modifier.fillMaxWidth(),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedBorderColor = NeonCyan,
                                    unfocusedBorderColor = DarkBorder,
                                    focusedTextColor = TextPrimary,
                                    unfocusedTextColor = TextPrimary
                                ),
                                shape = RoundedCornerShape(12.dp),
                                singleLine = true
                            )
                            
                            Button(
                                onClick = { 
                                    playClick()
                                    if (otpCode.length == 4) {
                                        authState = AuthState.SET_PIN
                                    } else {
                                        Toast.makeText(context, "Enter complete OTP", Toast.LENGTH_SHORT).show()
                                    }
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = EmeraldGreen),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.fillMaxWidth().height(54.dp)
                            ) {
                                Text("Verify OTP", color = DarkBg, fontWeight = FontWeight.ExtraBold, fontSize = 16.sp)
                            }
                            TextButton(onClick = { playClick(); authState = AuthState.LOGIN }) {
                                Text("Change Phone Number", color = TextMuted)
                            }
                        }
                        
                        AuthState.SET_PIN -> {
                            Text("Set Security PIN", color = TextSecondary, fontSize = 14.sp)
                            Text("Create a 4-digit PIN for future logins.", color = NeonCyan, fontSize = 12.sp, textAlign = TextAlign.Center)
                            
                            OutlinedTextField(
                                value = newPin,
                                onValueChange = { if (it.length <= 4) newPin = it },
                                label = { Text("New PIN", color = TextSecondary) },
                                leadingIcon = { Icon(imageVector = Icons.Default.Lock, contentDescription = null, tint = TextMuted) },
                                visualTransformation = PasswordVisualTransformation(),
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                                modifier = Modifier.fillMaxWidth(),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedBorderColor = NeonCyan, unfocusedBorderColor = DarkBorder,
                                    focusedTextColor = TextPrimary, unfocusedTextColor = TextPrimary
                                ),
                                shape = RoundedCornerShape(12.dp),
                                singleLine = true
                            )
                            OutlinedTextField(
                                value = confirmPin,
                                onValueChange = { if (it.length <= 4) confirmPin = it },
                                label = { Text("Confirm PIN", color = TextSecondary) },
                                leadingIcon = { Icon(imageVector = Icons.Default.CheckCircle, contentDescription = null, tint = TextMuted) },
                                visualTransformation = PasswordVisualTransformation(),
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                                modifier = Modifier.fillMaxWidth(),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedBorderColor = NeonCyan, unfocusedBorderColor = DarkBorder,
                                    focusedTextColor = TextPrimary, unfocusedTextColor = TextPrimary
                                ),
                                shape = RoundedCornerShape(12.dp),
                                singleLine = true
                            )
                            
                            Button(
                                onClick = { 
                                    playClick()
                                    if (newPin.length == 4 && newPin == confirmPin) {
                                        prefs.edit()
                                            .putString("user_pin", newPin)
                                            .putString("user_phone", phoneNumber)
                                            .apply()
                                        authState = AuthState.PROFILE_SETUP
                                    } else {
                                        Toast.makeText(context, "PIN must be 4 digits and match", Toast.LENGTH_SHORT).show()
                                    }
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = EmeraldGreen),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.fillMaxWidth().height(54.dp)
                            ) {
                                Text("Save PIN", color = DarkBg, fontWeight = FontWeight.ExtraBold, fontSize = 16.sp)
                            }
                        }
                        
                        AuthState.PROFILE_SETUP -> {
                            Text("Complete Your Profile", color = TextSecondary, fontSize = 16.sp)
                            
                            Box(
                                modifier = Modifier
                                    .size(80.dp)
                                    .clip(CircleShape)
                                    .background(DarkSurfaceGlass)
                                    .border(2.dp, NeonCyan, CircleShape)
                                    .clickable { 
                                        playClick()
                                        photoPickerLauncher.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                                    },
                                contentAlignment = Alignment.Center
                            ) {
                                if (userAvatarUri.isNotBlank()) {
                                    AsyncImage(
                                        model = userAvatarUri,
                                        contentDescription = "Profile Picture",
                                        modifier = Modifier.fillMaxSize(),
                                        contentScale = ContentScale.Crop
                                    )
                                } else {
                                    Icon(
                                        imageVector = Icons.Default.Person,
                                        contentDescription = null,
                                        modifier = Modifier.size(40.dp),
                                        tint = TextSecondary
                                    )
                                }
                            }
                            
                            OutlinedTextField(
                                value = userName,
                                onValueChange = { userName = it },
                                label = { Text("Full Name", color = TextSecondary) },
                                leadingIcon = { Icon(imageVector = Icons.Default.Person, contentDescription = null, tint = TextMuted) },
                                modifier = Modifier.fillMaxWidth(),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedBorderColor = NeonCyan, unfocusedBorderColor = DarkBorder,
                                    focusedTextColor = TextPrimary, unfocusedTextColor = TextPrimary
                                ),
                                shape = RoundedCornerShape(12.dp),
                                singleLine = true
                            )
                            if (showDatePicker) {
                                DatePickerDialog(
                                    onDismissRequest = { showDatePicker = false },
                                    confirmButton = {
                                        TextButton(onClick = {
                                            datePickerState.selectedDateMillis?.let { millis ->
                                                val sdf = SimpleDateFormat("dd/MM/yyyy", Locale.getDefault())
                                                userDob = sdf.format(Date(millis))
                                            }
                                            showDatePicker = false
                                        }) { Text("OK", color = NeonCyan) }
                                    },
                                    dismissButton = {
                                        TextButton(onClick = { showDatePicker = false }) { Text("Cancel", color = TextSecondary) }
                                    },
                                    colors = DatePickerDefaults.colors(containerColor = DarkBg)
                                ) {
                                    DatePicker(
                                        state = datePickerState,
                                        colors = DatePickerDefaults.colors(
                                            titleContentColor = NeonCyan,
                                            headlineContentColor = TextPrimary,
                                            weekdayContentColor = TextSecondary,
                                            subheadContentColor = TextSecondary,
                                            yearContentColor = TextPrimary,
                                            currentYearContentColor = NeonCyan,
                                            selectedYearContainerColor = NeonCyan,
                                            selectedYearContentColor = DarkBg,
                                            dayContentColor = TextPrimary,
                                            selectedDayContainerColor = NeonCyan,
                                            selectedDayContentColor = DarkBg,
                                            todayContentColor = NeonCyan,
                                            todayDateBorderColor = NeonCyan
                                        )
                                    )
                                }
                            }

                            Box(modifier = Modifier.fillMaxWidth()) {
                                OutlinedTextField(
                                    value = userDob,
                                    onValueChange = { },
                                    readOnly = true,
                                    label = { Text("Date of Birth", color = TextSecondary) },
                                    leadingIcon = { Icon(imageVector = Icons.Default.Event, contentDescription = null, tint = TextMuted) },
                                    modifier = Modifier.fillMaxWidth(),
                                    colors = OutlinedTextFieldDefaults.colors(
                                        focusedBorderColor = NeonCyan, unfocusedBorderColor = DarkBorder,
                                        focusedTextColor = TextPrimary, unfocusedTextColor = TextPrimary
                                    ),
                                    shape = RoundedCornerShape(12.dp),
                                    singleLine = true
                                )
                                Box(
                                    modifier = Modifier
                                        .matchParentSize()
                                        .background(Color.Transparent)
                                        .clickable { 
                                            playClick()
                                            showDatePicker = true 
                                        }
                                )
                            }
                            OutlinedTextField(
                                value = userEmail,
                                onValueChange = { userEmail = it },
                                label = { Text("Email Address", color = TextSecondary) },
                                leadingIcon = { Icon(imageVector = Icons.Default.Email, contentDescription = null, tint = TextMuted) },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                                modifier = Modifier.fillMaxWidth(),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedBorderColor = NeonCyan, unfocusedBorderColor = DarkBorder,
                                    focusedTextColor = TextPrimary, unfocusedTextColor = TextPrimary
                                ),
                                shape = RoundedCornerShape(12.dp),
                                singleLine = true
                            )
                            Button(
                                onClick = { 
                                    playClick()
                                    val emailRegex = "^[A-Za-z0-9+_.-]+@[A-Za-z0-9.-]+$".toRegex()
                                    if (userName.isBlank()) {
                                        errorMessage = "Please enter your full name."
                                    } else if (userDob.isBlank()) {
                                        errorMessage = "Please select your date of birth."
                                    } else if (userEmail.isBlank()) {
                                        errorMessage = "Please enter your email address."
                                    } else if (!userEmail.matches(emailRegex)) {
                                        errorMessage = "Please enter a valid email address."
                                    } else {
                                        prefs.edit()
                                            .putBoolean("is_logged_in", true)
                                            .putString("user_name", userName)
                                            .putString("user_dob", userDob)
                                            .putString("user_email", userEmail)
                                            .putString("user_avatar", userAvatarUri)
                                            .apply()
                                        onAuthSuccess()
                                    }
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = EmeraldGreen),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.fillMaxWidth().height(54.dp)
                            ) {
                                Text("Finish Setup", color = DarkBg, fontWeight = FontWeight.ExtraBold, fontSize = 16.sp)
                            }
                        }
                        
                        AuthState.ENTER_PIN -> {
                            val savedName = prefs.getString("user_name", "User") ?: "User"
                            Text("Welcome Back, $savedName", color = TextSecondary, fontSize = 16.sp)
                            
                            OutlinedTextField(
                                value = enteredPin,
                                onValueChange = { 
                                    if (it.length <= 4) {
                                        enteredPin = it 
                                        if (it.length == 4) {
                                            // auto-verify
                                            playClick()
                                            if (it == savedPin) {
                                                onAuthSuccess()
                                            } else {
                                                Toast.makeText(context, "Incorrect PIN", Toast.LENGTH_SHORT).show()
                                                enteredPin = ""
                                            }
                                        }
                                    }
                                },
                                label = { Text("Enter 4-Digit Security PIN", color = TextSecondary) },
                                leadingIcon = { Icon(imageVector = Icons.Default.Lock, contentDescription = null, tint = TextMuted) },
                                visualTransformation = PasswordVisualTransformation(),
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                                modifier = Modifier.fillMaxWidth(),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedBorderColor = NeonCyan, unfocusedBorderColor = DarkBorder,
                                    focusedTextColor = TextPrimary, unfocusedTextColor = TextPrimary
                                ),
                                shape = RoundedCornerShape(12.dp),
                                singleLine = true
                            )
                            
                            Button(
                                onClick = { 
                                    playClick()
                                    if (enteredPin == savedPin) {
                                        onAuthSuccess()
                                    } else {
                                        Toast.makeText(context, "Incorrect PIN", Toast.LENGTH_SHORT).show()
                                    }
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = NeonCyan),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.fillMaxWidth().height(54.dp)
                            ) {
                                Text("Unlock App", color = DarkBg, fontWeight = FontWeight.ExtraBold, fontSize = 16.sp)
                            }
                            
                            TextButton(onClick = { 
                                playClick()
                                prefs.edit().clear().apply()
                                authState = AuthState.LOGIN
                            }) {
                                Text("Forgot PIN? Reset Account", color = CoralRed)
                            }
                        }
                    }
                }
            }
        }
    }
}
