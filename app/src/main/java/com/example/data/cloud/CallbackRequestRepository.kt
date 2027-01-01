package com.example.data.cloud

import android.content.Context
import com.example.R
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await
import java.util.UUID

data class CallbackRequest(
    val id: String = "",
    val studentUid: String = "",
    val studentName: String = "",
    val subject: String = "General Guidance",
    val timeSlot: String = "Evening (5-8 PM)",
    val mobileNumber: String = "",
    val questionText: String = "",
    val voiceNoteDurationSec: Int = 0,
    val status: String = "PENDING", // PENDING, SCHEDULED, COMPLETED
    val adminReply: String = "",
    val createdAt: Timestamp? = null,
    val updatedAt: Timestamp? = null
)

/**
 * Private Teacher Callback & Doubt Request repository.
 * Mobile numbers stay strictly isolated to the student owner and Admin.
 */
class CallbackRequestRepository(
    context: Context,
    private val auth: FirebaseAuth = FirebaseAuth.getInstance()
) {
    private val db: FirebaseFirestore = FirebaseFirestore.getInstance(
        context.applicationContext.getString(R.string.firestore_database_id)
    )

    private fun currentUid(): String? = auth.currentUser?.uid?.takeIf { it.isNotBlank() }

    fun observeCallbacks(isAdmin: Boolean): Flow<List<CallbackRequest>> = callbackFlow {
        val uid = currentUid()
        if (uid == null) {
            trySend(emptyList())
            close()
            return@callbackFlow
        }
        val query = if (isAdmin) db.collection("callback_requests")
        else db.collection("callback_requests").whereEqualTo("studentUid", uid)
        val listener = query.addSnapshotListener { snap, err ->
            if (err != null) {
                trySend(emptyList())
                return@addSnapshotListener
            }
            val list = snap?.documents?.mapNotNull { doc ->
                runCatching {
                    CallbackRequest(
                        id = doc.getString("id") ?: doc.id,
                        studentUid = doc.getString("studentUid").orEmpty(),
                        studentName = doc.getString("studentName").orEmpty(),
                        subject = doc.getString("subject").orEmpty(),
                        timeSlot = doc.getString("timeSlot").orEmpty(),
                        mobileNumber = doc.getString("mobileNumber").orEmpty(),
                        questionText = doc.getString("questionText").orEmpty(),
                        voiceNoteDurationSec = (doc.getLong("voiceNoteDurationSec") ?: 0L).toInt(),
                        status = doc.getString("status") ?: "PENDING",
                        adminReply = doc.getString("adminReply").orEmpty(),
                        createdAt = doc.getTimestamp("createdAt"),
                        updatedAt = doc.getTimestamp("updatedAt")
                    )
                }.getOrNull()
            }.orEmpty().sortedByDescending { it.createdAt?.seconds ?: 0L }
            trySend(list)
        }
        awaitClose { listener.remove() }
    }

    suspend fun submitCallback(
        studentName: String,
        subject: String,
        timeSlot: String,
        mobileNumber: String,
        questionText: String,
        voiceNoteDurationSec: Int
    ): Result<Unit> = runCatching {
        val uid = currentUid() ?: error("Please sign in first.")
        val cleanPhone = mobileNumber.filter { it.isDigit() || it == '+' }
        require(cleanPhone.length in 8..20) { "Enter a valid mobile number." }
        val id = "cb_${System.currentTimeMillis()}_${UUID.randomUUID().toString().take(4)}"
        val now = Timestamp.now()
        val payload = hashMapOf<String, Any>(
            "id" to id,
            "studentUid" to uid,
            "studentName" to studentName.trim().ifBlank { "RAS Student" }.take(100),
            "subject" to subject.trim().ifBlank { "General" }.take(80),
            "timeSlot" to timeSlot.trim().ifBlank { "Evening (5-8 PM)" }.take(60),
            "mobileNumber" to cleanPhone.take(20),
            "questionText" to questionText.trim().take(1500),
            "voiceNoteDurationSec" to voiceNoteDurationSec.coerceIn(0, 600),
            "status" to "PENDING",
            "adminReply" to "",
            "createdAt" to now,
            "updatedAt" to now
        )
        db.collection("callback_requests").document(id).set(payload).await()
    }

    suspend fun updateCallbackStatus(
        reqId: String,
        status: String,
        adminReply: String
    ): Result<Unit> = runCatching {
        val safe = when (status.uppercase()) {
            "PENDING", "SCHEDULED", "COMPLETED" -> status.uppercase()
            else -> "PENDING"
        }
        db.collection("callback_requests").document(reqId).update(
            mapOf(
                "status" to safe,
                "adminReply" to adminReply.trim().take(1500),
                "updatedAt" to Timestamp.now()
            )
        ).await()
    }
}
