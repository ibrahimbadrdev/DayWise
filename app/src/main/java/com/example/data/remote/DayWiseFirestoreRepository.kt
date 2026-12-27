package com.example.data.remote

import com.example.data.local.PreferencesRepository
import com.example.data.repository.DayWiseDataRepository
import com.example.domain.AppLanguage
import com.example.domain.CurrencyOption
import com.example.domain.DateUtils
import com.example.domain.Expense
import com.example.domain.ExpenseCategory
import com.example.domain.Habit
import com.example.domain.HabitIcon
import com.example.domain.HabitLog
import com.example.domain.ThemeMode
import com.example.domain.UserPreferences
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.MetadataChanges
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

private val DAY_KEY_REGEX = Regex("^[0-9]{4}-[0-9]{2}-[0-9]{2}$")
private const val MAX_MONEY = 100_000_000.0
private const val PREFS_DOC_ID = "preferences"

class DayWiseFirestoreRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth,
    private val localPrefs: PreferencesRepository,
    private val onDataChanged: (suspend () -> Unit)? = null
) : DayWiseDataRepository {
    private fun requireUserId(): String =
        auth.currentUser?.uid ?: throw IllegalStateException("User not signed in")

    private fun habitsCollection(uid: String) =
        db.collection("users").document(uid).collection("habits")

    private fun habitLogsCollection(uid: String) =
        db.collection("users").document(uid).collection("habit_logs")

    private fun expensesCollection(uid: String) =
        db.collection("users").document(uid).collection("expenses")

    private fun preferencesDoc(uid: String) =
        db.collection("users").document(uid).collection("settings").document(PREFS_DOC_ID)

    override fun observeHabits(uid: String): Flow<List<Habit>> =
        habitsCollection(uid)
            .snapshots(MetadataChanges.EXCLUDE)
            .map { snapshot ->
                snapshot.documents.mapNotNull { doc ->
                    val dto = doc.toObject(
                        HabitDto::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ) ?: return@mapNotNull null
                    Habit(
                        id = doc.id,
                        userId = dto.userId,
                        title = dto.title,
                        note = dto.note,
                        iconName = HabitIcon.fromKey(dto.iconName).key,
                        targetDaysPerWeek = dto.targetDaysPerWeek.coerceIn(1, 7),
                        createdAtDayKey = dto.createdAtDayKey,
                        createdAtMillis = dto.createdAt?.toDate()?.time ?: 0L
                    )
                }.sortedBy { it.createdAtMillis }
            }

    override fun observeHabitLogs(uid: String): Flow<List<HabitLog>> =
        habitLogsCollection(uid)
            .snapshots(MetadataChanges.EXCLUDE)
            .map { snapshot ->
                snapshot.documents.mapNotNull { doc ->
                    val dto = doc.toObject(
                        HabitLogDto::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ) ?: return@mapNotNull null
                    HabitLog(
                        id = doc.id,
                        userId = dto.userId,
                        habitId = dto.habitId,
                        dayKey = dto.dayKey,
                        createdAtMillis = dto.createdAt?.toDate()?.time ?: 0L
                    )
                }
            }

    override fun observeHabitLogsInRange(
        uid: String,
        startDayKey: String,
        endDayKey: String
    ): Flow<List<HabitLog>> =
        habitLogsCollection(uid)
            .whereGreaterThanOrEqualTo("dayKey", startDayKey)
            .whereLessThanOrEqualTo("dayKey", endDayKey)
            .snapshots(MetadataChanges.EXCLUDE)
            .map { snapshot ->
                snapshot.documents.mapNotNull { doc ->
                    val dto = doc.toObject(
                        HabitLogDto::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ) ?: return@mapNotNull null
                    HabitLog(
                        id = doc.id,
                        userId = dto.userId,
                        habitId = dto.habitId,
                        dayKey = dto.dayKey,
                        createdAtMillis = dto.createdAt?.toDate()?.time ?: 0L
                    )
                }
            }

    override fun observeExpenses(uid: String): Flow<List<Expense>> =
        expensesCollection(uid)
            .snapshots(MetadataChanges.EXCLUDE)
            .map { snapshot ->
                snapshot.documents.mapNotNull { doc ->
                    val dto = doc.toObject(
                        ExpenseDto::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ) ?: return@mapNotNull null
                    Expense(
                        id = doc.id,
                        userId = dto.userId,
                        amount = dto.amount,
                        categoryKey = ExpenseCategory.fromKey(dto.categoryKey).key,
                        note = dto.note,
                        dayKey = dto.dayKey,
                        timestampMillis = dto.createdAt?.toDate()?.time ?: 0L
                    )
                }.sortedWith(
                    compareByDescending<Expense> { it.dayKey }
                        .thenByDescending { it.timestampMillis }
                )
            }

    override fun observeExpensesInRange(
        uid: String,
        startDayKey: String,
        endDayKey: String
    ): Flow<List<Expense>> =
        expensesCollection(uid)
            .whereGreaterThanOrEqualTo("dayKey", startDayKey)
            .whereLessThanOrEqualTo("dayKey", endDayKey)
            .snapshots(MetadataChanges.EXCLUDE)
            .map { snapshot ->
                snapshot.documents.mapNotNull { doc ->
                    val dto = doc.toObject(
                        ExpenseDto::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ) ?: return@mapNotNull null
                    Expense(
                        id = doc.id,
                        userId = dto.userId,
                        amount = dto.amount,
                        categoryKey = ExpenseCategory.fromKey(dto.categoryKey).key,
                        note = dto.note,
                        dayKey = dto.dayKey,
                        timestampMillis = dto.createdAt?.toDate()?.time ?: 0L
                    )
                }.sortedWith(
                    compareByDescending<Expense> { it.dayKey }
                        .thenByDescending { it.timestampMillis }
                )
            }

    override fun observePreferences(uid: String): Flow<UserPreferences?> =
        preferencesDoc(uid)
            .snapshots(MetadataChanges.EXCLUDE)
            .map { doc ->
                if (!doc.exists()) return@map null
                val dto = doc.toObject(
                    UserPreferencesDto::class.java,
                    DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                ) ?: return@map null
                UserPreferences(
                    themeMode = ThemeMode.fromKey(dto.themeMode),
                    currency = CurrencyOption.fromCode(dto.currencyCode),
                    language = AppLanguage.fromCode(dto.languageCode),
                    monthlyBudget = dto.monthlyBudget.coerceIn(0.0, MAX_MONEY)
                )
            }

    override suspend fun createHabit(
        title: String,
        note: String,
        iconName: String,
        targetDaysPerWeek: Int,
        todayKey: String
    ): Result<Unit> {
        val cleanTitle = title.trim()
        val cleanNote = note.trim().take(100)
        val validIcon = HabitIcon.fromKey(iconName).key
        val validTarget = targetDaysPerWeek.coerceIn(1, 7)
        val validDayKey = if (DAY_KEY_REGEX.matches(todayKey)) todayKey else DateUtils.todayKey()

        if (cleanTitle.isEmpty() || cleanTitle.length > 60) {
            return Result.failure(IllegalArgumentException("Habit title must be 1..60 characters"))
        }

        val uid = auth.currentUser?.uid
            ?: return Result.failure(IllegalStateException("User not signed in"))
        val docRef = habitsCollection(uid).document()
        val path = docRef.path

        return try {
            val payload = hashMapOf<String, Any>(
                "userId" to uid,
                "title" to cleanTitle,
                "note" to cleanNote,
                "iconName" to validIcon,
                "targetDaysPerWeek" to validTarget,
                "createdAtDayKey" to validDayKey,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            docRef.set(payload).await()
            onDataChanged?.invoke()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            logFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    override suspend fun updateHabit(
        existing: Habit,
        title: String,
        note: String,
        iconName: String,
        targetDaysPerWeek: Int
    ): Result<Unit> {
        val cleanTitle = title.trim()
        val cleanNote = note.trim().take(100)
        val validIcon = HabitIcon.fromKey(iconName).key
        val validTarget = targetDaysPerWeek.coerceIn(1, 7)

        if (cleanTitle.isEmpty() || cleanTitle.length > 60) {
            return Result.failure(IllegalArgumentException("Habit title must be 1..60 characters"))
        }
        if (existing.id.isBlank()) {
            return Result.failure(IllegalArgumentException("Missing habit id"))
        }

        val uid = auth.currentUser?.uid
            ?: return Result.failure(IllegalStateException("User not signed in"))
        val docRef = habitsCollection(uid).document(existing.id)
        val path = docRef.path

        return try {
            val updates = hashMapOf<String, Any>(
                "title" to cleanTitle,
                "note" to cleanNote,
                "iconName" to validIcon,
                "targetDaysPerWeek" to validTarget,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            docRef.update(updates).await()
            onDataChanged?.invoke()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            logFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    override suspend fun deleteHabit(habit: Habit): Result<Unit> {
        if (habit.id.isBlank()) {
            return Result.failure(IllegalArgumentException("Missing habit id"))
        }
        val uid = auth.currentUser?.uid
            ?: return Result.failure(IllegalStateException("User not signed in"))
        val habitRef = habitsCollection(uid).document(habit.id)
        val path = habitRef.path

        return try {
            val logsSnapshot = habitLogsCollection(uid)
                .whereEqualTo("habitId", habit.id)
                .get()
                .await()

            val allRefs = buildList {
                logsSnapshot.documents.forEach { add(it.reference) }
                add(habitRef)
            }
            allRefs.chunked(450).forEach { chunk ->
                val batch = db.batch()
                chunk.forEach { batch.delete(it) }
                batch.commit().await()
            }
            onDataChanged?.invoke()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            logFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    override suspend fun toggleHabitCompletion(
        habitId: String,
        dayKey: String,
        currentlyCompleted: Boolean
    ): Result<Unit> {
        if (habitId.isBlank() || !DAY_KEY_REGEX.matches(dayKey)) {
            return Result.failure(IllegalArgumentException("Invalid habit log key"))
        }
        val uid = auth.currentUser?.uid
            ?: return Result.failure(IllegalStateException("User not signed in"))
        val logId = "${habitId}_${dayKey}"
        val docRef = habitLogsCollection(uid).document(logId)
        val path = docRef.path

        return try {
            if (currentlyCompleted) {
                docRef.delete().await()
            } else {
                val payload = hashMapOf<String, Any>(
                    "userId" to uid,
                    "habitId" to habitId,
                    "dayKey" to dayKey,
                    "createdAt" to FieldValue.serverTimestamp()
                )
                docRef.set(payload).await()
            }
            onDataChanged?.invoke()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            logFirestoreError(
                e,
                if (currentlyCompleted) OperationType.DELETE else OperationType.CREATE,
                path
            )
            Result.failure(e)
        }
    }

    override suspend fun saveExpense(
        existing: Expense?,
        amount: Double,
        categoryKey: String,
        note: String,
        dayKey: String
    ): Result<Unit> {
        if (!amount.isFinite() || amount <= 0.0 || amount > MAX_MONEY) {
            return Result.failure(IllegalArgumentException("Expense amount must be between 0 and $MAX_MONEY"))
        }
        val validCategory = ExpenseCategory.fromKey(categoryKey).key
        val cleanNote = note.trim().take(100)
        val validDayKey = if (DAY_KEY_REGEX.matches(dayKey)) dayKey else DateUtils.todayKey()

        val uid = auth.currentUser?.uid
            ?: return Result.failure(IllegalStateException("User not signed in"))

        val isCreate = existing == null || existing.id.isBlank()
        val docRef = if (isCreate) {
            expensesCollection(uid).document()
        } else {
            expensesCollection(uid).document(existing!!.id)
        }
        val path = docRef.path

        return try {
            if (isCreate) {
                val payload = hashMapOf<String, Any>(
                    "userId" to uid,
                    "amount" to amount,
                    "categoryKey" to validCategory,
                    "note" to cleanNote,
                    "dayKey" to validDayKey,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                docRef.set(payload).await()
            } else {
                val updates = hashMapOf<String, Any>(
                    "amount" to amount,
                    "categoryKey" to validCategory,
                    "note" to cleanNote,
                    "dayKey" to validDayKey,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                docRef.update(updates).await()
            }
            onDataChanged?.invoke()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            logFirestoreError(
                e,
                if (isCreate) OperationType.CREATE else OperationType.UPDATE,
                path
            )
            Result.failure(e)
        }
    }

    override suspend fun deleteExpense(expense: Expense): Result<Unit> {
        if (expense.id.isBlank()) {
            return Result.failure(IllegalArgumentException("Missing expense id"))
        }
        val uid = auth.currentUser?.uid
            ?: return Result.failure(IllegalStateException("User not signed in"))
        val docRef = expensesCollection(uid).document(expense.id)
        val path = docRef.path

        return try {
            docRef.delete().await()
            onDataChanged?.invoke()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            logFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    override suspend fun updatePreferences(
        currentPrefs: UserPreferences,
        themeMode: ThemeMode,
        currency: CurrencyOption,
        language: AppLanguage,
        monthlyBudget: Double
    ): Result<Unit> {
        val safeBudget = monthlyBudget.takeIf { it.isFinite() }?.coerceIn(0.0, MAX_MONEY) ?: 0.0
        val nextPrefs = UserPreferences(
            themeMode = themeMode,
            currency = currency,
            language = language,
            monthlyBudget = safeBudget
        )
        // Always update local DataStore immediately so theme/RTL/widget feel instant
        localPrefs.saveAllPreferences(nextPrefs)
        onDataChanged?.invoke()

        val uid = auth.currentUser?.uid ?: return Result.success(Unit)
        val docRef = preferencesDoc(uid)
        val path = docRef.path

        return try {
            db.runTransaction { tx ->
                val snapshot = tx.get(docRef)
                if (!snapshot.exists()) {
                    val payload = hashMapOf<String, Any>(
                        "userId" to uid,
                        "themeMode" to nextPrefs.themeMode.key,
                        "currencyCode" to nextPrefs.currency.code,
                        "languageCode" to nextPrefs.language.code,
                        "monthlyBudget" to nextPrefs.monthlyBudget,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                    tx.set(docRef, payload)
                } else {
                    val updates = hashMapOf<String, Any>(
                        "themeMode" to nextPrefs.themeMode.key,
                        "currencyCode" to nextPrefs.currency.code,
                        "languageCode" to nextPrefs.language.code,
                        "monthlyBudget" to nextPrefs.monthlyBudget,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                    tx.update(docRef, updates)
                }
            }.await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            logFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    override suspend fun ensureLocalPreferencesMirrored(prefs: UserPreferences) {
        localPrefs.saveAllPreferences(prefs)
    }

    override suspend fun syncWidgetSummary(
        dayKey: String,
        completedToday: Int,
        totalHabits: Int,
        spentToday: Double
    ) {
        localPrefs.saveWidgetSummary(dayKey, completedToday, totalHabits, spentToday)
        onDataChanged?.invoke()
    }

    override suspend fun resetAllData(): Result<Unit> {
        val uid = auth.currentUser?.uid
            ?: return Result.failure(IllegalStateException("User not signed in"))
        val path = "users/$uid"
        return try {
            val refs = buildList {
                habitLogsCollection(uid).get().await().documents.forEach { add(it.reference) }
                habitsCollection(uid).get().await().documents.forEach { add(it.reference) }
                expensesCollection(uid).get().await().documents.forEach { add(it.reference) }
            }
            refs.chunked(450).forEach { chunk ->
                val batch = db.batch()
                chunk.forEach { batch.delete(it) }
                batch.commit().await()
            }
            localPrefs.clearWidgetSummary()
            onDataChanged?.invoke()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            logFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }
}
