package ar.patorod.casacontrol.ui.panel

data class Tv(val id: String, val room: String, val brand: String, val on: Boolean, val nowShowing: String? = null)
data class Light(val id: String, val name: String, val on: Boolean)

enum class ScheduleTarget { LIGHT, TV, ALL }

data class Schedule(
    val id: String,
    val time: String,
    val days: String,
    val description: String,
    val target: ScheduleTarget,
    val enabled: Boolean,
)

data class CasaState(
    val time: String,
    val date: String,
    val year: String = "2026",
    val place: String = "Casa",
    val tvs: List<Tv>,
    val lights: List<Light>,
    val schedules: List<Schedule>,
    val nowPlaying: String? = null,
    val pcOn: Boolean = false,
) {
    /** Resumen mínimo para la pantalla de bloqueo, solo si hay algo prendido. */
    val summary: String?
        get() {
            val parts = buildList {
                val lightsOn = lights.count { it.on }
                if (lightsOn > 0) add(if (lightsOn == 1) "1 luz prendida" else "$lightsOn luces prendidas")
                tvs.filter { it.on }.forEach { add("Tele ${it.room.lowercase()} prendida") }
            }
            return parts.takeIf { it.isNotEmpty() }?.joinToString(" · ")
        }
}

/** Apps de streaming que se ofrecen como acceso directo en cada tele. */
val StreamingApps = listOf("Netflix", "YouTube", "Disney+", "Prime Video")

object SampleCasa {
    val state = CasaState(
        time = "21:04",
        date = "viernes, 18 de diciembre",
        tvs = listOf(
            Tv("living", "Living", "Philips", on = false),
            Tv("dormitorio", "Dormitorio", "Noblex", on = false),
        ),
        lights = listOf(
            Light("living", "Living", on = true),
            Light("cocina", "Cocina", on = false),
            Light("dormitorio", "Dormitorio", on = false),
            Light("patio", "Patio", on = true),
        ),
        schedules = listOf(
            Schedule("1", "19:30", "Todos los días", "Prender luz del living", ScheduleTarget.LIGHT, enabled = true),
            Schedule("2", "20:00", "Todos los días", "Prender luz del patio", ScheduleTarget.LIGHT, enabled = true),
            Schedule("3", "01:00", "Dom a jue", "Apagar tele del dormitorio", ScheduleTarget.TV, enabled = true),
            Schedule("4", "01:30", "Todos los días", "Apagar todo", ScheduleTarget.ALL, enabled = false),
        ),
    )
}
