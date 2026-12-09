package com.example.elmdiag.data
import android.content.Context
import com.example.elmdiag.domain.PidDefinition
import org.json.JSONArray
/** Loads user-editable OBD PID definitions from assets/pids.json. */
class PidCatalog(private val context:Context) {
 fun load():List<PidDefinition> {
  val array=JSONArray(context.assets.open("pids.json").bufferedReader().use { it.readText() })
  return buildList { for(i in 0 until array.length()) { val p=array.getJSONObject(i); add(PidDefinition(p.getString("pid"),p.getString("name"),p.optString("unit"),p.optString("description"),p.getString("formula"))) } }
 }
}
