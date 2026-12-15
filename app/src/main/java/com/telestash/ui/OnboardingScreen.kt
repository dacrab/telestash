package com.telestash.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.AllInclusive
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.LinkAnnotation
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.withLink
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.telestash.AppViewModel
import com.telestash.AppViewModel.Companion.MIN_API_HASH_LENGTH
import com.telestash.ui.components.BrandHeader
import com.telestash.ui.components.BusyButton
import com.telestash.ui.theme.ArchiveMeta

/** Telegram api_id values are numeric IDs; a plausible one is at least this many digits. */
private const val MIN_API_ID_LENGTH = 6

/**
 * First-run welcome: what TeleStash is, then a card to connect the user's own
 * Telegram app (api_id / api_hash from my.telegram.org).
 */
@Composable
fun OnboardingScreen(vm: AppViewModel) {
    Column(
        modifier =
            Modifier
                .fillMaxSize()
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp, vertical = 16.dp),
    ) {
        BrandHeader()
        Spacer(Modifier.height(28.dp))
        Text(
            "Your photos, kept in your own Telegram",
            style = MaterialTheme.typography.headlineLarge,
            modifier = Modifier.semantics { heading() },
        )
        Spacer(Modifier.height(10.dp))
        Text(
            "Back up your camera roll to Saved Messages at full quality, with no new cloud account.",
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(Modifier.height(24.dp))
        ContactSheetHero()
        Spacer(Modifier.height(24.dp))
        FeatureRow(Icons.Filled.Lock, "No media server", "Files stay in your own account")
        Spacer(Modifier.height(12.dp))
        FeatureRow(Icons.Filled.AllInclusive, "Full quality", "Originals, never recompressed")
        Spacer(Modifier.height(12.dp))
        FeatureRow(Icons.AutoMirrored.Filled.Send, "Automatic backup", "Wi-Fi and charging rules")
        Spacer(Modifier.height(24.dp))
        CredentialsCard(vm)
        Spacer(Modifier.height(16.dp))
    }
}

/** One contact-sheet print from the product world, built in code without stock imagery. */
@Composable
private fun ContactSheetHero() {
    Surface(
        shape = RoundedCornerShape(24.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f)),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(Modifier.padding(12.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp),
            ) {
                Box(
                    Modifier
                        .size(6.dp)
                        .background(MaterialTheme.colorScheme.primary, CircleShape),
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    "Saved Messages",
                    style = ArchiveMeta,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(Modifier.weight(1f))
                Text(
                    "Synced",
                    style = ArchiveMeta,
                    color = MaterialTheme.colorScheme.primary,
                )
            }
            Spacer(Modifier.height(10.dp))
            Box(
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .aspectRatio(1.5f)
                        .clip(RoundedCornerShape(16.dp))
                        .background(Color(0xFFDDD2C0)),
            ) {
                Canvas(Modifier.fillMaxSize()) {
                    val w = size.width
                    val h = size.height
                    drawCircle(
                        color = Color(0xFFD65A2E),
                        radius = h * 0.16f,
                        center = Offset(w * 0.73f, h * 0.31f),
                    )
                    val farHill =
                        Path().apply {
                            moveTo(0f, h * 0.62f)
                            cubicTo(w * 0.18f, h * 0.44f, w * 0.34f, h * 0.40f, w * 0.52f, h * 0.55f)
                            cubicTo(w * 0.70f, h * 0.70f, w * 0.84f, h * 0.56f, w, h * 0.50f)
                            lineTo(w, h)
                            lineTo(0f, h)
                            close()
                        }
                    drawPath(farHill, Color(0xFFBDAE97))
                    val nearHill =
                        Path().apply {
                            moveTo(0f, h * 0.80f)
                            cubicTo(w * 0.24f, h * 0.62f, w * 0.44f, h * 0.68f, w * 0.62f, h * 0.76f)
                            cubicTo(w * 0.80f, h * 0.84f, w * 0.90f, h * 0.72f, w, h * 0.74f)
                            lineTo(w, h)
                            lineTo(0f, h)
                            close()
                        }
                    drawPath(nearHill, Color(0xFF7C8B74))
                    val foreground =
                        Path().apply {
                            moveTo(0f, h * 0.90f)
                            cubicTo(w * 0.26f, h * 0.82f, w * 0.52f, h * 0.88f, w * 0.72f, h * 0.90f)
                            cubicTo(w * 0.86f, h * 0.92f, w * 0.95f, h * 0.86f, w, h * 0.88f)
                            lineTo(w, h)
                            lineTo(0f, h)
                            close()
                        }
                    drawPath(foreground, Color(0xFF4E4A43))
                }
            }
            Spacer(Modifier.height(10.dp))
            Text(
                "Original files, stored in your Saved Messages",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp),
            )
        }
    }
}

