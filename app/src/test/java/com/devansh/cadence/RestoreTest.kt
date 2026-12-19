package com.devansh.cadence

import android.app.Application
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.devansh.cadence.data.AppDatabase
import com.devansh.cadence.data.CadenceRepository
import com.devansh.cadence.data.DataSnapshot
import com.devansh.cadence.data.ExpenseEntry
import com.devansh.cadence.data.SessionManager
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], application = Application::class)
class RestoreTest {
    private val context = ApplicationProvider.getApplicationContext<Application>()
    private val db = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java).build()
    private val session = SessionManager(context)
    private val repository = CadenceRepository(db, session)

    private val backup = DataSnapshot(
        expenses = listOf(ExpenseEntry(ownerId = "old", date = "2026-01-01", description = "from backup", amount = 2.0)),
    )

    private suspend fun expenses() =
        db.expenseDao().allOnce(session.ownerId.value).map { it.description }

    private suspend fun addExpenseOnPhone() = db.expenseDao().insert(
        ExpenseEntry(ownerId = session.ownerId.value, date = "2026-01-02", description = "on phone", amount = 1.0),
    )

    @Test
    fun firstSignInKeepsSignedOutEntries() = runBlocking {
        addExpenseOnPhone()
        repository.adoptSignedOutData("google-id")
        session.signIn("google-id")
        assertEquals(listOf("on phone"), expenses())
    }

    @Test
    fun restoreReplacesLocalData() = runBlocking {
        addExpenseOnPhone()
        repository.importSnapshot(backup)
        assertEquals(listOf("from backup"), expenses())
    }

    @Test
    fun failedRestoreKeepsLocalData() = runBlocking {
        addExpenseOnPhone()
        // Make the last step of the import fail, after the old data was deleted.
        db.openHelper.writableDatabase.execSQL(
            "CREATE TRIGGER boom BEFORE INSERT ON expense_entries BEGIN SELECT RAISE(ABORT, 'boom'); END",
        )
        assertTrue(runCatching { repository.importSnapshot(backup) }.isFailure)
        assertEquals(listOf("on phone"), expenses())
    }
}
