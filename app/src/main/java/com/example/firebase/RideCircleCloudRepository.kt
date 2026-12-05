package com.example.firebase

import android.content.Context
import android.util.Log
import com.example.R
import com.example.data.*
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.QuerySnapshot
import com.google.firebase.firestore.SetOptions
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.tasks.await

class RideCircleCloudRepository(
    context: Context
) {
    private val appContext: Context = context.applicationContext
    private val databaseId: String = appContext.getString(R.string.firestore_database_id)
    private val db: FirebaseFirestore = FirebaseFirestore.getInstance(databaseId)

    private fun requireUserId(): String =
        Firebase.auth.currentUser?.uid
            ?: throw IllegalStateException("Authentication required to access RideCircle cloud data.")

    private fun userDoc(uid: String) = db.collection("users").document(uid)

    // ---- Real-Time Observation Flows ----
    fun observeProfile(uid: String): Flow<CloudUserProfile?> = callbackFlow {
        val path = "users/$uid"
        val reg = userDoc(uid).addSnapshotListener { snap, err ->
            if (err != null) {
                FirestoreErrorHandler.handleFirestoreError(err, OperationType.GET, path)
                close(err)
                return@addSnapshotListener
            }
            trySend(snap?.let(FirestoreMappers::docToProfile))
        }
        awaitClose { reg.remove() }
    }.safeFirestoreCatch("users/$uid", OperationType.GET)

    fun observeVehicles(uid: String): Flow<List<Vehicle>> =
        observeSubcollection(uid, "vehicles", FirestoreMappers::docToVehicle)

    fun observeGear(uid: String): Flow<List<GearItem>> =
        observeSubcollection(uid, "gear", FirestoreMappers::docToGear)

    fun observeDocuments(uid: String): Flow<List<VehicleDocument>> =
        observeSubcollection(uid, "documents", FirestoreMappers::docToVehicleDocument)

    fun observeBicycleLogs(uid: String): Flow<List<BicycleCareLog>> =
        observeSubcollection(uid, "bicycleLogs", FirestoreMappers::docToBicycleLog)

    fun observePosts(uid: String): Flow<List<FeedPost>> =
        observeSubcollection(uid, "posts", FirestoreMappers::docToPost)

    fun observeTravelogues(uid: String): Flow<List<Travelogue>> =
        observeSubcollection(uid, "travelogues", FirestoreMappers::docToTravelogue)

    fun observeRides(uid: String): Flow<List<Ride>> =
        observeSubcollection(uid, "rides", FirestoreMappers::docToRide)

    fun observeReviews(uid: String): Flow<List<CloudReviewRecord>> =
        observeSubcollection(uid, "reviews", FirestoreMappers::docToReview)

    fun observeChats(uid: String): Flow<List<CloudChatRecord>> =
        observeSubcollection(uid, "chats", FirestoreMappers::docToChat)

    fun observeBookingsAndOrders(uid: String): Flow<List<Pair<ServiceBooking?, StoreOrder?>>> =
        observeSubcollection(uid, "bookings", FirestoreMappers::docToBookingOrOrder)

    fun observeMedia(uid: String): Flow<List<CloudMediaRecord>> =
        observeSubcollection(uid, "media", FirestoreMappers::docToMedia)

    private fun <T> observeSubcollection(
        uid: String,
        subcollection: String,
        mapper: (DocumentSnapshot) -> T?
    ): Flow<List<T>> {
        val path = "users/$uid/$subcollection"
        return callbackFlow {
            val reg = userDoc(uid).collection(subcollection).addSnapshotListener { snap: QuerySnapshot?, err ->
                if (err != null) {
                    FirestoreErrorHandler.handleFirestoreError(err, OperationType.LIST, path)
                    close(err)
                    return@addSnapshotListener
                }
                val mapped = snap?.documents?.mapNotNull { doc ->
                    runCatching { mapper(doc) }.getOrNull()
                } ?: emptyList()
                trySend(mapped)
            }
            awaitClose { reg.remove() }
        }.safeFirestoreCatch(path, OperationType.LIST)
    }

    private fun <T> Flow<T>.safeFirestoreCatch(path: String, op: OperationType): Flow<T> = catch { e ->
        val firestoreErr = e as? FirebaseFirestoreException ?: e.cause as? FirebaseFirestoreException
        if (firestoreErr != null) {
            FirestoreErrorHandler.handleFirestoreError(firestoreErr, op, path)
            throw firestoreErr
        }
        if (e is CancellationException) throw e
        FirestoreErrorHandler.handleFirestoreError(e, op, path)
        throw e
    }

    // ---- Write Operations (All Fail-Fast with Structured Error Logging) ----
    suspend fun saveProfile(profile: CloudUserProfile): Result<Unit> {
        val uid = runCatching { requireUserId() }.getOrElse { return Result.failure(it) }
        val path = "users/$uid"
        return try {
            userDoc(uid)
                .set(FirestoreMappers.profileToMap(profile.copy(userId = uid)), SetOptions.merge())
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(FirestoreErrorHandler.handleFirestoreError(e, OperationType.WRITE, path))
        }
    }

    suspend fun saveVehicle(vehicle: Vehicle): Result<Unit> =
        writeSubdoc("vehicles", vehicle.id) { uid -> FirestoreMappers.vehicleToMap(uid, vehicle) }

    suspend fun saveGear(item: GearItem): Result<Unit> =
        writeSubdoc("gear", item.id) { uid -> FirestoreMappers.gearToMap(uid, item) }

    suspend fun deleteGear(gearId: String): Result<Unit> = deleteSubdoc("gear", gearId)

    suspend fun saveDocument(docItem: VehicleDocument): Result<Unit> =
        writeSubdoc("documents", docItem.id) { uid -> FirestoreMappers.documentToMap(uid, docItem) }

    suspend fun deleteDocument(docId: String): Result<Unit> = deleteSubdoc("documents", docId)

    suspend fun saveBicycleLog(log: BicycleCareLog): Result<Unit> =
        writeSubdoc("bicycleLogs", log.id) { uid -> FirestoreMappers.bicycleLogToMap(uid, log) }

    suspend fun savePost(post: FeedPost): Result<Unit> =
        writeSubdoc("posts", post.id) { uid -> FirestoreMappers.postToMap(uid, post) }

    suspend fun deletePost(postId: String): Result<Unit> = deleteSubdoc("posts", postId)

    suspend fun saveTravelogue(travelogue: Travelogue): Result<Unit> =
        writeSubdoc("travelogues", travelogue.id) { uid -> FirestoreMappers.travelogueToMap(uid, travelogue) }

    suspend fun saveRide(ride: Ride): Result<Unit> =
        writeSubdoc("rides", ride.id) { uid -> FirestoreMappers.rideToMap(uid, ride) }

    suspend fun saveReview(garageId: String, review: GarageReview): Result<Unit> =
        writeSubdoc("reviews", review.id) { uid -> FirestoreMappers.reviewToMap(uid, garageId, review) }

    suspend fun saveChat(chat: CloudChatRecord): Result<Unit> =
        writeSubdoc("chats", chat.id) { uid -> FirestoreMappers.chatToMap(uid, chat) }

    suspend fun saveBooking(booking: ServiceBooking): Result<Unit> =
        writeSubdoc("bookings", booking.id) { uid -> FirestoreMappers.bookingToMap(uid, booking) }

    suspend fun saveOrder(order: StoreOrder): Result<Unit> =
        writeSubdoc("bookings", order.id) { uid -> FirestoreMappers.orderToMap(uid, order) }

    suspend fun saveMediaBackup(
        entityType: String,
        entityId: String,
        prepared: PreparedMediaUpload
    ): Result<Unit> = writeSubdoc("media", prepared.mediaId) { uid ->
        FirestoreMappers.mediaToMap(uid, entityType, entityId, prepared)
    }

    private suspend fun writeSubdoc(
        subcollection: String,
        docId: String,
        payloadBuilder: (String) -> Map<String, Any>
    ): Result<Unit> {
        val uid = runCatching { requireUserId() }.getOrElse { return Result.failure(it) }
        val path = "users/$uid/$subcollection/$docId"
        return try {
            userDoc(uid).collection(subcollection).document(docId).set(payloadBuilder(uid)).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(FirestoreErrorHandler.handleFirestoreError(e, OperationType.WRITE, path))
        }
    }

    private suspend fun deleteSubdoc(subcollection: String, docId: String): Result<Unit> {
        val uid = runCatching { requireUserId() }.getOrElse { return Result.failure(it) }
        val path = "users/$uid/$subcollection/$docId"
        return try {
            userDoc(uid).collection(subcollection).document(docId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(FirestoreErrorHandler.handleFirestoreError(e, OperationType.DELETE, path))
        }
    }

    /**
     * Google Play compliant in-app account deletion:
     * Wipes all owner-isolated subcollections, /users/{uid}, /publicProfiles/{uid},
     * and deletes the Firebase Auth user record (or signs out cleanly if recent re-auth is required).
     */
    suspend fun deleteAllUserDataAndAccount(): Result<Unit> {
        val currentUser = Firebase.auth.currentUser
            ?: return Result.failure(IllegalStateException("Not signed in."))
        val uid = currentUser.uid
        val subcollections = listOf(
            "vehicles", "gear", "documents", "bicycleLogs", "posts",
            "travelogues", "rides", "reviews", "chats", "bookings", "media"
        )
        return try {
            for (sub in subcollections) {
                val snap = runCatching { userDoc(uid).collection(sub).get().await() }.getOrNull()
                snap?.documents?.forEach { doc ->
                    runCatching { doc.reference.delete().await() }
                }
            }
            runCatching { userDoc(uid).delete().await() }
            runCatching { db.collection(AdminBackendContract.COL_PUBLIC_PROFILES).document(uid).delete().await() }

            // Attempt Firebase Auth account deletion; if recent login is required, sign out after wiping all cloud data
            runCatching { currentUser.delete().await() }.onFailure { err ->
                Log.w(TAG, "Auth delete requested recent re-auth; cloud data wiped & signing out: ${err.message}")
                Firebase.auth.signOut()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(FirestoreErrorHandler.handleFirestoreError(e, OperationType.DELETE, "users/$uid"))
        }
    }

    companion object {
        private const val TAG = "RideCircleCloudRepo"
    }
}

