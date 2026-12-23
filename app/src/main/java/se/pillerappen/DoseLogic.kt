package se.pillerappen

/**
 * En medicin och hur ofta den får tas. maxPerDay = 0 betyder ingen gräns per dygn.
 * color är platsen i [Hues.all].
 */
data class Medicine(
    val id: String,
    val name: String,
    val intervalMinutes: Int,
    val maxPerDay: Int,
    val note: String = "",
    val color: Int = 0,
)

/** En tagen dos. time är millisekunder sedan epoch. */
data class Dose(val id: Long, val medicineId: String, val time: Long)

object DoseLogic {
    const val MINUTE_MS = 60_000L
    const val DAY_MS = 24L * 60 * MINUTE_MS

    private fun timesFor(med: Medicine, doses: List<Dose>): List<Long> =
        doses.filter { it.medicineId == med.id }.map { it.time }.sorted()

    fun lastDose(med: Medicine, doses: List<Dose>): Long? = timesFor(med, doses).lastOrNull()

    /** Antal doser under de senaste 24 timmarna (fram till och med [now]). */
    fun countLast24h(med: Medicine, doses: List<Dose>, now: Long): Int =
        doses.count { it.medicineId == med.id && it.time > now - DAY_MS && it.time <= now }

    /**
     * Tidigaste tidpunkt då nästa dos får tas, eller null om medicinen aldrig tagits.
     * Både minsta tid mellan doser och högsta antal doser per 24 timmar räknas med.
     */
    fun nextAllowed(med: Medicine, doses: List<Dose>): Long? {
        val times = timesFor(med, doses)
        if (times.isEmpty()) return null
        var next = times.last() + med.intervalMinutes * MINUTE_MS
        if (med.maxPerDay > 0) {
            // Doser som fortfarande ligger inom 24-timmarsfönstret när intervallet gått ut.
            val window = times.filter { it > next - DAY_MS }
            if (window.size >= med.maxPerDay) {
                // Den äldsta dosen som måste falla ur fönstret innan en ny dos ryms.
                next = maxOf(next, window[window.size - med.maxPerDay] + DAY_MS)
            }
        }
        return next
    }

    /** Varning om en dos vid [time] bryter mot intervallet eller dygnsgränsen, annars null. */
    fun warningFor(med: Medicine, doses: List<Dose>, time: Long): String? {
        val times = timesFor(med, doses)
        val interval = med.intervalMinutes * MINUTE_MS
        val tooClose = times.minByOrNull { kotlin.math.abs(it - time) }
            ?.takeIf { kotlin.math.abs(it - time) < interval }
        if (tooClose != null) {
            val gap = kotlin.math.abs(time - tooClose)
            return "Det är bara ${Format.duration(gap)} mellan den här dosen och en annan. " +
                "Rekommenderat är minst ${Format.interval(med.intervalMinutes)}."
        }
        if (med.maxPerDay > 0) {
            // Kontrollera varje 24-timmarsfönster som den nya dosen hamnar i.
            val all = (times + time).sorted()
            for (start in all) {
                val inWindow = all.count { it >= start && it < start + DAY_MS }
                if (inWindow > med.maxPerDay && time >= start && time < start + DAY_MS) {
                    return "Då blir det fler än ${med.maxPerDay} doser på ett dygn, " +
                        "vilket är mer än rekommenderat."
                }
            }
        }
        return null
    }
}
