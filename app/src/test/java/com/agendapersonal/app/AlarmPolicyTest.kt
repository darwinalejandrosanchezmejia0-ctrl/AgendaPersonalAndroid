package com.agendapersonal.app

import com.agendapersonal.app.alarm.AlarmActionOutcome
import com.agendapersonal.app.alarm.AlarmPolicy
import com.agendapersonal.app.data.model.AgendaItemEntity
import com.agendapersonal.app.data.model.AgendaType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AlarmPolicyTest {

    private fun sampleItem(snoozeCount: Int = 0) = AgendaItemEntity(
        id = 42L,
        type = AgendaType.ACTIVIDAD,
        title = "Revisión semanal",
        scheduledAtMillis = 1_000_000L,
        alarmEnabled = true,
        snoozeCount = snoozeCount
    )

    @Test
    fun allowsUpToThreeFiveMinuteSnoozesAndBlocksFourth() {
        var current = sampleItem(0)
        val now = 2_000_000L

        for (expectedCount in 1..3) {
            assertTrue(AlarmPolicy.canSnooze(current))
            val outcome = AlarmPolicy.applySnooze(current, now + expectedCount * 1000L)
            assertTrue(outcome is AlarmActionOutcome.Snoozed)
            current = (outcome as AlarmActionOutcome.Snoozed).updatedItem
            assertEquals(expectedCount, current.snoozeCount)
            assertEquals(
                now + expectedCount * 1000L + AlarmPolicy.SNOOZE_DURATION_MILLIS,
                current.nextAlarmAtMillis
            )
        }

        assertFalse(AlarmPolicy.canSnooze(current))
        val fourth = AlarmPolicy.applySnooze(current, now + 9000L)
        assertTrue(fourth is AlarmActionOutcome.MaxSnoozesReached)
    }

    @Test
    fun dismissDeletesAssociatedItemId() {
        val item = sampleItem(snoozeCount = 3)
        val outcome = AlarmPolicy.applyDismiss(item)
        assertTrue(outcome is AlarmActionOutcome.DismissedAndDeleted)
        assertEquals(42L, (outcome as AlarmActionOutcome.DismissedAndDeleted).deletedItemId)
    }
}
