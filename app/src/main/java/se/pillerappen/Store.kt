package se.pillerappen

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

/** Sparar mediciner och doser lokalt på telefonen (SharedPreferences som JSON). */
class Store(context: Context) {
    private val prefs = context.applicationContext.getSharedPreferences("piller", Context.MODE_PRIVATE)

    fun medicines(): List<Medicine> {
        val json = prefs.getString(KEY_MEDICINES, null) ?: return DEFAULTS
        val arr = JSONArray(json)
        return (0 until arr.length()).map { i ->
            val o = arr.getJSONObject(i)
            Medicine(
                id = o.getString("id"),
                name = o.getString("name"),
                intervalMinutes = o.getInt("intervalMinutes"),
                maxPerDay = o.optInt("maxPerDay", 0),
                note = o.optString("note", ""),
                // Mediciner sparade före version 1.1 saknar färg.
                color = o.optInt("color", DEFAULTS.firstOrNull { it.id == o.getString("id") }?.color ?: (i % Hues.all.size)),
            )
        }
    }

    fun saveMedicines(list: List<Medicine>) {
        val arr = JSONArray()
        list.forEach {
            arr.put(
                JSONObject()
                    .put("id", it.id)
                    .put("name", it.name)
                    .put("intervalMinutes", it.intervalMinutes)
                    .put("maxPerDay", it.maxPerDay)
                    .put("note", it.note)
                    .put("color", it.color)
            )
        }
        prefs.edit().putString(KEY_MEDICINES, arr.toString()).apply()
    }

    fun upsertMedicine(med: Medicine) {
        val list = medicines().toMutableList()
        val i = list.indexOfFirst { it.id == med.id }
        if (i >= 0) list[i] = med else list.add(med)
        saveMedicines(list)
    }

    fun deleteMedicine(id: String) {
        saveMedicines(medicines().filterNot { it.id == id })
        saveDoses(doses().filterNot { it.medicineId == id })
    }

    fun doses(): List<Dose> {
        val json = prefs.getString(KEY_DOSES, null) ?: return emptyList()
        val arr = JSONArray(json)
        return (0 until arr.length()).map { i ->
            val o = arr.getJSONObject(i)
            Dose(o.getLong("id"), o.getString("medicineId"), o.getLong("time"))
        }
    }

    private fun saveDoses(list: List<Dose>) {
        // Behåll en vecka bakåt; äldre doser påverkar inget.
        val cutoff = System.currentTimeMillis() - 7 * DoseLogic.DAY_MS
        val arr = JSONArray()
        list.filter { it.time >= cutoff }.sortedBy { it.time }.forEach {
            arr.put(JSONObject().put("id", it.id).put("medicineId", it.medicineId).put("time", it.time))
        }
        prefs.edit().putString(KEY_DOSES, arr.toString()).apply()
    }

    fun addDose(medicineId: String, time: Long): Dose {
        val existing = doses()
        val id = maxOf(System.nanoTime(), (existing.maxOfOrNull { it.id } ?: 0L) + 1)
        val dose = Dose(id, medicineId, time)
        saveDoses(existing + dose)
        return dose
    }

    fun removeDose(id: Long) = saveDoses(doses().filterNot { it.id == id })

    /** Senaste tidpunkt som en "kan tas igen"-notis visades för, per medicin. */
    fun notifiedAt(medicineId: String): Long = prefs.getLong("notified_$medicineId", 0L)

    fun setNotifiedAt(medicineId: String, time: Long) =
        prefs.edit().putLong("notified_$medicineId", time).apply()

    companion object {
        private const val KEY_MEDICINES = "medicines"
        private const val KEY_DOSES = "doses"

        val DEFAULTS = listOf(
            Medicine(
                id = "paracetamol",
                name = "Paracetamol",
                intervalMinutes = 4 * 60,
                maxPerDay = 4,
                note = "T.ex. Alvedon, Panodil. Vuxna: 500–1000 mg var 4–6 h, högst 4 doser (4 g) per dygn.",
                color = 0,
            ),
            Medicine(
                id = "ipren",
                name = "Ipren",
                intervalMinutes = 4 * 60,
                maxPerDay = 3,
                note = "Ibuprofen. Vuxna: 200–400 mg var 4–6 h, högst 1200 mg per dygn (3 doser à 400 mg).",
                color = 1,
            ),
        )
    }
}
