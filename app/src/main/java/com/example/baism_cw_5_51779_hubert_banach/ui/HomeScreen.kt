package com.example.baism_cw_5_51779_hubert_banach.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.baism_cw_5_51779_hubert_banach.model.Api
import com.example.baism_cw_5_51779_hubert_banach.model.CryptoManager
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import javax.crypto.SecretKey

private object Session {
    var aesKey: SecretKey? = null
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
@Preview
fun HomeScreen() {
    var status by remember { mutableStateOf("Zacznij od korku 1.") }
    var encrypted by rememberSaveable { mutableStateOf("") }
    var decrypted by rememberSaveable { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    var message by rememberSaveable { mutableStateOf("") }

    fun log(line: String) {
        status += "\n$line"
    }
    fun run(title: String, action: suspend () -> Unit) {
        busy = true
        status = title
        scope.launch {
            try {
                action()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                log("Błąd ${e.message ?: e.javaClass.simpleName}")
            } finally {
                busy = false
            }
        }
    }

    MaterialTheme {
        Surface(Modifier.fillMaxSize()) {
            Scaffold(
                topBar = { TopAppBar(title = { Text("Szyfrator i deszyfrator RSA/AES") }, modifier = Modifier.fillMaxWidth(), colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                    titleContentColor = MaterialTheme.colorScheme.primary
                )) }
            ) { innerPadding ->
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                        .verticalScroll(rememberScrollState())
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text("Krok 1:", style = MaterialTheme.typography.titleLarge)
                    Button(
                        enabled = !busy,
                        modifier = Modifier.fillMaxWidth(),
                        onClick = {
                            run("Wysyłanie klucza RSA do serwera") {
                                val publicKey = withContext(Dispatchers.IO) {
                                    CryptoManager.publicKeyBase64()
                                }
                                val result = withContext(Dispatchers.IO) {Api.registerKey(publicKey)}
                                log("Klucz wysłany, status: $result")
                            }
                        }
                    ) { Text("Generuj i wyślij klucz RSA do API") }

                    Text("Krok 2:", style = MaterialTheme.typography.titleLarge)

                    Button(
                        enabled = !busy,
                        modifier = Modifier.fillMaxWidth(),
                        onClick = {
                            run("Krok 2.: wspólny secretKey") {
                                Session.aesKey = null
                                val secret = withContext(Dispatchers.IO) { Api.getSecret() }
                                val key =
                                    withContext(Dispatchers.IO) { CryptoManager.decryptSecret(secret) }
                                Session.aesKey = key
                                log("Klucz AES zapisany, długość ${key.encoded.size * 8} bitów")
                            }
                        }
                    ) { Text("Odbierz wspólny klucz AES") }

                    Text("Krok 3:", style = MaterialTheme.typography.titleLarge)
                    Button(
                        enabled = !busy,
                        modifier = Modifier.fillMaxWidth(),
                        onClick = {
                            run("Krok 3.: Odszyfrowanie wiadomości z API") {
                                encrypted = ""
                                decrypted = ""
                                val key = Session.aesKey

                                if (key == null) {
                                    log("Najpierw krok 2.")
                                } else {
                                    encrypted = withContext(Dispatchers.IO) { Api.getMessage() }
                                    decrypted = CryptoManager.decryptMessage(encrypted, key)
                                    log("Wiadomość odszyfrowana.")
                                }
                            }
                        }
                    ) { Text("Odbierz i odszyfruj wiadomosc") }

                    if (busy) LinearProgressIndicator(Modifier.fillMaxWidth())

                    OutlinedTextField(
                        value = message,
                        onValueChange = { message = it},
                        label = { Text("Wiadomość do zaszyfrowania") },
                        modifier = Modifier.fillMaxWidth()
                    )

                    Button(
                        enabled = !busy && message.isNotBlank(),
                        modifier = Modifier.fillMaxWidth(),
                        onClick = {
                            run("Wysyłanie wiadomości") {
                                val key = Session.aesKey
                                if (key == null) {
                                    log("Najpierw krok 2.")
                                } else {
                                    val encryptedMessage = CryptoManager.encryptMessage(message, key)
                                    val received = withContext(Dispatchers.IO) {Api.postMessage(encryptedMessage)}
                                    log("Serwer odczytał: ${received}")
                                }
                            }
                        }
                    ) { Text("Zaszyfruj i wyślij") }

                    OutlinedTextField(
                        value = encrypted,
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("Zaszyfrowana wiadomość") }, //Base64
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = decrypted,
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("Zaszyfrowana wiadomość") }, //Base64
                        modifier = Modifier.fillMaxWidth()
                    )

                    Text("Status", style = MaterialTheme.typography.titleLarge)
                    Text(status, style = MaterialTheme.typography.bodyLarge)
                }
            }
        }
    }
}