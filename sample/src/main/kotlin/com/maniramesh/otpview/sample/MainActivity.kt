package com.maniramesh.otpview.sample

import android.os.Bundle
import android.view.LayoutInflater
import android.widget.Toast
import androidx.activity.compose.setContent
import androidx.appcompat.app.AppCompatActivity
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.maniramesh.otpview.OtpView
import com.maniramesh.otpview.compose.OtpField
import com.maniramesh.otpview.compose.OtpFieldDefaults

private const val DEMO_CODE = "123456"

class MainActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            MaterialTheme(colorScheme = if (isSystemInDarkTheme()) darkColorScheme() else lightColorScheme()) {
                Surface(modifier = Modifier.fillMaxSize()) {
                    DemoScreen()
                }
            }
        }
    }
}

@Composable
private fun DemoScreen() {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .imePadding()
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Section("Compose") { VerifyCodeDemo() }
        HorizontalDivider()
        Section("Compose · custom cells") { UnderlineDemo() }
        HorizontalDivider()
        Section("View (XML)") { XmlDemo() }
    }
}

@Composable
private fun VerifyCodeDemo() {
    var code by rememberSaveable { mutableStateOf("") }
    var isError by rememberSaveable { mutableStateOf(false) }

    OtpField(
        value = code,
        onValueChange = {
            code = it
            isError = false
        },
        autoFocus = true,
        isError = isError,
        onComplete = { isError = it != DEMO_CODE },
    )
    Text(
        text = if (isError) "That's not it. Try $DEMO_CODE." else "Type or paste $DEMO_CODE",
        style = MaterialTheme.typography.bodySmall,
        color = if (isError) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant,
    )
}

@Composable
private fun UnderlineDemo() {
    var pin by rememberSaveable { mutableStateOf("") }
    OtpField(
        value = pin,
        onValueChange = { pin = it },
        length = 4,
        mask = '•',
        cellSpacing = 16.dp,
        cell = { state -> OtpFieldDefaults.UnderlineCell(state) },
    )
}

@Composable
private fun XmlDemo() {
    AndroidView(
        modifier = Modifier.fillMaxWidth(),
        factory = { context ->
            LayoutInflater.from(context).inflate(R.layout.view_otp_demo, null).apply {
                findViewById<OtpView>(R.id.otp_box).setOnCompleteListener { code ->
                    Toast.makeText(context, "Entered $code", Toast.LENGTH_SHORT).show()
                }
            }
        },
    )
}

@Composable
private fun Section(title: String, content: @Composable () -> Unit) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text(title, style = MaterialTheme.typography.titleSmall)
        content()
    }
}