/** Form to paste the Telegram API credentials and connect the account. */
@Composable
private fun CredentialsCard(vm: AppViewModel) {
    var apiId by remember { mutableStateOf("") }
    var apiHash by remember { mutableStateOf("") }
    val saving by vm.authBusy.collectAsStateWithLifecycle()
    val authError by vm.authError.collectAsStateWithLifecycle()
    val idValid = apiId.length >= MIN_API_ID_LENGTH
    val hashValid = apiHash.trim().length >= MIN_API_HASH_LENGTH

    Surface(
        shape = RoundedCornerShape(24.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f)),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(Modifier.padding(18.dp)) {
            Text("Connect your Telegram app", style = MaterialTheme.typography.titleLarge)
            Spacer(Modifier.height(6.dp))
            Text(
                "Telegram receives these credentials to authenticate your app. " +
                    "Local metadata stays in app-private storage; TDLib's database key is wrapped by Android Keystore.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.height(4.dp))
            Text(
                buildAnnotatedString {
                    append("Get them at ")
                    withLink(LinkAnnotation.Url("https://my.telegram.org")) { append("my.telegram.org") }
                    append(" → API development tools → Create an app.")
                },
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(vertical = 4.dp),
            )
            Spacer(Modifier.height(12.dp))
            ApiIdField(apiId, idValid, saving) { apiId = it.filter(Char::isDigit) }
            Spacer(Modifier.height(8.dp))
            ApiHashField(apiHash, hashValid, saving, onChange = { apiHash = it.trim() })
            if (authError != null) {
                Spacer(Modifier.height(4.dp))
                Text(
                    authError.orEmpty(),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error,
                    modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
                )
            }
            Spacer(Modifier.height(14.dp))
            BusyButton(
                onClick = { vm.saveCredentials(apiId, apiHash) },
                enabled = idValid && hashValid && !saving,
                busy = saving,
                busyText = "Connecting",
                idleText = "Continue",
                modifier = Modifier.fillMaxWidth(),
            )
            if (apiId.isNotBlank() || apiHash.isNotBlank() || authError != null) {
                TextButton(
                    enabled = !saving,
                    onClick = {
                        vm.backToAuthStep()
                        apiId = ""
                        apiHash = ""
                    },
                ) { Text("Start over") }
            }
        }
    }
}

@Composable
private fun credentialFieldColors() =
    OutlinedTextFieldDefaults.colors(
        focusedBorderColor = MaterialTheme.colorScheme.primary,
        unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant,
        focusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
        unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
        disabledContainerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        cursorColor = MaterialTheme.colorScheme.primary,
    )

@Composable
private fun ApiIdField(
    value: String,
    valid: Boolean,
    enabled: Boolean,
    onChange: (String) -> Unit,
) = OutlinedTextField(
    value = value,
    onValueChange = onChange,
    label = { Text("App API ID") },
    isError = value.isNotEmpty() && !valid,
    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
    singleLine = true,
    enabled = enabled,
    shape = MaterialTheme.shapes.medium,
    colors = credentialFieldColors(),
    textStyle = MaterialTheme.typography.bodyLarge,
    modifier = Modifier.fillMaxWidth(),
)

@Composable
private fun ApiHashField(
    value: String,
    valid: Boolean,
    enabled: Boolean,
    onChange: (String) -> Unit,
) {
    var visible by remember { mutableStateOf(false) }
    OutlinedTextField(
        value = value,
        onValueChange = onChange,
        label = { Text("App API hash") },
        visualTransformation = if (visible) VisualTransformation.None else PasswordVisualTransformation(),
        trailingIcon = {
            IconButton(onClick = { visible = !visible }) {
                Icon(
                    if (visible) Icons.Filled.VisibilityOff else Icons.Filled.Visibility,
                    contentDescription = if (visible) "Hide API hash" else "Show API hash",
                )
            }
        },
        isError = value.isNotEmpty() && !valid,
        supportingText = {
            if (value.isNotEmpty() && !valid) Text("Looks too short - copy the full API hash")
        },
        singleLine = true,
        enabled = enabled,
        shape = MaterialTheme.shapes.medium,
        colors = credentialFieldColors(),
        textStyle = MaterialTheme.typography.bodyLarge,
        modifier = Modifier.fillMaxWidth(),
    )
}

@Composable
private fun FeatureRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Box(
            modifier =
                Modifier
                    .size(36.dp)
                    .background(MaterialTheme.colorScheme.surfaceContainerLow, RoundedCornerShape(10.dp)),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(18.dp),
            )
        }
        Spacer(Modifier.width(12.dp))
        Column {
            Text(title, style = MaterialTheme.typography.titleSmall)
            Text(
                subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}
