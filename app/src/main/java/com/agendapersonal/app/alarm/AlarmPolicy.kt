package com.agendapersonal.app.alarm

import com.agendapersonal.app.data.model.AgendaItemEntity

sealed interface AlarmActionOutcome {
    data class Snoozed(val updatedItem: AgendaItemEntity) : AlarmActionOutcome
    data class MaxSnoozesReached(val item: AgendaItemEntity) : AlarmActionOutcome
    data class DismissedAndDeleted(val deletedItemId: Long) : AlarmActionOutcome
}

object AlarmPolicy {
    const val MAX_SNOOZES = 3
    const val SNOOZE_DURATION_MILLIS = 5 * 60 * 1000L

    fun canSnooze(item: AgendaItemEntity): Boolean = item.snoozeCount < MAX_SNOOZES

    fun applySnooze(item: AgendaItemEntity, nowMillis: Long): AlarmActionOutcome {
        if (!canSnooze(item)) {
            return AlarmActionOutcome.MaxSnoozesReached(item)
        }
        val nextAlarm = nowMillis + SNOOZE_DURATION_MILLIS
        val updated = item.copy(
            snoozeCount = item.snoozeCount + 1,
            nextAlarmAtMillis = nextAlarm,
            updatedAtMillis = nowMillis
        )
        return AlarmActionOutcome.Snoozed(updated)
    }

    fun applyDismiss(item: AgendaItemEntity): AlarmActionOutcome {
        return AlarmActionOutcome.DismissedAndDeleted(item.id)
    }
}
