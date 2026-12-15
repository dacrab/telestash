package com.telestash.ui.auth

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.telestash.AppViewModel
import com.telestash.AuthUi
import com.telestash.ui.components.BrandHeader
import com.telestash.ui.components.BusyButton
import kotlinx.coroutines.delay
import kotlin.math.ceil

private const val MIN_PHONE_DIGITS = 8
private const val RESEND_COOLDOWN_SECONDS = 60L
private const val ONE_SECOND_MS = 1_000L

/** Digits, plus a single leading '+' — the only characters a phone number accepts. */
private fun sanitizePhone(input: String): String =
    input.trim().filterIndexed { index, ch -> ch.isDigit() || (ch == '+' && index == 0) }

/** Shortest plausible E.164 number, so "Continue" only enables on real input. */
private fun String.isSubmitable(): Boolean = length >= MIN_PHONE_DIGITS

@Composable
fun AuthScreen(
    vm: AppViewModel,
    state: AuthUi,
) {
    val busy by vm.authBusy.collectAsStateWithLifecycle()
    val error by vm.authError.collectAsStateWithLifecycle()
    // Keep the phone value while navigating between auth steps.
    var phone by remember { mutableStateOf("") }

    Column(
        modifier =
            Modifier
                .fillMaxSize()
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp, vertical = 16.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().height(48.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (state !is AuthUi.Phone) {
                Surface(
                    onClick = { vm.backToAuthStep() },
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f)),
                    modifier = Modifier.size(40.dp),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back",
                            modifier = Modifier.size(20.dp),
                        )
                    }
                }
                Spacer(Modifier.weight(1f))
            } else {
                BrandHeader()
            }
        }
        Spacer(Modifier.height(24.dp))

        when (state) {
            is AuthUi.Phone -> PhoneStep(vm, busy, error, phone, onPhoneChanged = { phone = it })
            is AuthUi.Code -> CodeStep(vm, busy, state.hint, error, sanitizePhone(phone))
            is AuthUi.Password -> PasswordStep(vm, busy, state.hint, error)
            is AuthUi.Registration -> RegistrationStep(vm, busy, error)
            // Handled by the parent screen, which never routes them here.
            AuthUi.Loading, AuthUi.NeedCredentials, AuthUi.Ready -> Unit
        }
    }
}

