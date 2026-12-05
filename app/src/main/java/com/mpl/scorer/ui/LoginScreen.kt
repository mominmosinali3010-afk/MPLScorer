@file:OptIn(ExperimentalMaterial3Api::class)

package com.mpl.scorer.ui

import android.app.Activity
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.mpl.scorer.data.Repo
import com.mpl.scorer.data.Scoring
import kotlinx.coroutines.launch

@Composable
fun LoginScreen(onBack: () -> Unit, onAdminOk: () -> Unit) {
    val activity = LocalContext.current as Activity
    val scope = rememberCoroutineScope()
    var phone by remember { mutableStateOf("") }
    var code by remember { mutableStateOf("") }
    var verificationId by remember { mutableStateOf<String?>(null) }
    var error by remember { mutableStateOf("") }
    var loading by remember { mutableStateOf(false) }

    fun afterSignIn() {
        scope.launch {
            if (Repo.isAdmin()) {
                onAdminOk()
            } else {
                Repo.signOut()
                loading = false
                error = "Aa number admin list ma nathi"
            }
        }
    }

    Scaffold(topBar = {
        TopAppBar(title = { Text("Admin login") }, navigationIcon = { TextButton(onClick = onBack) { Text("Back") } })
    }) { pad ->
        Column(Modifier.padding(pad).padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            if (verificationId == null) {
                OutlinedTextField(
                    value = phone, onValueChange = { phone = it },
                    label = { Text("Mobile number") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                    modifier = Modifier.fillMaxWidth()
                )
                Button(
                    enabled = !loading,
                    onClick = {
                        val p = Scoring.normalizePhone(phone)
                        if (p == null) { error = "Number khotu che"; return@Button }
                        error = ""; loading = true
                        Repo.sendOtp(activity, p,
                            onCodeSent = { verificationId = it; loading = false },
                            onDone = { afterSignIn() },
                            onError = { error = it; loading = false })
                    }
                ) { Text("OTP moklo") }
            } else {
                OutlinedTextField(
                    value = code, onValueChange = { code = it },
                    label = { Text("OTP") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.fillMaxWidth()
                )
                Button(
                    enabled = !loading,
                    onClick = {
                        error = ""; loading = true
                        Repo.verifyCode(verificationId!!, code.trim(),
                            onDone = { afterSignIn() },
                            onError = { error = it; loading = false })
                    }
                ) { Text("Login") }
            }
            if (loading) LinearProgressIndicator(Modifier.fillMaxWidth())
            if (error.isNotEmpty()) Text(error, color = MaterialTheme.colorScheme.error)
        }
    }
}
