package com.zirakusa.calculadora.tile

import android.app.KeyguardManager
import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.zirakusa.calculadora.MainActivity
import com.zirakusa.calculadora.R
import com.zirakusa.calculadora.data.AppLanguages
import com.zirakusa.calculadora.data.Entry
import com.zirakusa.calculadora.data.HistoryStore
import com.zirakusa.calculadora.ui.CalcColors
import com.zirakusa.calculadora.ui.CalcLook
import com.zirakusa.calculadora.ui.CalcTheme
import com.zirakusa.calculadora.ui.CalculatorState
import com.zirakusa.calculadora.ui.Display
import com.zirakusa.calculadora.ui.Key
import com.zirakusa.calculadora.ui.Keypad
import com.zirakusa.calculadora.ui.describeAll
import com.zirakusa.calculadora.ui.keyLabels

/**
 * The calculator over the lock screen (opened from the Quick Settings tile while the phone is locked): plain sums only,
 * nothing read or saved (no history, no draft). «Desbloquear y abrir» asks for the lock and then opens the whole app.
 * It stays out of the recent apps.
 */
class LockedCalculatorActivity : ComponentActivity() {
    override fun attachBaseContext(newBase: android.content.Context) = super.attachBaseContext(AppLanguages.wrap(newBase))

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) setShowWhenLocked(true)
        else @Suppress("DEPRECATION") window.addFlags(WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED)
        CalcLook.load(this)
        enableEdgeToEdge()
        setContent { CalcTheme { LockedCalculator(remember { CalculatorState(NoHistory) }, ::unlockAndOpen) } }
    }

    private fun unlockAndOpen() {
        val keyguard = getSystemService(KeyguardManager::class.java)
        keyguard.requestDismissKeyguard(this, object : KeyguardManager.KeyguardDismissCallback() {
            override fun onDismissSucceeded() {
                startActivity(Intent(this@LockedCalculatorActivity, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                finish()
            }
        })
    }

    /** Over the lock screen nothing is kept. */
    private object NoHistory : HistoryStore {
        override fun read() = emptyList<Entry>()
        override fun write(entries: List<Entry>) {}
    }
}

/** The display and the basic keys, a line saying what is left out, and the way to the whole app. */
@Composable fun LockedCalculator(state: CalculatorState, onUnlock: () -> Unit) {
    val spoken = describeAll()
    Column(Modifier.fillMaxSize().background(CalcColors.Background).systemBarsPadding().padding(16.dp)) {
        Text(stringResource(R.string.locked_note), Modifier.fillMaxWidth(), color = CalcColors.Muted, fontSize = 13.sp, textAlign = TextAlign.Center)
        Display(state, Modifier.fillMaxWidth().weight(1f), editable = false)
        Keypad(Key.BASIC_WIDE, state::press, spoken::getValue, Modifier.fillMaxWidth(), labelOf = keyLabels(state), onLongKey = { state.clearAll() })
        Box(Modifier.fillMaxWidth().padding(top = 12.dp), contentAlignment = Alignment.Center) {
            Text(stringResource(R.string.locked_open), Modifier.clip(CircleShape).background(CalcColors.Chip).clickable(onClick = onUnlock)
                .padding(horizontal = 20.dp, vertical = 12.dp), color = CalcColors.Text)
        }
    }
}
