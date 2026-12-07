package com.telestash.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.AllInclusive
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withLink
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.telestash.AppViewModel
import com.telestash.AppViewModel.Companion.MIN_API_HASH_LENGTH
import com.telestash.ui.components.BrandHeader
import com.telestash.ui.theme.ArchiveMeta

/** Telegram api_id values are numeric IDs; a plausible one is at least this many digits. */
private const val MIN_API_ID_LENGTH = 6

// Proportions of the matte print's drawn landscape.
private const val SUN_X = 0.74f
private const val SUN_Y = 0.26f
private const val SUN_RADIUS = 0.1f
private const val HILL_FAR_X = 0.2f
private const val HILL_FAR_Y = 1.08f
private const val HILL_FAR_RADIUS = 0.28f
private const val HILL_NEAR_X = 0.82f
private const val HILL_NEAR_Y = 1.14f
private const val HILL_NEAR_RADIUS = 0.22f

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
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Spacer(Modifier.height(32.dp))
        BrandHeader(modifier = Modifier.semantics { heading() })
        Spacer(Modifier.height(4.dp))
        Text(
            "Full-quality photos, stored in your Telegram Saved Messages",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(24.dp))
        ArchivePrint()
        Spacer(Modifier.height(24.dp))
        FeatureRow(Icons.Filled.Lock, "No media server", "Files stay in your own account")
        Spacer(Modifier.height(8.dp))
        FeatureRow(Icons.Filled.AllInclusive, "Full quality", "Originals, never recompressed")
        Spacer(Modifier.height(8.dp))
        FeatureRow(Icons.AutoMirrored.Filled.Send, "Automatic backup", "Wi-Fi and charging rules")
        Spacer(Modifier.height(24.dp))
        CredentialsCard(vm)
        Spacer(Modifier.height(16.dp))
    }
}

/** One matte print, dated like an archive item, as the onboarding moment. */
@Composable
private fun ArchivePrint() {
    androidx.compose.material3.Surface(
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column {
            Box(
                Modifier
                    .fillMaxWidth()
                    .height(3.dp)
                    .background(MaterialTheme.colorScheme.primary),
            )
            Column(Modifier.padding(16.dp)) {
                Text(
                    "12 SEP 2026",
                    style = ArchiveMeta,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(Modifier.height(12.dp))
                val paper = MaterialTheme.colorScheme.surfaceContainer
                val sun = MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)
                val hillFar = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.28f)
                val hillNear = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.42f)
                Canvas(
                    Modifier
                        .fillMaxWidth()
                        .height(88.dp)
                        .clip(MaterialTheme.shapes.small),
                ) {
                    drawRect(paper)
                    drawCircle(
                        sun,
                        radius = size.minDimension * SUN_RADIUS,
                        center = Offset(size.width * SUN_X, size.height * SUN_Y),
                    )
                    drawCircle(
                        hillFar,
                        radius = size.width * HILL_FAR_RADIUS,
                        center = Offset(size.width * HILL_FAR_X, size.height * HILL_FAR_Y),
                    )
                    drawCircle(
                        hillNear,
                        radius = size.width * HILL_NEAR_RADIUS,
                        center = Offset(size.width * HILL_NEAR_X, size.height * HILL_NEAR_Y),
                    )
                }
            }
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

    Card(shape = MaterialTheme.shapes.extraLarge, modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp)) {
            Text("Connect your Telegram app", style = MaterialTheme.typography.titleLarge)
            Spacer(Modifier.height(4.dp))
            Text(
                "Telegram receives these credentials to authenticate your app. " +
                    "Local metadata stays in app-private storage and is not separately encrypted by TeleStash. " +
                    "TDLib's local database key is wrapped by Android Keystore.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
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
            Spacer(Modifier.height(12.dp))
            Button(
                onClick = { vm.saveCredentials(apiId, apiHash) },
                enabled = idValid && hashValid && !saving,
                modifier = Modifier.fillMaxWidth(),
            ) {
                if (saving) {
                    CircularProgressIndicator(Modifier.size(16.dp), strokeWidth = 2.dp)
                    Spacer(Modifier.width(8.dp))
                    Text("Connecting…")
                } else {
                    Text("Continue")
                }
            }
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
                    contentDescription = if (visible) "Hide api_hash" else "Show api_hash",
                )
            }
        },
        isError = value.isNotEmpty() && !valid,
        supportingText = {
            if (value.isNotEmpty() && !valid) Text("Looks too short - copy the full api_hash")
        },
        singleLine = true,
        enabled = enabled,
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
        Icon(
            icon,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(20.dp),
        )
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
