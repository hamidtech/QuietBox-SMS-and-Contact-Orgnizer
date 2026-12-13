package com.example.ui.components

import android.app.DatePickerDialog
import android.app.TimePickerDialog
import android.text.format.DateFormat
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.platform.LocalContext
import java.util.Calendar

@Composable
fun ScheduleSmsDialog(onDismiss: () -> Unit, initialTime: Long? = null, onPick: (Long) -> Unit) {
    val context = LocalContext.current
    val dismiss by rememberUpdatedState(onDismiss)
    val schedule by rememberUpdatedState(onPick)

    DisposableEffect(context) {
        val chosen = Calendar.getInstance().apply {
            if (initialTime != null && initialTime > System.currentTimeMillis()) timeInMillis = initialTime
            else add(Calendar.MINUTE, 5)
        }
        var timePicker: TimePickerDialog? = null
        val datePicker = DatePickerDialog(
            context,
            { _, year, month, day ->
                chosen.set(year, month, day)
                timePicker = TimePickerDialog(
                    context,
                    { _, hour, minute ->
                        chosen.set(Calendar.HOUR_OF_DAY, hour)
                        chosen.set(Calendar.MINUTE, minute)
                        chosen.set(Calendar.SECOND, 0)
                        chosen.set(Calendar.MILLISECOND, 0)
                        schedule(chosen.timeInMillis)
                    }, chosen.get(Calendar.HOUR_OF_DAY), chosen.get(Calendar.MINUTE),
                    DateFormat.is24HourFormat(context)
                ).apply {
                    setOnCancelListener { dismiss() }
                    show()
                }
            }, chosen.get(Calendar.YEAR), chosen.get(Calendar.MONTH), chosen.get(Calendar.DAY_OF_MONTH)
        ).apply {
            this.datePicker.minDate = System.currentTimeMillis()
            setOnCancelListener { dismiss() }
            show()
        }
        onDispose {
            datePicker.dismiss()
            timePicker?.dismiss()
        }
    }
}
