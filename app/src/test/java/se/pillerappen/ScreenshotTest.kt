package se.pillerappen

import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.dp
import com.github.takahirom.roborazzi.captureRoboImage
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.time.LocalDate
import java.time.ZoneId

/** Ritar appen med påhittade doser, så att utseendet går att granska utan telefon. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = PHONE)
class ScreenshotTest {
    @get:Rule
    val rule = createComposeRule()

    private val now = LocalDate.of(2026, 1, 14).atTime(15, 28).atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
    private val meds = Store.DEFAULTS
    private fun dose(id: Long, med: String, minutesAgo: Int) = Dose(id, med, now - minutesAgo * DoseLogic.MINUTE_MS)
    private val doses = listOf(
        dose(1, "paracetamol", 106),
        dose(2, "ipren", 265),
        dose(3, "paracetamol", 395),
        dose(4, "ipren", 1010),
        dose(5, "paracetamol", 1130),
    )

    @Composable
    private fun Home(
        meds: List<Medicine> = this.meds,
        doses: List<Dose> = this.doses,
        update: Updates.Release? = null,
    ) = PillerTheme {
        HomeScreen(
            meds, doses, now, "1.1.0", update, SnackbarHostState(),
            {}, {}, {}, {}, {}, {}, {}, {}, {}, {},
        )
    }

    private fun shot(name: String) = rule.onRoot().captureRoboImage("build/skarmbilder/$name.png")

    @Test
    fun ljust() {
        rule.setContent { Home() }
        shot("ljust")
    }

    @Test
    @Config(qualifiers = "w411dp-h891dp-night-xxhdpi")
    fun morkt() {
        rule.setContent { Home() }
        shot("morkt")
    }

    @Test
    fun forstaStart() {
        rule.setContent { Home(doses = emptyList()) }
        shot("forsta-start")
    }

    @Test
    @Config(qualifiers = "w411dp-h2200dp-xhdpi")
    fun helaListan() {
        val extra = listOf(
            Medicine("a", "Nezeril", 8 * 60, 3, color = 2),
            Medicine("b", "Bafucin", 2 * 60, 0, color = 3),
            Medicine("c", "Mollipect", 6 * 60, 4, "Hostmedicin.", color = 4),
            Medicine("d", "Bisolvon", 8 * 60, 3, color = 5),
        )
        rule.setContent {
            Home(
                meds = meds + extra,
                doses = doses + dose(6, "a", 30) + dose(7, "b", 100) + dose(8, "c", 350) + dose(9, "d", 200),
                update = Updates.Release("1.2.0", "", "", "Nytt i den här versionen\n- En sak\n- En annan sak"),
            )
        }
        shot("hela-listan")
    }

    @Test
    @Config(qualifiers = "w320dp-h1400dp-xhdpi", fontScale = 1.5f)
    fun litenSkarmStorText() {
        rule.setContent { Home() }
        shot("liten-skarm-stor-text")
    }

    @Test
    fun andra() {
        rule.setContent {
            PillerTheme {
                Surface(color = MaterialTheme.colorScheme.surfaceContainer) {
                    androidx.compose.foundation.layout.Box(Modifier.padding(top = 24.dp)) {
                        EditMedicineForm(meds[1], {}, {})
                    }
                }
            }
        }
        shot("andra")
    }

    @Test
    fun dosering() {
        rule.setContent { Home(meds = meds.take(1), doses = doses.filter { it.medicineId == "paracetamol" }) }
        rule.onNodeWithContentDescription("Visa dosering").performClick()
        rule.waitForIdle()
        shot("dosering")
    }
}

private const val PHONE = "w411dp-h891dp-xxhdpi"