@Composable
private fun StepHeader(
    title: String,
    subtitle: String,
) {
    Text(
        title,
        style = MaterialTheme.typography.headlineSmall,
        modifier = Modifier.semantics { heading() },
    )
    Spacer(Modifier.height(8.dp))
    Text(
        subtitle,
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
    Spacer(Modifier.height(24.dp))
}

@Composable
private fun authFieldColors() =
    OutlinedTextFieldDefaults.colors(
        focusedBorderColor = MaterialTheme.colorScheme.primary,
        unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant,
        focusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
        unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
        disabledContainerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        cursorColor = MaterialTheme.colorScheme.primary,
    )

@Composable
private fun ErrorText(error: String?) {
    if (error != null) {
        Spacer(Modifier.height(8.dp))
        Text(
            error,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.error,
            textAlign = TextAlign.Start,
            modifier =
                Modifier
                    .fillMaxWidth()
                    .semantics { liveRegion = LiveRegionMode.Polite },
        )
    }
}

@Composable
private fun PhoneStep(
    vm: AppViewModel,
    busy: Boolean,
    error: String?,
    phone: String,
    onPhoneChanged: (String) -> Unit,
) {
    StepHeader(
        title = "Connect your Telegram",
        subtitle = "Sign in with your phone number to use Saved Messages as a private photo archive.",
    )
    OutlinedTextField(
        value = phone,
        onValueChange = onPhoneChanged,
        label = { Text("Phone number") },
        placeholder = { Text("+1 555 123 4567") },
        isError = error != null,
        keyboardOptions =
            KeyboardOptions(
                keyboardType = KeyboardType.Phone,
                imeAction = ImeAction.Done,
            ),
        keyboardActions =
            KeyboardActions(
                onDone = { if (phone.isSubmitable() && !busy) vm.submitPhone(phone) },
            ),
        singleLine = true,
        enabled = !busy,
        shape = MaterialTheme.shapes.medium,
        colors = authFieldColors(),
        textStyle = MaterialTheme.typography.bodyLarge,
        modifier = Modifier.fillMaxWidth(),
    )
    ErrorText(error)
    Spacer(Modifier.height(16.dp))
    BusyButton(
        onClick = { vm.submitPhone(phone) },
        enabled = phone.isSubmitable() && !busy,
        busy = busy,
        busyText = "Sending code",
        idleText = "Continue",
        modifier = Modifier.fillMaxWidth(),
    )
    Spacer(Modifier.height(12.dp))
    Text(
        "A code arrives in your Telegram app or by SMS.",
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.fillMaxWidth(),
    )
}

@Composable
private fun CodeStep(
    vm: AppViewModel,
    busy: Boolean,
    hint: String,
    error: String?,
    phone: String,
) {
    var code by remember { mutableStateOf("") }
    val digits = code.filter { ch -> ch.isDigit() }
    // Wall-clock deadline for the next allowed resend; null means "ready now".
    var resendDeadline by remember { mutableStateOf<Long?>(null) }
    var resendIn by remember { mutableLongStateOf(0L) }
    LaunchedEffect(resendDeadline) {
        val deadline = resendDeadline ?: return@LaunchedEffect
        while (true) {
            val left = ceil((deadline - System.currentTimeMillis()) / ONE_SECOND_MS.toDouble()).toLong()
            if (left <= 0) break
            resendIn = left
            delay(ONE_SECOND_MS)
        }
        resendIn = 0
        resendDeadline = null
    }

    StepHeader(
        title = "Enter your login code",
        subtitle = if (phone.isBlank()) hint else "Sent to $phone\n$hint",
    )
    OutlinedTextField(
        value = code,
        onValueChange = { new ->
            code = new.filter { ch -> ch.isDigit() }
        },
        label = { Text("Login code") },
        isError = error != null,
        keyboardOptions =
            KeyboardOptions(
                keyboardType = KeyboardType.Number,
                imeAction = ImeAction.Done,
            ),
        keyboardActions = KeyboardActions(onDone = { if (digits.isNotBlank() && !busy) vm.submitCode(digits) }),
        singleLine = true,
        enabled = !busy,
        shape = MaterialTheme.shapes.medium,
        colors = authFieldColors(),
        textStyle = MaterialTheme.typography.bodyLarge,
        modifier = Modifier.fillMaxWidth(),
    )
    ErrorText(error)
    Spacer(Modifier.height(16.dp))
    BusyButton(
        onClick = { vm.submitCode(digits) },
        enabled = digits.isNotBlank() && !busy,
        busy = busy,
        busyText = "Checking code",
        idleText = "Verify",
        modifier = Modifier.fillMaxWidth(),
    )
    Spacer(Modifier.height(8.dp))
    TextButton(
        enabled = resendIn == 0L && !busy,
        onClick = {
            vm.submitPhone(phone)
            resendDeadline = System.currentTimeMillis() + RESEND_COOLDOWN_SECONDS * ONE_SECOND_MS
        },
        modifier = Modifier.fillMaxWidth(),
    ) {
        Text(
            if (resendIn > 0) "Resend code in ${resendIn}s" else "Resend code",
        )
    }
}

@Composable
private fun PasswordStep(
    vm: AppViewModel,
    busy: Boolean,
    hint: String,
    error: String?,
) {
    var pw by remember { mutableStateOf("") }
    StepHeader(
        title = "Enter your cloud password",
        subtitle = if (hint.isNotBlank()) hint else "Your Telegram account is protected by two-step verification.",
    )
    OutlinedTextField(
        value = pw,
        onValueChange = { pw = it },
        label = { Text("Cloud password") },
        isError = error != null,
        visualTransformation = PasswordVisualTransformation(),
        keyboardOptions =
            KeyboardOptions(
                keyboardType = KeyboardType.Password,
                imeAction = ImeAction.Done,
            ),
        keyboardActions = KeyboardActions(onDone = { if (pw.isNotBlank() && !busy) vm.submitPassword(pw) }),
        singleLine = true,
        enabled = !busy,
        shape = MaterialTheme.shapes.medium,
        colors = authFieldColors(),
        textStyle = MaterialTheme.typography.bodyLarge,
        modifier = Modifier.fillMaxWidth(),
    )
    ErrorText(error)
    Spacer(Modifier.height(16.dp))
    BusyButton(
        onClick = { vm.submitPassword(pw) },
        enabled = pw.isNotBlank() && !busy,
        busy = busy,
        busyText = "Unlocking",
        idleText = "Unlock",
        modifier = Modifier.fillMaxWidth(),
    )
}

@Composable
private fun RegistrationStep(
    vm: AppViewModel,
    busy: Boolean,
    error: String?,
) {
    var name by remember { mutableStateOf("") }
    StepHeader(
        title = "Create your Telegram account",
        subtitle = "This phone number does not have an account yet. Add the name your contacts will see.",
    )
    OutlinedTextField(
        value = name,
        onValueChange = { name = it },
        label = { Text("Your name") },
        isError = error != null,
        singleLine = true,
        enabled = !busy,
        shape = MaterialTheme.shapes.medium,
        colors = authFieldColors(),
        textStyle = MaterialTheme.typography.bodyLarge,
        modifier = Modifier.fillMaxWidth(),
    )
    ErrorText(error)
    Spacer(Modifier.height(16.dp))
    BusyButton(
        onClick = { vm.submitRegistration(name) },
        enabled = name.isNotBlank() && !busy,
        busy = busy,
        busyText = "Creating account",
        idleText = "Create account",
        modifier = Modifier.fillMaxWidth(),
    )
}
