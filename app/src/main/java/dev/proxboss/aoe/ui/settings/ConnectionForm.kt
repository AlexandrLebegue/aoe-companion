package dev.proxboss.aoe.ui.settings

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import dev.proxboss.aoe.ui.common.AoeButton
import dev.proxboss.aoe.ui.common.AoeOutlinedButton
import androidx.compose.ui.unit.dp

@Composable
fun ConnectionForm(
    baseUrl: String,
    token: String,
    testState: ConnectionTestState,
    onBaseUrlChange: (String) -> Unit,
    onTokenChange: (String) -> Unit,
    onTest: () -> Unit,
    onSave: () -> Unit,
    saveLabel: String = "Enregistrer",
    reportBaseUrl: String? = null,
    onReportBaseUrlChange: ((String) -> Unit)? = null,
    reportKey: String? = null,
    onReportKeyChange: ((String) -> Unit)? = null,
) {
    var tokenVisible by remember { mutableStateOf(false) }
    var reportKeyVisible by remember { mutableStateOf(false) }

    Column(modifier = Modifier.fillMaxWidth()) {
        OutlinedTextField(
            value = baseUrl,
            onValueChange = onBaseUrlChange,
            modifier = Modifier.fillMaxWidth(),
            label = { Text("URL du serveur") },
            placeholder = { Text("http://adresse-du-serveur:8080") },
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri),
        )
        Spacer(Modifier.height(12.dp))
        OutlinedTextField(
            value = token,
            onValueChange = onTokenChange,
            modifier = Modifier.fillMaxWidth(),
            label = { Text("Jeton") },
            singleLine = true,
            visualTransformation = if (tokenVisible) VisualTransformation.None else PasswordVisualTransformation(),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
            trailingIcon = {
                IconButton(onClick = { tokenVisible = !tokenVisible }) {
                    Icon(
                        imageVector = if (tokenVisible) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                        contentDescription = if (tokenVisible) "Masquer le jeton" else "Afficher le jeton",
                    )
                }
            },
        )
        if (reportBaseUrl != null && onReportBaseUrlChange != null) {
            Spacer(Modifier.height(12.dp))
            OutlinedTextField(
                value = reportBaseUrl,
                onValueChange = onReportBaseUrlChange,
                modifier = Modifier.fillMaxWidth(),
                label = { Text("URL de remontée des bugs") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri),
                supportingText = {
                    Text("Serveur qui collecte les rapports (ex. http://192.168.1.63:8099)")
                },
            )
        }
        if (reportKey != null && onReportKeyChange != null) {
            Spacer(Modifier.height(12.dp))
            OutlinedTextField(
                value = reportKey,
                onValueChange = onReportKeyChange,
                modifier = Modifier.fillMaxWidth(),
                label = { Text("Clé de remontée de bugs") },
                singleLine = true,
                visualTransformation = if (reportKeyVisible) VisualTransformation.None else PasswordVisualTransformation(),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                supportingText = { Text("Fournie par le serveur AoE store (fichier report.token)") },
                trailingIcon = {
                    IconButton(onClick = { reportKeyVisible = !reportKeyVisible }) {
                        Icon(
                            imageVector = if (reportKeyVisible) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                            contentDescription = if (reportKeyVisible) {
                                "Masquer la clé de remontée de bugs"
                            } else {
                                "Afficher la clé de remontée de bugs"
                            },
                        )
                    }
                },
            )
        }
        Spacer(Modifier.height(16.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            AoeOutlinedButton(
                onClick = onTest,
                enabled = testState != ConnectionTestState.Testing,
            ) {
                if (testState == ConnectionTestState.Testing) {
                    CircularProgressIndicator(modifier = Modifier.width(16.dp).height(16.dp), strokeWidth = 2.dp)
                    Spacer(Modifier.width(8.dp))
                    Text("Test…")
                } else {
                    Text("Tester")
                }
            }
            Spacer(Modifier.width(12.dp))
            AoeButton(onClick = onSave) { Text(saveLabel) }
        }
        Spacer(Modifier.height(12.dp))
        when (testState) {
            ConnectionTestState.Idle -> Unit
            ConnectionTestState.Testing -> Text(
                "Connexion au serveur…",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            is ConnectionTestState.Success -> Text(
                "Connecté · ${testState.message}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.primary,
            )
            is ConnectionTestState.Failure -> Text(
                testState.message,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.error,
            )
        }
    }
}
