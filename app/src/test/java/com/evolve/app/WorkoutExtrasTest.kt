package com.evolve.app

import com.evolve.app.data.WorkoutExtras
import com.evolve.app.reminders.ReminderScheduler
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.LocalDateTime

class WorkoutExtrasTest {

    @Test
    fun `guarda y quita el RPE de una serie`() {
        val extras = WorkoutExtras()
            .withRpe("0001", 1, 8)
            .withRpe("0001", 2, 9)
        assertEquals(8, extras.rpeOf("0001", 1))
        assertEquals(8.5, extras.averageRpe!!, 0.0)

        val cleared = extras.withRpe("0001", 1, null)
        assertNull(cleared.rpeOf("0001", 1))
        assertEquals(9, cleared.rpeOf("0001", 2))
    }

    @Test
    fun `el RPE se limita a 1-10`() {
        val extras = WorkoutExtras().withRpe("x", 1, 15).withRpe("x", 2, 0)
        assertEquals(10, extras.rpeOf("x", 1))
        assertEquals(1, extras.rpeOf("x", 2))
    }

    @Test
    fun `sobrevive a guardar y leer`() {
        val original = WorkoutExtras().withNotes("Me dolió el hombro").withRpe("0002", 3, 7)
        val restored = WorkoutExtras.decode(WorkoutExtras.encode(original))
        assertEquals(original, restored)
    }

    @Test
    fun `datos corruptos no rompen la sesion`() {
        assertEquals(WorkoutExtras(), WorkoutExtras.decode("{no es json"))
        assertEquals(WorkoutExtras(), WorkoutExtras.decode(null))
    }

    @Test
    fun `notas largas se recortan`() {
        val long = "a".repeat(WorkoutExtras.NOTES_MAX + 50)
        assertEquals(WorkoutExtras.NOTES_MAX, WorkoutExtras().withNotes(long).notes.length)
    }

    @Test
    fun `el recordatorio toca hoy si la hora no ha pasado y si no mañana`() {
        val morning = LocalDateTime.of(2026, 11, 22, 9, 0)
        assertEquals(LocalDateTime.of(2026, 11, 22, 18, 0), ReminderScheduler.nextTrigger(morning, 18, 0))

        val night = LocalDateTime.of(2026, 11, 22, 20, 0)
        assertEquals(LocalDateTime.of(2026, 11, 23, 18, 0), ReminderScheduler.nextTrigger(night, 18, 0))

        val exact = LocalDateTime.of(2026, 11, 22, 18, 0)
        assertEquals(LocalDateTime.of(2026, 11, 23, 18, 0), ReminderScheduler.nextTrigger(exact, 18, 0))
    }
}
