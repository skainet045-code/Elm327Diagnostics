package com.example.elmdiag.widget
import android.content.Context
import android.content.Intent
import androidx.compose.ui.graphics.Color
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.glance.Button
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.appwidget.action.actionStartActivity
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetManager
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.provideContent
import androidx.glance.state.PreferencesGlanceStateDefinition
import androidx.glance.appwidget.state.updateAppWidgetState
import androidx.glance.background
import androidx.glance.currentState
import androidx.glance.layout.Column
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import androidx.glance.unit.ColorProvider
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.elmdiag.MainActivity
private val statusKey = stringPreferencesKey("vehicle_status")
private val serviceHoursKey = stringPreferencesKey("service_hours")
private val batteryKey = stringPreferencesKey("battery_voltage")
data class TorqmaxWidgetSnapshot(val vehicleStatus: String, val serviceHoursRemaining: String, val batteryVoltage: String)
class TorqmaxHomeWidget : GlanceAppWidget() {
 override val stateDefinition = PreferencesGlanceStateDefinition
 override suspend fun provideGlance(context: Context, id: GlanceId) {
  provideContent {
   val prefs = currentState<Preferences>()
   Column(modifier = GlanceModifier.fillMaxSize().background(ColorProvider(Color(0xFF11110F))).padding(12.dp)) {
    Text("TORQMAX", style = TextStyle(color = ColorProvider(Color(0xFFE7C98B)), fontSize = 13.sp, fontWeight = FontWeight.Bold))
    Spacer(GlanceModifier.height(6.dp))
    Text(prefs[statusKey] ?: "Статус не получен", style = TextStyle(color = ColorProvider(Color(0xFFF3F0E8)), fontSize = 12.sp))
    Spacer(GlanceModifier.height(5.dp))
    Text("До ТО: ${prefs[serviceHoursKey] ?: "не настроено"}", style = TextStyle(color = ColorProvider(Color(0xFFE7C98B)), fontSize = 11.sp))
    Text("АКБ: ${prefs[batteryKey] ?: "нет данных"}", style = TextStyle(color = ColorProvider(Color(0xFFB8B4AA)), fontSize = 11.sp))
    Spacer(GlanceModifier.height(8.dp))
    Button(text = "Открыть диагностику", onClick = actionStartActivity(Intent(context, MainActivity::class.java)))
   }
  }
 }
 companion object {
  suspend fun publish(context: Context, snapshot: TorqmaxWidgetSnapshot) {
   val manager = GlanceAppWidgetManager(context)
   manager.getGlanceIds(TorqmaxHomeWidget::class.java).forEach { glanceId ->
    updateAppWidgetState(context, glanceId) { prefs ->
     prefs[statusKey] = snapshot.vehicleStatus
     prefs[serviceHoursKey] = snapshot.serviceHoursRemaining
     prefs[batteryKey] = snapshot.batteryVoltage
    }
    TorqmaxHomeWidget().update(context, glanceId)
   }
  }
 }
}
class TorqmaxHomeWidgetReceiver : GlanceAppWidgetReceiver() {
 override val glanceAppWidget: GlanceAppWidget = TorqmaxHomeWidget()
}
