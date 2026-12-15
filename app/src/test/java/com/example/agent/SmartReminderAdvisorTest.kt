package com.example.agent

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class SmartReminderAdvisorTest {

    @Test
    fun companionHelpers_classifyCasualVsExamDeadlines() {
        assertTrue(SmartReminderAdvisor.looksLikeCasualReminder("Movie night with friends"))
        assertTrue(SmartReminderAdvisor.looksLikeCasualReminder("আজ রাতে সিনেমা দেখব"))
        assertFalse(SmartReminderAdvisor.looksLikeCasualReminder("Physics midterm exam"))

        assertTrue(SmartReminderAdvisor.looksLikeExamOrDeadline("Final Physics Exam tomorrow"))
        assertTrue(SmartReminderAdvisor.looksLikeExamOrDeadline("কাল আমার পরীক্ষা আছে"))
        assertFalse(SmartReminderAdvisor.looksLikeExamOrDeadline("Buy groceries"))
    }

    @Test
    fun evaluateAndSaveReminder_flags48HourConflictUnlessForceConfirmed() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val advisor = SmartReminderAdvisor(context)

        val now = System.currentTimeMillis()
        val examTime = now + 8L * 60L * 60L * 1000L
        val movieTime = now + 10L * 60L * 60L * 1000L

        val deadlineResult = advisor.evaluateAndSaveReminder(
            title = "Algorithms Final Exam",
            dueAtMillis = examTime,
            isExamOrDeadline = true,
            addressName = "Sir"
        )
        assertTrue(deadlineResult is ReminderSaveResult.Saved)

        val casualBlocked = advisor.evaluateAndSaveReminder(
            title = "Late night movie",
            dueAtMillis = movieTime,
            isExamOrDeadline = false,
            addressName = "Sir",
            forceConfirm = false
        )
        assertTrue(casualBlocked is ReminderSaveResult.ConflictNeedsConfirmation)
        val conflict = casualBlocked as ReminderSaveResult.ConflictNeedsConfirmation
        assertTrue(conflict.conflictingDeadlines.any { it.title == "Algorithms Final Exam" })
        assertTrue(conflict.butlerWarning.contains("Algorithms Final Exam"))

        val casualConfirmed = advisor.evaluateAndSaveReminder(
            title = "Late night movie",
            dueAtMillis = movieTime,
            isExamOrDeadline = false,
            addressName = "Sir",
            forceConfirm = true
        )
        assertTrue(casualConfirmed is ReminderSaveResult.Saved)

        // Cleanup inserted test rows
        advisor.deleteReminder((deadlineResult as ReminderSaveResult.Saved).reminder.id)
        advisor.deleteReminder((casualConfirmed as ReminderSaveResult.Saved).reminder.id)
    }
}
