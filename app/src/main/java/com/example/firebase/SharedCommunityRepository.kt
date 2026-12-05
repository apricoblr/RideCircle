package com.example.firebase

import android.content.Context
import com.example.R
import com.example.data.*
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.ListenerRegistration
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.Source
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.tasks.await
import java.util.UUID

/**
 * Real-time repository for RideCircle's shared community, moderation, and admin broadcast collections.
 * Every query is strictly aligned with firestore.rules so authenticated riders receive approved
 * community content and active admin announcements with zero permission errors.
 */
class SharedCommunityRepository(
    context: Context
) {
    private val appContext: Context = context.applicationContext
    private val databaseId: String = appContext.getString(R.string.firestore_database_id)
    private val db: FirebaseFirestore = FirebaseFirestore.getInstance(databaseId)

    private fun currentUserOrNull() = Firebase.auth.currentUser

    private fun requireUserId(): String =
        currentUserOrNull()?.uid
            ?: throw IllegalStateException("Authentication required to access shared RideCircle community data.")

    private fun isCurrentSuperAdmin(): Boolean {
        val user = currentUserOrNull() ?: return false
        return user.isEmailVerified && AdminBackendContract.isSuperAdminEmail(user.email)
    }

    // ---- Rule-Aligned Real-Time Observers ----
    fun observeApprovedGroups(): Flow<List<Group>> = observeApproved(
        collection = AdminBackendContract.COL_GROUPS,
        queryBuilder = { it.whereEqualTo("moderationStatus", AdminBackendContract.STATUS_APPROVED) },
        mapper = SharedCommunityMappers::docToSharedGroup
    )

    fun observeApprovedRides(): Flow<List<Ride>> = observeApproved(
        collection = AdminBackendContract.COL_RIDES,
        queryBuilder = { it.whereEqualTo("moderationStatus", AdminBackendContract.STATUS_APPROVED) },
        mapper = SharedCommunityMappers::docToSharedRide
    )

    fun observeApprovedEvents(): Flow<List<RideEvent>> = observeApproved(
        collection = AdminBackendContract.COL_EVENTS,
        queryBuilder = {
            it.whereIn(
                "moderationStatus",
                listOf(AdminBackendContract.STATUS_APPROVED, AdminBackendContract.STATUS_PUBLISHED)
            )
        },
        mapper = SharedCommunityMappers::docToSharedEvent
    )

    fun observeApprovedPosts(): Flow<List<FeedPost>> = observeApproved(
        collection = AdminBackendContract.COL_POSTS,
        queryBuilder = {
            it.whereIn(
                "moderationStatus",
                listOf(AdminBackendContract.STATUS_APPROVED, AdminBackendContract.STATUS_PUBLISHED)
            )
        },
        mapper = SharedCommunityMappers::docToSharedPost
    )

    fun observeApprovedTravelogues(): Flow<List<Travelogue>> = observeApproved(
        collection = AdminBackendContract.COL_TRAVELOGUES,
        queryBuilder = {
            it.whereEqualTo("moderationStatus", AdminBackendContract.STATUS_APPROVED)
                .whereEqualTo("isDraft", false)
        },
        mapper = SharedCommunityMappers::docToSharedTravelogue
    )

    fun observeApprovedListings(): Flow<List<MarketplaceListing>> = observeApproved(
        collection = AdminBackendContract.COL_LISTINGS,
        queryBuilder = { it.whereEqualTo("moderationStatus", AdminBackendContract.STATUS_APPROVED) },
        mapper = SharedCommunityMappers::docToSharedListing
    )

    fun observeApprovedPartners(): Flow<List<GaragePlace>> = callbackFlow {
        val approvedStatuses = listOf(
            AdminBackendContract.STATUS_APPROVED,
            AdminBackendContract.STATUS_PUBLISHED
        )
        val col = db.collection(AdminBackendContract.COL_PARTNERS)
        val buckets = linkedMapOf<String, List<GaragePlace>>()
        val regs = mutableListOf<ListenerRegistration>()
        var lastError: Throwable? = null
        var anySucceeded = false

        fun emitMerged() {
            val merged = LinkedHashMap<String, GaragePlace>()
            buckets.values.forEach { list ->
                list.forEach { partner ->
                    if (partner.id !in merged) {
                        merged[partner.id] = partner
                    }
                }
            }
            trySend(merged.values.toList())
        }

        fun attachQuery(
            key: String,
            query: Query,
            filterDoc: (DocumentSnapshot) -> Boolean = { true },
            isPrimary: Boolean = false
        ) {
            val reg = query.addSnapshotListener { snap, err ->
                if (err != null) {
                    android.util.Log.w("SharedCommunityRepo", "Partner listener '$key' warning: ${err.message}")
                    lastError = err
                    if (isPrimary && !anySucceeded) {
                        FirestoreErrorHandler.handleFirestoreError(err, OperationType.LIST, AdminBackendContract.COL_PARTNERS)
                        close(err)
                    }
                    return@addSnapshotListener
                }
                anySucceeded = true
                val parsed = snap?.documents?.mapNotNull { doc ->
                    if (!filterDoc(doc)) null
                    else runCatching { SharedCommunityMappers.docToSharedPartner(doc) }.getOrNull()
                }.orEmpty()
                synchronized(buckets) {
                    buckets[key] = parsed
                    emitMerged()
                }
            }
            regs += reg
        }

        // Primary query: RideCircle standard moderationStatus in [APPROVED, PUBLISHED]
        attachQuery(
            key = "moderationStatus",
            query = col.whereIn("moderationStatus", approvedStatuses),
            isPrimary = true
        )
        // Secondary queries: catch stores approved/published from RideCircle Admin using `status` or `isPublished`
        attachQuery(
            key = "status",
            query = col.whereIn("status", approvedStatuses)
        )
        attachQuery(
            key = "isPublished",
            query = col.whereEqualTo("isPublished", true)
        )
        // Super Admin safety net: catch any lowercase/custom status values (e.g. "approved", "published", "active")
        if (isCurrentSuperAdmin()) {
            attachQuery(
                key = "adminAll",
                query = col,
                filterDoc = SharedCommunityMappers::isPartnerApprovedOrPublished
            )
        }

        awaitClose { regs.forEach { runCatching { it.remove() } } }
    }.catch { e ->
        val firestoreErr = e as? FirebaseFirestoreException ?: e.cause as? FirebaseFirestoreException
        if (firestoreErr != null) {
            FirestoreErrorHandler.handleFirestoreError(firestoreErr, OperationType.LIST, AdminBackendContract.COL_PARTNERS)
            throw firestoreErr
        }
        if (e is CancellationException) throw e
        FirestoreErrorHandler.handleFirestoreError(e, OperationType.LIST, AdminBackendContract.COL_PARTNERS)
        throw e
    }

    suspend fun fetchApprovedPartnersOnce(): Result<List<GaragePlace>> {
        val approvedStatuses = listOf(
            AdminBackendContract.STATUS_APPROVED,
            AdminBackendContract.STATUS_PUBLISHED
        )
        val col = db.collection(AdminBackendContract.COL_PARTNERS)
        val queries = mutableListOf<Pair<Query, (DocumentSnapshot) -> Boolean>>(
            col.whereIn("moderationStatus", approvedStatuses) to { true },
            col.whereIn("status", approvedStatuses) to { true },
            col.whereEqualTo("isPublished", true) to { true }
        )
        if (isCurrentSuperAdmin()) {
            queries += col to SharedCommunityMappers::isPartnerApprovedOrPublished
        }

        val merged = LinkedHashMap<String, GaragePlace>()
        var primaryError: Exception? = null
        var anySucceeded = false

        for ((index, pair) in queries.withIndex()) {
            val (query, filterDoc) = pair
            try {
                val snap = try {
                    query.get(Source.SERVER).await()
                } catch (_: Exception) {
                    query.get().await()
                }
                anySucceeded = true
                snap.documents.forEach { doc ->
                    if (filterDoc(doc)) {
                        val parsed = runCatching { SharedCommunityMappers.docToSharedPartner(doc) }.getOrNull()
                        if (parsed != null && parsed.id !in merged) {
                            merged[parsed.id] = parsed
                        }
                    }
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                if (index == 0) primaryError = e
                android.util.Log.w("SharedCommunityRepo", "Partner fetch query #$index warning: ${e.message}")
            }
        }

        return if (anySucceeded) {
            Result.success(merged.values.toList())
        } else {
            Result.failure(
                FirestoreErrorHandler.handleFirestoreError(
                    primaryError ?: IllegalStateException("Unable to load stores from Firestore /partners"),
                    OperationType.LIST,
                    AdminBackendContract.COL_PARTNERS
                )
            )
        }
    }

    fun observeApprovedClubMerch(): Flow<List<ClubMerchItem>> = observeApproved(
        collection = AdminBackendContract.COL_CLUB_MERCH,
        queryBuilder = { it.whereEqualTo("moderationStatus", AdminBackendContract.STATUS_APPROVED) },
        mapper = SharedCommunityMappers::docToSharedClubMerch
    )

    fun observeActiveAnnouncements(): Flow<List<AdminAnnouncement>> = observeApproved(
        collection = AdminBackendContract.COL_ANNOUNCEMENTS,
        queryBuilder = { it.whereEqualTo("isActive", true) },
        mapper = SharedCommunityMappers::docToAnnouncement
    )

    private fun <T> observeApproved(
        collection: String,
        queryBuilder: (Query) -> Query,
        mapper: (DocumentSnapshot) -> T?
    ): Flow<List<T>> = callbackFlow {
        val query = queryBuilder(db.collection(collection))
        val reg = query.addSnapshotListener { snap, err ->
            if (err != null) {
                FirestoreErrorHandler.handleFirestoreError(err, OperationType.LIST, collection)
                close(err)
                return@addSnapshotListener
            }
            val items = snap?.documents?.mapNotNull { doc ->
                runCatching { mapper(doc) }.getOrNull()
            } ?: emptyList()
            trySend(items)
        }
        awaitClose { reg.remove() }
    }.catch { e ->
        val firestoreErr = e as? FirebaseFirestoreException ?: e.cause as? FirebaseFirestoreException
        if (firestoreErr != null) {
            FirestoreErrorHandler.handleFirestoreError(firestoreErr, OperationType.LIST, collection)
            throw firestoreErr
        }
        if (e is CancellationException) throw e
        FirestoreErrorHandler.handleFirestoreError(e, OperationType.LIST, collection)
        throw e
    }

    // ---- Rider Submissions to Shared Moderation Queue ----
    suspend fun submitGroupForModeration(group: Group): Result<Unit> = writeSharedDoc(
        collection = AdminBackendContract.COL_GROUPS,
        docId = AdminBackendContract.sanitizeDocId(group.id, "grp")
    ) { uid, isSuperAdmin ->
        SharedCommunityMappers.sharedGroupToMap(uid, group, isSuperAdmin)
    }

    suspend fun submitRideForModeration(ride: Ride): Result<Unit> = writeSharedDoc(
        collection = AdminBackendContract.COL_RIDES,
        docId = AdminBackendContract.sanitizeDocId(ride.id, "ride")
    ) { uid, isSuperAdmin ->
        SharedCommunityMappers.sharedRideToMap(uid, ride, isSuperAdmin)
    }

    suspend fun submitEventForModeration(event: RideEvent): Result<Unit> = writeSharedDoc(
        collection = AdminBackendContract.COL_EVENTS,
        docId = AdminBackendContract.sanitizeDocId(event.id, "evt")
    ) { uid, isSuperAdmin ->
        SharedCommunityMappers.sharedEventToMap(uid, event, isSuperAdmin)
    }

    suspend fun submitPostToSharedFeed(
        post: FeedPost,
        hideShowcasePost: Boolean = false,
        initialStatusOverride: String? = null
    ): Result<Unit> = writeSharedDoc(
        collection = AdminBackendContract.COL_POSTS,
        docId = AdminBackendContract.sanitizeDocId(post.id, "post")
    ) { uid, _ ->
        val statusOverride = initialStatusOverride ?: if (hideShowcasePost && SharedCommunityMappers.isAutoApprovedShowcasePost(post)) {
            AdminBackendContract.STATUS_HIDDEN
        } else {
            null
        }
        SharedCommunityMappers.sharedPostToMap(uid, post, initialStatusOverride = statusOverride)
    }

    /**
     * Ensures an approved/published [RideEvent] has an `APPROVED` post in `/posts` so
     * likes, comments, and feed visibility persist cleanly across all riders.
     * - If a linked `PENDING` post exists (either deterministic `post_event_<id>` or legacy
     *   `linkedRoute == "event_detail/<id>"`), promotes it to `APPROVED` and refreshes its
     *   cover image when applicable.
     * - If no post exists yet, creates `/posts/post_event_<id>` as `APPROVED`.
     */
    suspend fun ensureApprovedEventPostInSharedFeed(event: RideEvent): Result<Boolean> {
        val uid = runCatching { requireUserId() }.getOrElse { return Result.failure(it) }
        val isAdmin = isCurrentSuperAdmin()
        val organiserId = event.organiserId.ifBlank { uid }
        if (!isAdmin && organiserId != uid) return Result.success(false)

        val canonicalPostId = SharedCommunityMappers.eventPostDocId(event.id)
        val linkedRoute = "event_detail/${event.id}"
        val eventCover = event.galleryPhotos.firstOrNull() ?: event.coverImage

        return try {
            val postsCol = db.collection(AdminBackendContract.COL_POSTS)
            val canonicalRef = postsCol.document(canonicalPostId)
            val canonicalDoc = runCatching { canonicalRef.get().await() }.getOrNull()

            // Also check for any legacy random-ID post linked to this event (owned by organiser or all if admin)
            val linkedDocs = runCatching {
                val baseQuery = postsCol.whereEqualTo("linkedRoute", linkedRoute)
                val query = if (isAdmin) baseQuery else baseQuery.whereEqualTo("userId", uid)
                query.get().await().documents
            }.getOrDefault(emptyList())

            val existingDoc = listOfNotNull(canonicalDoc?.takeIf { it.exists() })
                .plus(linkedDocs)
                .distinctBy { it.id }
                .firstOrNull()

            if (existingDoc != null) {
                val status = existingDoc.getString("moderationStatus")?.trim()?.uppercase().orEmpty()
                if (status == AdminBackendContract.STATUS_PENDING || status.isBlank()) {
                    val existingImg = existingDoc.getString("imageUrl").orEmpty()
                    val bestImg = if (eventCover.isNotBlank() && (!eventCover.startsWith("rc://") || existingImg.isBlank())) {
                        eventCover.take(600)
                    } else {
                        existingImg.ifBlank { eventCover.take(600) }
                    }
                    existingDoc.reference.update(
                        mapOf(
                            "moderationStatus" to AdminBackendContract.STATUS_APPROVED,
                            "moderationNote" to SharedCommunityMappers.AUTO_APPROVED_EVENT_POST_NOTE,
                            "imageUrl" to bestImg,
                            "updatedAt" to com.google.firebase.firestore.FieldValue.serverTimestamp()
                        )
                    ).await()
                    return Result.success(true)
                }
                return Result.success(false)
            }

            val eventPost = SharedCommunityMappers.buildFeedPostForEvent(event)
            canonicalRef.set(
                SharedCommunityMappers.sharedPostToMap(
                    uid = organiserId,
                    post = eventPost,
                    initialStatusOverride = AdminBackendContract.STATUS_APPROVED
                )
            ).await()
            Result.success(true)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(
                FirestoreErrorHandler.handleFirestoreError(e, OperationType.WRITE, "${AdminBackendContract.COL_POSTS}/$canonicalPostId")
            )
        }
    }

    /**
     * Super Admin sweep: ensures every `APPROVED` or `PUBLISHED` event in `/events`
     * is backed by an `APPROVED` post in `/posts` (promoting any `PENDING` linked post
     * or creating a missing event post).
     */
    suspend fun syncApprovedEventsToSharedPostsIfAdmin(): Result<Int> {
        val user = currentUserOrNull() ?: return Result.success(0)
        if (!isCurrentSuperAdmin()) return Result.success(0)
        return try {
            val eventsSnap = db.collection(AdminBackendContract.COL_EVENTS)
                .whereIn("moderationStatus", listOf(AdminBackendContract.STATUS_APPROVED, AdminBackendContract.STATUS_PUBLISHED))
                .get()
                .await()
            val approvedEvents = eventsSnap.documents.mapNotNull { doc ->
                runCatching { SharedCommunityMappers.docToSharedEvent(doc) }.getOrNull()
            }
            if (approvedEvents.isEmpty()) return Result.success(0)

            var syncedCount = 0
            for (ev in approvedEvents) {
                val res = ensureApprovedEventPostInSharedFeed(ev)
                if (res.getOrDefault(false)) syncedCount++
            }
            if (syncedCount > 0) {
                writeAdminAuditEntry(
                    adminUid = user.uid,
                    adminEmail = user.email ?: AdminBackendContract.SUPER_ADMIN_EMAIL,
                    action = "APPROVE",
                    targetCollection = AdminBackendContract.COL_POSTS,
                    targetId = "sync_approved_event_posts_$syncedCount",
                    summary = "Published/promoted $syncedCount approved event post(s) into shared /posts"
                )
            }
            Result.success(syncedCount)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(
                FirestoreErrorHandler.handleFirestoreError(e, OperationType.WRITE, AdminBackendContract.COL_POSTS)
            )
        }
    }

    /**
     * Synchronizes visibility of the signed-in rider's Garage, Accessory/Mod, and Gear
     * showcase posts in `/posts` whenever they toggle "Public Garage Visibility":
     * - When OFF (`isPublic == false`), all their `APPROVED`/`PUBLISHED`/`PENDING` showcase
     *   posts are marked `HIDDEN` so no one sees them in any community feed.
     * - When ON (`isPublic == true`), all their `HIDDEN`/`PENDING` showcase posts are restored
     *   to `APPROVED`, and any private showcase posts not yet in `/posts` are published.
     * Admin-rejected or suspended posts are never modified.
     */
    suspend fun syncOwnShowcasePostsVisibility(
        isPublic: Boolean,
        ownPrivatePosts: List<FeedPost>
    ): Result<Int> {
        val uid = runCatching { requireUserId() }.getOrElse { return Result.failure(it) }
        return try {
            val mySharedSnap = db.collection(AdminBackendContract.COL_POSTS)
                .whereEqualTo("userId", uid)
                .get()
                .await()
            val existingById = mySharedSnap.documents.associateBy { it.id }

            val updates = mutableListOf<Pair<com.google.firebase.firestore.DocumentReference, Map<String, Any>>>()
            for (doc in mySharedSnap.documents) {
                val isShowcase = SharedCommunityMappers.isAutoApprovedShowcasePostRoute(
                    linkedRoute = doc.getString("linkedRoute"),
                    caption = doc.getString("caption").orEmpty()
                )
                if (!isShowcase) continue
                val status = doc.getString("moderationStatus")?.trim()?.uppercase().orEmpty()
                if (status == AdminBackendContract.STATUS_REJECTED || status == AdminBackendContract.STATUS_SUSPENDED) {
                    continue
                }
                if (!isPublic && status != AdminBackendContract.STATUS_HIDDEN) {
                    updates += doc.reference to mapOf(
                        "moderationStatus" to AdminBackendContract.STATUS_HIDDEN,
                        "moderationNote" to SharedCommunityMappers.PRIVATE_GARAGE_HIDDEN_NOTE,
                        "updatedAt" to com.google.firebase.firestore.FieldValue.serverTimestamp()
                    )
                } else if (isPublic && (status == AdminBackendContract.STATUS_HIDDEN || status == AdminBackendContract.STATUS_PENDING || status.isBlank())) {
                    updates += doc.reference to mapOf(
                        "moderationStatus" to AdminBackendContract.STATUS_APPROVED,
                        "moderationNote" to SharedCommunityMappers.AUTO_APPROVED_SHOWCASE_NOTE,
                        "updatedAt" to com.google.firebase.firestore.FieldValue.serverTimestamp()
                    )
                }
            }

            var changedCount = 0
            updates.chunked(400).forEach { chunk ->
                val batch = db.batch()
                chunk.forEach { (ref, map) -> batch.update(ref, map) }
                batch.commit().await()
                changedCount += chunk.size
            }

            if (isPublic) {
                val mockPostIds = com.example.store.LocalDataPurgeManager.mockPostIds
                val missingShowcase = ownPrivatePosts.filter { post ->
                    val canonicalId = AdminBackendContract.sanitizeDocId(post.id, "post")
                    post.userId == uid &&
                        post.id !in mockPostIds &&
                        SharedCommunityMappers.isAutoApprovedShowcasePost(post) &&
                        canonicalId !in existingById
                }
                missingShowcase.chunked(400).forEach { chunk ->
                    val batch = db.batch()
                    chunk.forEach { post ->
                        val canonicalId = AdminBackendContract.sanitizeDocId(post.id, "post")
                        batch.set(
                            db.collection(AdminBackendContract.COL_POSTS).document(canonicalId),
                            SharedCommunityMappers.sharedPostToMap(uid, post)
                        )
                    }
                    batch.commit().await()
                    changedCount += chunk.size
                }
            }

            Result.success(changedCount)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(
                FirestoreErrorHandler.handleFirestoreError(e, OperationType.UPDATE, AdminBackendContract.COL_POSTS)
            )
        }
    }

    /**
     * Publishes a rider's own post into the shared public `/posts` feed if missing,
     * and auto-promotes any legacy `PENDING` Gear, Accessory/Mod, or Vehicle post
     * owned by the rider to `APPROVED` without overwriting existing likes or comments.
     */
    suspend fun submitPostToSharedFeedIfMissing(post: FeedPost): Result<Boolean> {
        val uid = runCatching { requireUserId() }.getOrElse { return Result.failure(it) }
        val docId = AdminBackendContract.sanitizeDocId(post.id, "post")
        val path = "${AdminBackendContract.COL_POSTS}/$docId"
        return try {
            val docRef = db.collection(AdminBackendContract.COL_POSTS).document(docId)
            val existing = runCatching { docRef.get().await() }.getOrNull()
            if (existing != null && existing.exists()) {
                val existingStatus = existing.getString("moderationStatus")?.trim()?.uppercase().orEmpty()
                val existingRoute = existing.getString("linkedRoute")
                val existingCaption = existing.getString("caption").orEmpty()
                val isShowcase = SharedCommunityMappers.isAutoApprovedShowcasePost(post) ||
                    SharedCommunityMappers.isAutoApprovedShowcasePostRoute(existingRoute, existingCaption)
                if (isShowcase && (existingStatus.isBlank() || existingStatus == AdminBackendContract.STATUS_PENDING)) {
                    docRef.update(
                        mapOf(
                            "moderationStatus" to AdminBackendContract.STATUS_APPROVED,
                            "moderationNote" to SharedCommunityMappers.AUTO_APPROVED_SHOWCASE_NOTE,
                            "updatedAt" to com.google.firebase.firestore.FieldValue.serverTimestamp()
                        )
                    ).await()
                    Result.success(true)
                } else {
                    Result.success(false)
                }
            } else {
                docRef.set(SharedCommunityMappers.sharedPostToMap(uid, post)).await()
                Result.success(true)
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(FirestoreErrorHandler.handleFirestoreError(e, OperationType.WRITE, path))
        }
    }

    /**
     * Super Admin sweep: automatically approves any legacy `PENDING` Gear, Accessory/Mod,
     * or Vehicle posts in `/posts` across all riders so showcase posts are immediately
     * visible to the whole community by default.
     */
    suspend fun approvePendingShowcasePostsIfAdmin(): Result<Int> {
        val user = currentUserOrNull() ?: return Result.success(0)
        if (!isCurrentSuperAdmin()) return Result.success(0)
        return try {
            val pendingSnap = db.collection(AdminBackendContract.COL_POSTS)
                .whereEqualTo("moderationStatus", AdminBackendContract.STATUS_PENDING)
                .get()
                .await()
            val pendingShowcaseDocs = pendingSnap.documents.filter { doc ->
                SharedCommunityMappers.isAutoApprovedShowcasePostRoute(
                    linkedRoute = doc.getString("linkedRoute"),
                    caption = doc.getString("caption").orEmpty()
                )
            }
            if (pendingShowcaseDocs.isEmpty()) return Result.success(0)

            var approvedCount = 0
            pendingShowcaseDocs.chunked(400).forEach { chunk ->
                val batch = db.batch()
                chunk.forEach { doc ->
                    batch.update(
                        doc.reference,
                        mapOf(
                            "moderationStatus" to AdminBackendContract.STATUS_APPROVED,
                            "moderatedBy" to SharedCommunityMappers.AUTO_APPROVED_MODERATOR,
                            "moderationNote" to SharedCommunityMappers.AUTO_APPROVED_SHOWCASE_NOTE,
                            "updatedAt" to com.google.firebase.firestore.FieldValue.serverTimestamp()
                        )
                    )
                }
                batch.commit().await()
                approvedCount += chunk.size
            }
            writeAdminAuditEntry(
                adminUid = user.uid,
                adminEmail = user.email ?: AdminBackendContract.SUPER_ADMIN_EMAIL,
                action = "APPROVE",
                targetCollection = AdminBackendContract.COL_POSTS,
                targetId = "auto_showcase_posts_$approvedCount",
                summary = "Auto-approved $approvedCount pending Gear/Accessory/Vehicle showcase post(s)"
            )
            Result.success(approvedCount)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(
                FirestoreErrorHandler.handleFirestoreError(e, OperationType.UPDATE, AdminBackendContract.COL_POSTS)
            )
        }
    }

    /**
     * Super Admin cross-user backfill: scans every rider's private `/users/{uid}/posts`
     * subcollection and publishes any real (non-mock) posts missing from `/posts` with
     * `moderationStatus = APPROVED` and the original author's `userId` preserved.
     * Also seeds any missing `/publicProfiles/{uid}` doc so rider names and avatars
     * resolve cleanly on every feed post.
     */
    suspend fun backfillAllUsersPostsToSharedFeedIfAdmin(): Result<Int> {
        val user = currentUserOrNull() ?: return Result.success(0)
        if (!isCurrentSuperAdmin()) return Result.success(0)
        return try {
            val usersSnap = db.collection(AdminBackendContract.COL_USERS).get().await()
            if (usersSnap.isEmpty) return Result.success(0)

            val existingPostsSnap = db.collection(AdminBackendContract.COL_POSTS).get().await()
            val existingPostsById = existingPostsSnap.documents.associateBy { it.id }

            val existingProfilesSnap = runCatching {
                db.collection(AdminBackendContract.COL_PUBLIC_PROFILES).get().await()
            }.getOrNull()
            val existingProfileIds = existingProfilesSnap?.documents?.map { it.id }?.toSet().orEmpty()

            val mockPostIds = com.example.store.LocalDataPurgeManager.mockPostIds
            val pendingCreates = mutableListOf<Pair<String, Map<String, Any>>>()
            val pendingProfileCreates = mutableListOf<Pair<String, Map<String, Any>>>()
            val queuedDocIds = mutableSetOf<String>()

            for (userDoc in usersSnap.documents) {
                val ownerUid = userDoc.id
                if (ownerUid.isBlank()) continue

                val ownerProfile = runCatching { FirestoreMappers.docToProfile(userDoc) }.getOrNull()
                val ownerHasPrivateGarage = ownerProfile?.privateGarage == true

                // Seed missing /publicProfiles/{ownerUid} so author names/avatars resolve on shared posts
                if (ownerUid !in existingProfileIds && ownerProfile != null) {
                    val displayName = ownerProfile.displayName.trim().ifBlank { "RideCircle Rider" }
                    val initials = displayName
                        .split(" ")
                        .filter { it.isNotBlank() }
                        .take(2)
                        .joinToString("") { it.first().uppercaseChar().toString() }
                        .ifBlank { "RC" }
                    val riderStub = Rider(
                        id = ownerUid,
                        name = displayName,
                        city = ownerProfile.city.ifBlank { "Bengaluru" },
                        avatarInitials = initials,
                        avatarUrl = ownerProfile.photoUrl,
                        bio = if (MockData.isLegacyMockBio(ownerProfile.bio)) "" else ownerProfile.bio,
                        vehicleSummary = "",
                        riderStyle = ownerProfile.riderStyle.ifBlank { "ADV Touring" },
                        followersCount = 0,
                        followingCount = ownerProfile.followedRiderIds.size,
                        privateGarage = ownerHasPrivateGarage,
                        socialLinks = MockData.stripLegacyMockSocialLinks(ownerProfile.socialLinks),
                        showSocialLinks = ownerProfile.showSocialLinks
                    )
                    pendingProfileCreates += ownerUid to SharedCommunityMappers.publicProfileToMap(ownerUid, riderStub)
                }

                val privatePostsSnap = runCatching {
                    db.collection(AdminBackendContract.COL_USERS)
                        .document(ownerUid)
                        .collection("posts")
                        .get()
                        .await()
                }.getOrNull() ?: continue

                for (postDoc in privatePostsSnap.documents) {
                    val parsed = runCatching { FirestoreMappers.docToPost(postDoc) }.getOrNull() ?: continue
                    if (parsed.id in mockPostIds || postDoc.id in mockPostIds) continue
                    // Respect rider's Public Garage Visibility OFF setting — never publish hidden showcase posts
                    if (ownerHasPrivateGarage && SharedCommunityMappers.isAutoApprovedShowcasePost(parsed)) continue
                    val canonicalId = AdminBackendContract.sanitizeDocId(parsed.id, "post")
                    if (canonicalId in existingPostsById || canonicalId in queuedDocIds) continue
                    queuedDocIds += canonicalId
                    val originalTs = postDoc.getTimestamp("updatedAt")
                    val payload = SharedCommunityMappers.sharedPostToMap(
                        uid = ownerUid,
                        post = parsed.copy(id = canonicalId, userId = ownerUid),
                        updatedAtOverride = originalTs
                    )
                    pendingCreates += canonicalId to payload
                }
            }

            pendingProfileCreates.chunked(400).forEach { chunk ->
                val batch = db.batch()
                chunk.forEach { (profileUid, payload) ->
                    batch.set(
                        db.collection(AdminBackendContract.COL_PUBLIC_PROFILES).document(profileUid),
                        payload
                    )
                }
                runCatching { batch.commit().await() }
            }

            if (pendingCreates.isEmpty()) return Result.success(0)

            var migratedCount = 0
            pendingCreates.chunked(400).forEach { chunk ->
                val batch = db.batch()
                chunk.forEach { (docId, payload) ->
                    batch.set(
                        db.collection(AdminBackendContract.COL_POSTS).document(docId),
                        payload
                    )
                }
                batch.commit().await()
                migratedCount += chunk.size
            }

            writeAdminAuditEntry(
                adminUid = user.uid,
                adminEmail = user.email ?: AdminBackendContract.SUPER_ADMIN_EMAIL,
                action = "CREATE",
                targetCollection = AdminBackendContract.COL_POSTS,
                targetId = "backfill_users_posts_$migratedCount",
                summary = "Backfilled $migratedCount private rider post(s) into shared /posts as APPROVED"
            )
            Result.success(migratedCount)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(
                FirestoreErrorHandler.handleFirestoreError(e, OperationType.WRITE, AdminBackendContract.COL_POSTS)
            )
        }
    }

    suspend fun updateSharedPostCaption(post: FeedPost): Result<Unit> {
        runCatching { requireUserId() }.getOrElse { return Result.failure(it) }
        val docId = AdminBackendContract.sanitizeDocId(post.id, "post")
        return try {
            db.collection(AdminBackendContract.COL_POSTS).document(docId).update(
                mapOf(
                    "caption" to post.caption.trim().take(2000).ifBlank { "Ride update" },
                    "updatedAt" to com.google.firebase.firestore.FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun deleteSharedPost(postId: String): Result<Unit> {
        runCatching { requireUserId() }.getOrElse { return Result.failure(it) }
        val docId = AdminBackendContract.sanitizeDocId(postId, "post")
        return try {
            db.collection(AdminBackendContract.COL_POSTS).document(docId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun submitTravelogueForModeration(travelogue: Travelogue): Result<Unit> {
        if (travelogue.isDraft) return Result.success(Unit)
        return writeSharedDoc(
            collection = AdminBackendContract.COL_TRAVELOGUES,
            docId = AdminBackendContract.sanitizeDocId(travelogue.id, "trav")
        ) { uid, isSuperAdmin ->
            SharedCommunityMappers.sharedTravelogueToMap(uid, travelogue, isSuperAdmin)
        }
    }

    suspend fun submitListingForModeration(listing: MarketplaceListing): Result<Unit> {
        if (listing.status == ListingStatus.DRAFT) return Result.success(Unit)
        return writeSharedDoc(
            collection = AdminBackendContract.COL_LISTINGS,
            docId = AdminBackendContract.sanitizeDocId(listing.id, "lst")
        ) { uid, isSuperAdmin ->
            SharedCommunityMappers.sharedListingToMap(uid, listing, isSuperAdmin)
        }
    }

    suspend fun submitPartnerForModeration(partner: GaragePlace): Result<Unit> = writeSharedDoc(
        collection = AdminBackendContract.COL_PARTNERS,
        docId = AdminBackendContract.sanitizeDocId(partner.id, "prt")
    ) { uid, isSuperAdmin ->
        SharedCommunityMappers.sharedPartnerToMap(uid, partner, isSuperAdmin)
    }

    suspend fun publishVerifiedPartnersBatch(
        partners: List<GaragePlace>,
        auditTargetId: String = "verified_partners_${partners.size}",
        auditSummary: String = "Published ${partners.size} verified partners to /partners"
    ): Result<Int> {
        val user = currentUserOrNull()
            ?: return Result.failure(IllegalStateException("Authentication required to publish verified partners."))
        if (!isCurrentSuperAdmin()) {
            return Result.failure(SecurityException("Only the verified Super Admin can batch-publish verified partners."))
        }
        if (partners.isEmpty()) return Result.success(0)
        return try {
            val deduplicated = partners.distinctBy {
                AdminBackendContract.sanitizeDocId(it.id, "prt")
            }
            // Check existing /partners docs to avoid creating duplicates under alternate IDs (matching by normalized name+city or phone digits)
            val existingSnap = runCatching {
                db.collection(AdminBackendContract.COL_PARTNERS).get().await()
            }.getOrNull()
            val existingByNameCity = mutableMapOf<String, String>()
            val existingByPhone = mutableMapOf<String, String>()
            existingSnap?.documents?.forEach { doc ->
                val dName = (doc.getString("name") ?: doc.getString("storeName") ?: "").trim().lowercase()
                val dCity = (doc.getString("city") ?: "").trim().lowercase()
                if (dName.isNotEmpty()) existingByNameCity["$dName::$dCity"] = doc.id
                val digits = (doc.getString("phone") ?: "").filter { it.isDigit() }.takeLast(10)
                if (digits.length == 10) existingByPhone[digits] = doc.id
            }

            var written = 0
            deduplicated.chunked(400).forEach { chunk ->
                val batch = db.batch()
                chunk.forEach { partner ->
                    val canonicalId = AdminBackendContract.sanitizeDocId(partner.id, "prt")
                    val nameKey = "${partner.name.trim().lowercase()}::${partner.city.trim().lowercase()}"
                    val phoneDigits = partner.phone.filter { it.isDigit() }.takeLast(10)
                    val matchedExistingId = existingByNameCity[nameKey]
                        ?: if (phoneDigits.length == 10) existingByPhone[phoneDigits] else null
                    // If an older duplicate doc exists under a different ID, delete it atomically so only the canonical verified doc remains
                    if (matchedExistingId != null && matchedExistingId != canonicalId) {
                        batch.delete(db.collection(AdminBackendContract.COL_PARTNERS).document(matchedExistingId))
                    }
                    val payload = SharedCommunityMappers.sharedPartnerToMap(
                        uid = user.uid,
                        partner = partner.copy(id = canonicalId),
                        isSuperAdmin = true
                    )
                    val docRef = db.collection(AdminBackendContract.COL_PARTNERS).document(canonicalId)
                    batch.set(docRef, payload)
                }
                batch.commit().await()
                written += chunk.size
            }
            writeAdminAuditEntry(
                adminUid = user.uid,
                adminEmail = user.email ?: AdminBackendContract.SUPER_ADMIN_EMAIL,
                action = "CREATE",
                targetCollection = AdminBackendContract.COL_PARTNERS,
                targetId = auditTargetId,
                summary = auditSummary
            )
            Result.success(written)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(
                FirestoreErrorHandler.handleFirestoreError(e, OperationType.WRITE, AdminBackendContract.COL_PARTNERS)
            )
        }
    }

    /**
     * Auto-seeds verified brand stores (e.g., Bengaluru Rynox Exclusive Stores) into `/partners`
     * if missing when the verified Super Admin signs in. Deduplicates strictly by document ID,
     * normalized (name + city), and 10-digit phone number so zero duplicates are ever created.
     */
    suspend fun seedVerifiedPartnersIfMissing(
        partners: List<GaragePlace>,
        auditTag: String = "rynox_blr_exclusive_stores"
    ): Result<Int> {
        val user = currentUserOrNull() ?: return Result.success(0)
        if (!isCurrentSuperAdmin() || partners.isEmpty()) return Result.success(0)
        return try {
            val existingSnap = db.collection(AdminBackendContract.COL_PARTNERS).get().await()
            val existingIds = existingSnap.documents.map { it.id }.toSet()
            val existingNameCity = existingSnap.documents.mapNotNull { doc ->
                val n = (doc.getString("name") ?: doc.getString("storeName") ?: "").trim().lowercase()
                val c = (doc.getString("city") ?: "").trim().lowercase()
                if (n.isNotEmpty()) "$n::$c" else null
            }.toSet()
            val existingPhones = existingSnap.documents.mapNotNull { doc ->
                val digits = (doc.getString("phone") ?: "").filter { it.isDigit() }.takeLast(10)
                if (digits.length == 10) digits else null
            }.toSet()

            val missing = partners.filter { partner ->
                val docId = AdminBackendContract.sanitizeDocId(partner.id, "prt")
                val nameKey = "${partner.name.trim().lowercase()}::${partner.city.trim().lowercase()}"
                val phoneDigits = partner.phone.filter { it.isDigit() }.takeLast(10)
                docId !in existingIds &&
                    nameKey !in existingNameCity &&
                    (phoneDigits.length != 10 || phoneDigits !in existingPhones)
            }
            if (missing.isEmpty()) return Result.success(0)

            val batch = db.batch()
            missing.forEach { partner ->
                val docId = AdminBackendContract.sanitizeDocId(partner.id, "prt")
                val payload = SharedCommunityMappers.sharedPartnerToMap(
                    uid = user.uid,
                    partner = partner.copy(id = docId),
                    isSuperAdmin = true
                )
                batch.set(db.collection(AdminBackendContract.COL_PARTNERS).document(docId), payload)
            }
            batch.commit().await()
            writeAdminAuditEntry(
                adminUid = user.uid,
                adminEmail = user.email ?: AdminBackendContract.SUPER_ADMIN_EMAIL,
                action = "CREATE",
                targetCollection = AdminBackendContract.COL_PARTNERS,
                targetId = auditTag,
                summary = "Auto-seeded ${missing.size} verified Rynox Exclusive Stores (Bengaluru) to /partners"
            )
            Result.success(missing.size)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(
                FirestoreErrorHandler.handleFirestoreError(e, OperationType.WRITE, AdminBackendContract.COL_PARTNERS)
            )
        }
    }

    suspend fun submitClubMerchForModeration(merch: ClubMerchItem): Result<Unit> = writeSharedDoc(
        collection = AdminBackendContract.COL_CLUB_MERCH,
        docId = AdminBackendContract.sanitizeDocId(merch.id, "merch")
    ) { uid, isSuperAdmin ->
        SharedCommunityMappers.sharedClubMerchToMap(uid, merch, isSuperAdmin)
    }

    suspend fun submitModerationReport(
        targetType: String,
        targetId: String,
        reason: String,
        details: String = ""
    ): Result<Unit> {
        val reportId = "rep_${UUID.randomUUID().toString().replace("-", "").take(16)}"
        return writeSharedDoc(
            collection = AdminBackendContract.COL_REPORTS,
            docId = reportId
        ) { uid, _ ->
            SharedCommunityMappers.moderationReportToMap(
                reportId = reportId,
                reporterId = uid,
                targetType = targetType,
                targetId = targetId,
                reason = reason,
                details = details
            )
        }
    }

    private suspend fun writeSharedDoc(
        collection: String,
        docId: String,
        payloadBuilder: (uid: String, isSuperAdmin: Boolean) -> Map<String, Any>
    ): Result<Unit> {
        val uid = runCatching { requireUserId() }.getOrElse { return Result.failure(it) }
        val isSuperAdmin = isCurrentSuperAdmin()
        val path = "$collection/$docId"
        return try {
            db.collection(collection).document(docId).set(payloadBuilder(uid, isSuperAdmin)).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(FirestoreErrorHandler.handleFirestoreError(e, OperationType.WRITE, path))
        }
    }

    // ---- Real-Time Multi-User Public Profiles ----
    fun observePublicProfiles(): Flow<List<Rider>> = observeApproved(
        collection = AdminBackendContract.COL_PUBLIC_PROFILES,
        queryBuilder = { it.limit(200) },
        mapper = SharedCommunityMappers::docToPublicProfile
    )

    suspend fun publishPublicProfile(rider: Rider): Result<Unit> {
        val uid = runCatching { requireUserId() }.getOrElse { return Result.failure(it) }
        val path = "${AdminBackendContract.COL_PUBLIC_PROFILES}/$uid"
        return try {
            db.collection(AdminBackendContract.COL_PUBLIC_PROFILES)
                .document(uid)
                .set(SharedCommunityMappers.publicProfileToMap(uid, rider))
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(FirestoreErrorHandler.handleFirestoreError(e, OperationType.WRITE, path))
        }
    }

    // ---- Real-Time Multi-User Chat Rooms ----
    fun observeMyDmRooms(uid: String): Flow<List<SharedChatRoomData>> = observeApproved(
        collection = AdminBackendContract.COL_CHAT_ROOMS,
        queryBuilder = { it.whereArrayContains("participantIds", uid) },
        mapper = SharedCommunityMappers::docToChatRoom
    )

    fun observeCommunityChatRooms(roomType: String): Flow<List<SharedChatRoomData>> = observeApproved(
        collection = AdminBackendContract.COL_CHAT_ROOMS,
        queryBuilder = { it.whereEqualTo("roomType", roomType) },
        mapper = SharedCommunityMappers::docToChatRoom
    )

    suspend fun saveSharedChatRoom(room: SharedChatRoomData): Result<Unit> {
        val uid = runCatching { requireUserId() }.getOrElse { return Result.failure(it) }
        val docId = AdminBackendContract.sanitizeDocId(room.id, "chat")
        val ensured = room.copy(
            id = docId,
            participantIds = (room.participantIds + uid).distinct()
        )
        val path = "${AdminBackendContract.COL_CHAT_ROOMS}/$docId"
        return try {
            db.collection(AdminBackendContract.COL_CHAT_ROOMS)
                .document(docId)
                .set(SharedCommunityMappers.chatRoomToMap(ensured))
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(FirestoreErrorHandler.handleFirestoreError(e, OperationType.WRITE, path))
        }
    }

    // ---- Real-Time Live Ride Pack GPS ----
    fun observeLiveRidePack(rideId: String): Flow<List<LivePackMemberLocation>> {
        val safeRideId = AdminBackendContract.sanitizeDocId(rideId, "ride")
        val path = "${AdminBackendContract.COL_LIVE_RIDE_LOCATIONS}/$safeRideId/riders"
        return callbackFlow {
            val reg = db.collection(AdminBackendContract.COL_LIVE_RIDE_LOCATIONS)
                .document(safeRideId)
                .collection("riders")
                .addSnapshotListener { snap, err ->
                    if (err != null) {
                        FirestoreErrorHandler.handleFirestoreError(err, OperationType.LIST, path)
                        close(err)
                        return@addSnapshotListener
                    }
                    val list = snap?.documents?.mapNotNull {
                        runCatching { SharedCommunityMappers.docToLiveLocation(it) }.getOrNull()
                    } ?: emptyList()
                    trySend(list)
                }
            awaitClose { reg.remove() }
        }.catch { e ->
            if (e is CancellationException) throw e
            FirestoreErrorHandler.handleFirestoreError(e, OperationType.LIST, path)
            throw e
        }
    }

    suspend fun broadcastLiveRideLocation(loc: LivePackMemberLocation): Result<Unit> {
        val uid = runCatching { requireUserId() }.getOrElse { return Result.failure(it) }
        val safeRideId = AdminBackendContract.sanitizeDocId(loc.rideId, "ride")
        val path = "${AdminBackendContract.COL_LIVE_RIDE_LOCATIONS}/$safeRideId/riders/$uid"
        return try {
            db.collection(AdminBackendContract.COL_LIVE_RIDE_LOCATIONS)
                .document(safeRideId)
                .collection("riders")
                .document(uid)
                .set(SharedCommunityMappers.liveLocationToMap(loc.copy(userId = uid, rideId = safeRideId)))
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(FirestoreErrorHandler.handleFirestoreError(e, OperationType.WRITE, path))
        }
    }

    suspend fun clearLiveRideLocation(rideId: String): Result<Unit> {
        val uid = runCatching { requireUserId() }.getOrElse { return Result.failure(it) }
        val safeRideId = AdminBackendContract.sanitizeDocId(rideId, "ride")
        val path = "${AdminBackendContract.COL_LIVE_RIDE_LOCATIONS}/$safeRideId/riders/$uid"
        return try {
            db.collection(AdminBackendContract.COL_LIVE_RIDE_LOCATIONS)
                .document(safeRideId)
                .collection("riders")
                .document(uid)
                .delete()
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(FirestoreErrorHandler.handleFirestoreError(e, OperationType.DELETE, path))
        }
    }

    // ---- Shared Partner Bookings & Orders ----
    fun observeIncomingPartnerBookings(ownerUid: String): Flow<List<SharedPartnerBooking>> = observeApproved(
        collection = AdminBackendContract.COL_PARTNER_BOOKINGS,
        queryBuilder = { it.whereEqualTo("partnerOwnerUid", ownerUid) },
        mapper = SharedCommunityMappers::docToPartnerBooking
    )

    fun observeCustomerPartnerBookings(customerUid: String): Flow<List<SharedPartnerBooking>> = observeApproved(
        collection = AdminBackendContract.COL_PARTNER_BOOKINGS,
        queryBuilder = { it.whereEqualTo("customerUid", customerUid) },
        mapper = SharedCommunityMappers::docToPartnerBooking
    )

    suspend fun createSharedPartnerBooking(booking: SharedPartnerBooking): Result<Unit> {
        val uid = runCatching { requireUserId() }.getOrElse { return Result.failure(it) }
        val docId = AdminBackendContract.sanitizeDocId(booking.id, "pb")
        val path = "${AdminBackendContract.COL_PARTNER_BOOKINGS}/$docId"
        return try {
            db.collection(AdminBackendContract.COL_PARTNER_BOOKINGS)
                .document(docId)
                .set(SharedCommunityMappers.partnerBookingToMap(booking.copy(id = docId, customerUid = uid)))
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(FirestoreErrorHandler.handleFirestoreError(e, OperationType.WRITE, path))
        }
    }

    suspend fun updateSharedPartnerBookingStatus(bookingId: String, status: String, notes: String? = null): Result<Unit> {
        runCatching { requireUserId() }.getOrElse { return Result.failure(it) }
        val docId = AdminBackendContract.sanitizeDocId(bookingId, "pb")
        val path = "${AdminBackendContract.COL_PARTNER_BOOKINGS}/$docId"
        val updates = buildMap<String, Any> {
            put("status", status)
            if (notes != null) put("notes", notes.take(500))
            put("updatedAt", com.google.firebase.firestore.FieldValue.serverTimestamp())
        }
        return try {
            db.collection(AdminBackendContract.COL_PARTNER_BOOKINGS).document(docId).update(updates).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(FirestoreErrorHandler.handleFirestoreError(e, OperationType.UPDATE, path))
        }
    }

    // ---- Partner Live Edit Sync ----
    suspend fun updateOwnedPartner(partner: GaragePlace): Result<Unit> {
        runCatching { requireUserId() }.getOrElse { return Result.failure(it) }
        val docId = AdminBackendContract.sanitizeDocId(partner.id, "prt")
        val path = "${AdminBackendContract.COL_PARTNERS}/$docId"
        return try {
            db.collection(AdminBackendContract.COL_PARTNERS)
                .document(docId)
                .update(SharedCommunityMappers.ownedPartnerUpdateMap(partner))
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(FirestoreErrorHandler.handleFirestoreError(e, OperationType.UPDATE, path))
        }
    }

    // ---- Shared Community Interactions (Likes, Comments, RSVPs, Group Membership) ----
    suspend fun syncSharedPostInteraction(post: FeedPost): Result<Unit> {
        runCatching { requireUserId() }.getOrElse { return Result.failure(it) }
        val docId = AdminBackendContract.sanitizeDocId(post.id, "post")
        return try {
            db.collection(AdminBackendContract.COL_POSTS).document(docId).update(
                mapOf(
                    "likesCount" to post.likesCount.coerceAtLeast(0),
                    "comments" to post.comments.take(150).map { c ->
                        mapOf("id" to c.id, "userId" to c.userId, "text" to c.text, "timestamp" to c.timestamp)
                    },
                    "updatedAt" to com.google.firebase.firestore.FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun syncSharedRideRsvp(ride: Ride): Result<Unit> {
        runCatching { requireUserId() }.getOrElse { return Result.failure(it) }
        val docId = AdminBackendContract.sanitizeDocId(ride.id, "ride")
        return try {
            db.collection(AdminBackendContract.COL_RIDES).document(docId).update(
                mapOf(
                    "participants" to ride.participants.take(300).map { p ->
                        mapOf("userId" to p.userId, "rsvp" to p.rsvp.name)
                    },
                    "spotsLeft" to ride.spotsLeft.coerceAtLeast(0),
                    "updatedAt" to com.google.firebase.firestore.FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun syncSharedEventRsvp(event: RideEvent): Result<Unit> {
        runCatching { requireUserId() }.getOrElse { return Result.failure(it) }
        val docId = AdminBackendContract.sanitizeDocId(event.id, "evt")
        return try {
            db.collection(AdminBackendContract.COL_EVENTS).document(docId).update(
                mapOf(
                    "attendeeIds" to event.attendeeIds.distinct().take(500),
                    "updatedAt" to com.google.firebase.firestore.FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun syncSharedGroupMembership(group: Group): Result<Unit> {
        runCatching { requireUserId() }.getOrElse { return Result.failure(it) }
        val docId = AdminBackendContract.sanitizeDocId(group.id, "grp")
        return try {
            db.collection(AdminBackendContract.COL_GROUPS).document(docId).update(
                mapOf(
                    "memberIds" to group.memberIds.distinct().take(500),
                    "memberCount" to group.memberCount.coerceAtLeast(0),
                    "pendingRequestRiderIds" to group.pendingRequestRiderIds.distinct().take(200),
                    "updatedAt" to com.google.firebase.firestore.FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    // ---- Centralized Admin API Keys Vault (/apiKeys) & Usage Telemetry (/apiUsageLogs) ----
    fun observeActiveClientApiKeys(): Flow<List<ApiKeyConfig>> = observeApproved(
        collection = AdminBackendContract.COL_API_KEYS,
        queryBuilder = {
            it.whereEqualTo("enabled", true)
                .whereEqualTo("scope", "CLIENT_APP")
        },
        mapper = SharedCommunityMappers::docToApiKeyConfig
    )

    fun observeAllApiKeysForAdmin(): Flow<List<ApiKeyConfig>> = observeApproved(
        collection = AdminBackendContract.COL_API_KEYS,
        queryBuilder = { it },
        mapper = SharedCommunityMappers::docToApiKeyConfig
    )

    fun observeAllApiUsageLogsForAdmin(limit: Long = 300L): Flow<List<ApiUsageLog>> = observeApproved(
        collection = AdminBackendContract.COL_API_USAGE_LOGS,
        queryBuilder = {
            it.orderBy("createdAt", Query.Direction.DESCENDING).limit(limit)
        },
        mapper = SharedCommunityMappers::docToApiUsageLog
    )

    suspend fun saveApiKeyConfig(config: ApiKeyConfig, isNew: Boolean): Result<Unit> {
        val user = currentUserOrNull()
            ?: return Result.failure(IllegalStateException("Authentication required to manage API keys."))
        if (!isCurrentSuperAdmin()) {
            return Result.failure(SecurityException("Only the verified Super Admin can manage API keys."))
        }
        val docId = AdminBackendContract.sanitizeDocId(config.id, "key")
        val path = "${AdminBackendContract.COL_API_KEYS}/$docId"
        return try {
            val payload = SharedCommunityMappers.apiKeyConfigToMap(
                config = config.copy(id = docId),
                updatedBy = user.email ?: AdminBackendContract.SUPER_ADMIN_EMAIL
            )
            db.collection(AdminBackendContract.COL_API_KEYS).document(docId).set(payload).await()
            writeAdminAuditEntry(
                adminUid = user.uid,
                adminEmail = user.email ?: AdminBackendContract.SUPER_ADMIN_EMAIL,
                action = if (isNew) "CREATE" else "UPDATE",
                targetCollection = AdminBackendContract.COL_API_KEYS,
                targetId = docId,
                summary = "${if (isNew) "Created" else "Updated"} API key '${config.serviceName}' (${config.provider}, scope=${config.scope}, enabled=${config.enabled})"
            )
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(FirestoreErrorHandler.handleFirestoreError(e, OperationType.WRITE, path))
        }
    }

    suspend fun deleteApiKeyConfig(keyId: String, serviceName: String): Result<Unit> {
        val user = currentUserOrNull()
            ?: return Result.failure(IllegalStateException("Authentication required to delete API keys."))
        if (!isCurrentSuperAdmin()) {
            return Result.failure(SecurityException("Only the verified Super Admin can delete API keys."))
        }
        val docId = AdminBackendContract.sanitizeDocId(keyId, "key")
        val path = "${AdminBackendContract.COL_API_KEYS}/$docId"
        return try {
            db.collection(AdminBackendContract.COL_API_KEYS).document(docId).delete().await()
            writeAdminAuditEntry(
                adminUid = user.uid,
                adminEmail = user.email ?: AdminBackendContract.SUPER_ADMIN_EMAIL,
                action = "DELETE",
                targetCollection = AdminBackendContract.COL_API_KEYS,
                targetId = docId,
                summary = "Deleted API key '$serviceName' ($docId)"
            )
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(FirestoreErrorHandler.handleFirestoreError(e, OperationType.DELETE, path))
        }
    }

    suspend fun recordApiUsageLog(log: ApiUsageLog): Result<Unit> {
        val user = currentUserOrNull() ?: return Result.success(Unit)
        val docId = AdminBackendContract.sanitizeDocId(log.id, "usage")
        val path = "${AdminBackendContract.COL_API_USAGE_LOGS}/$docId"
        return try {
            val payload = SharedCommunityMappers.apiUsageLogToMap(
                log = log.copy(id = docId),
                uid = user.uid,
                email = user.email.orEmpty()
            )
            db.collection(AdminBackendContract.COL_API_USAGE_LOGS).document(docId).set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            // Telemetry failures must never disrupt user flows
            FirestoreErrorHandler.handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun clearUsageLogsForAdmin(logIds: List<String>): Result<Unit> {
        val user = currentUserOrNull()
            ?: return Result.failure(IllegalStateException("Authentication required."))
        if (!isCurrentSuperAdmin()) {
            return Result.failure(SecurityException("Only Super Admin can prune usage logs."))
        }
        return try {
            logIds.take(100).forEach { id ->
                val docId = AdminBackendContract.sanitizeDocId(id, "usage")
                db.collection(AdminBackendContract.COL_API_USAGE_LOGS).document(docId).delete().await()
            }
            writeAdminAuditEntry(
                adminUid = user.uid,
                adminEmail = user.email ?: AdminBackendContract.SUPER_ADMIN_EMAIL,
                action = "DELETE",
                targetCollection = AdminBackendContract.COL_API_USAGE_LOGS,
                targetId = "batch_${logIds.size}",
                summary = "Pruned ${logIds.size.coerceAtMost(100)} API usage log records"
            )
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(FirestoreErrorHandler.handleFirestoreError(e, OperationType.DELETE, AdminBackendContract.COL_API_USAGE_LOGS))
        }
    }

    private suspend fun writeAdminAuditEntry(
        adminUid: String,
        adminEmail: String,
        action: String,
        targetCollection: String,
        targetId: String,
        summary: String
    ) {
        val auditId = "aud_${System.currentTimeMillis()}_${UUID.randomUUID().toString().replace("-", "").take(6)}"
        val payload = mapOf(
            "id" to auditId,
            "adminUid" to adminUid.take(128),
            "adminEmail" to adminEmail.take(160),
            "action" to action,
            "targetCollection" to targetCollection.take(80),
            "targetId" to targetId.take(128),
            "summary" to summary.take(300),
            "createdAt" to com.google.firebase.firestore.FieldValue.serverTimestamp()
        )
        runCatching {
            db.collection(AdminBackendContract.COL_AUDIT_LOGS).document(auditId).set(payload).await()
        }
    }

    // ---- Shared Riding Gear Master Taxonomy (/catalogs/gear_taxonomy) ----
    fun observeActiveGearTaxonomy(): Flow<GearTaxonomyCatalog?> = callbackFlow {
        val reg = db.collection(AdminBackendContract.COL_CATALOGS)
            .whereEqualTo("isActive", true)
            .addSnapshotListener { snap, err ->
                if (err != null) {
                    FirestoreErrorHandler.handleFirestoreError(err, OperationType.LIST, AdminBackendContract.COL_CATALOGS)
                    close(err)
                    return@addSnapshotListener
                }
                val parsed = runCatching {
                    SharedCommunityMappers.docsToGearTaxonomy(snap?.documents.orEmpty())
                }.getOrNull()
                trySend(parsed)
            }
        awaitClose { reg.remove() }
    }.catch { e ->
        val firestoreErr = e as? FirebaseFirestoreException ?: e.cause as? FirebaseFirestoreException
        if (firestoreErr != null) {
            FirestoreErrorHandler.handleFirestoreError(firestoreErr, OperationType.LIST, AdminBackendContract.COL_CATALOGS)
            throw firestoreErr
        }
        if (e is CancellationException) throw e
        FirestoreErrorHandler.handleFirestoreError(e, OperationType.LIST, AdminBackendContract.COL_CATALOGS)
        throw e
    }

    suspend fun saveGearTaxonomy(
        taxonomy: GearTaxonomyCatalog,
        auditSummary: String = "Updated Riding Gear Master Taxonomy"
    ): Result<Unit> {
        val user = currentUserOrNull()
            ?: return Result.failure(IllegalStateException("Authentication required to update gear taxonomy."))
        if (!isCurrentSuperAdmin()) {
            return Result.failure(SecurityException("Only the verified RideCircle Admin can update the master gear taxonomy."))
        }
        val docId = AdminBackendContract.sanitizeDocId(
            taxonomy.id.ifBlank { AdminBackendContract.DOC_GEAR_TAXONOMY },
            "gear_taxonomy"
        )
        val path = "${AdminBackendContract.COL_CATALOGS}/$docId"
        return try {
            val payload = SharedCommunityMappers.gearTaxonomyToCatalogMap(
                taxonomy = taxonomy.copy(id = docId),
                updatedBy = user.email ?: AdminBackendContract.SUPER_ADMIN_EMAIL
            )
            db.collection(AdminBackendContract.COL_CATALOGS).document(docId).set(payload).await()
            writeAdminAuditEntry(
                adminUid = user.uid,
                adminEmail = user.email ?: AdminBackendContract.SUPER_ADMIN_EMAIL,
                action = "UPDATE",
                targetCollection = AdminBackendContract.COL_CATALOGS,
                targetId = docId,
                summary = auditSummary.take(300)
            )
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(FirestoreErrorHandler.handleFirestoreError(e, OperationType.WRITE, path))
        }
    }

    suspend fun seedGearTaxonomyIfMissing(defaultTaxonomy: GearTaxonomyCatalog): Result<Boolean> {
        if (!isCurrentSuperAdmin()) return Result.success(false)
        val docRef = db.collection(AdminBackendContract.COL_CATALOGS)
            .document(AdminBackendContract.DOC_GEAR_TAXONOMY)
        return try {
            val existing = try {
                docRef.get(Source.SERVER).await()
            } catch (_: Exception) {
                docRef.get().await()
            }
            if (!existing.exists() || existing.get("entries") !is List<*> || (existing.get("entries") as List<*>).isEmpty()) {
                return saveGearTaxonomy(
                    taxonomy = defaultTaxonomy,
                    auditSummary = "Seeded master Riding Gear Taxonomy (${defaultTaxonomy.categories.size} categories, ${defaultTaxonomy.totalBrandsCount} brands, ${defaultTaxonomy.totalProductDetailsCount} products)"
                ).map { true }
            }
            val parsedCloud = SharedCommunityMappers.docsToGearTaxonomy(listOf(existing))
            val needsUpgrade = parsedCloud == null ||
                parsedCloud.catalogRevision < defaultTaxonomy.catalogRevision ||
                parsedCloud.totalProductDetailsCount < defaultTaxonomy.totalProductDetailsCount
            if (!needsUpgrade) {
                Result.success(false)
            } else {
                val upgraded = parsedCloud?.mergeWithDefaults(defaultTaxonomy) ?: defaultTaxonomy
                saveGearTaxonomy(
                    taxonomy = upgraded,
                    auditSummary = "Upgraded Riding Gear Taxonomy to rev ${upgraded.catalogRevision} (${upgraded.categories.size} categories, ${upgraded.totalBrandsCount} brands, ${upgraded.totalProductDetailsCount} products with details)"
                ).map { true }
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(
                FirestoreErrorHandler.handleFirestoreError(
                    e,
                    OperationType.WRITE,
                    "${AdminBackendContract.COL_CATALOGS}/${AdminBackendContract.DOC_GEAR_TAXONOMY}"
                )
            )
        }
    }

    // ---- Shared Mods & Accessories Master Taxonomy (/catalogs/accessory_taxonomy) ----
    fun observeActiveAccessoryTaxonomy(): Flow<AccessoryTaxonomyCatalog?> = callbackFlow {
        val reg = db.collection(AdminBackendContract.COL_CATALOGS)
            .whereEqualTo("isActive", true)
            .addSnapshotListener { snap, err ->
                if (err != null) {
                    FirestoreErrorHandler.handleFirestoreError(err, OperationType.LIST, AdminBackendContract.COL_CATALOGS)
                    close(err)
                    return@addSnapshotListener
                }
                val parsed = runCatching {
                    SharedCommunityMappers.docsToAccessoryTaxonomy(snap?.documents.orEmpty())
                }.getOrNull()
                trySend(parsed)
            }
        awaitClose { reg.remove() }
    }.catch { e ->
        val firestoreErr = e as? FirebaseFirestoreException ?: e.cause as? FirebaseFirestoreException
        if (firestoreErr != null) {
            FirestoreErrorHandler.handleFirestoreError(firestoreErr, OperationType.LIST, AdminBackendContract.COL_CATALOGS)
            throw firestoreErr
        }
        if (e is CancellationException) throw e
        FirestoreErrorHandler.handleFirestoreError(e, OperationType.LIST, AdminBackendContract.COL_CATALOGS)
        throw e
    }

    suspend fun saveAccessoryTaxonomy(
        taxonomy: AccessoryTaxonomyCatalog,
        auditSummary: String = "Updated Mods & Accessories Master Taxonomy"
    ): Result<Unit> {
        val user = currentUserOrNull()
            ?: return Result.failure(IllegalStateException("Authentication required to update mods & accessories taxonomy."))
        if (!isCurrentSuperAdmin()) {
            return Result.failure(SecurityException("Only the verified RideCircle Admin can update the master mods & accessories taxonomy."))
        }
        val docId = AdminBackendContract.sanitizeDocId(
            taxonomy.id.ifBlank { AdminBackendContract.DOC_ACCESSORY_TAXONOMY },
            "accessory_taxonomy"
        )
        val path = "${AdminBackendContract.COL_CATALOGS}/$docId"
        return try {
            val payload = SharedCommunityMappers.accessoryTaxonomyToCatalogMap(
                taxonomy = taxonomy.copy(id = docId),
                updatedBy = user.email ?: AdminBackendContract.SUPER_ADMIN_EMAIL
            )
            db.collection(AdminBackendContract.COL_CATALOGS).document(docId).set(payload).await()
            writeAdminAuditEntry(
                adminUid = user.uid,
                adminEmail = user.email ?: AdminBackendContract.SUPER_ADMIN_EMAIL,
                action = "UPDATE",
                targetCollection = AdminBackendContract.COL_CATALOGS,
                targetId = docId,
                summary = auditSummary.take(300)
            )
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(FirestoreErrorHandler.handleFirestoreError(e, OperationType.WRITE, path))
        }
    }

    suspend fun seedAccessoryTaxonomyIfMissing(defaultTaxonomy: AccessoryTaxonomyCatalog): Result<Boolean> {
        if (!isCurrentSuperAdmin()) return Result.success(false)
        val docRef = db.collection(AdminBackendContract.COL_CATALOGS)
            .document(AdminBackendContract.DOC_ACCESSORY_TAXONOMY)
        return try {
            val existing = try {
                docRef.get(Source.SERVER).await()
            } catch (_: Exception) {
                docRef.get().await()
            }
            if (!existing.exists() || existing.get("entries") !is List<*> || (existing.get("entries") as List<*>).isEmpty()) {
                return saveAccessoryTaxonomy(
                    taxonomy = defaultTaxonomy,
                    auditSummary = "Seeded master Mods & Accessories Taxonomy (${defaultTaxonomy.categories.size} categories, ${defaultTaxonomy.totalSubCategoriesCount} subcategories, ${defaultTaxonomy.totalBrandsCount} brands, ${defaultTaxonomy.totalProductsCount} products)"
                ).map { true }
            }
            val parsedCloud = SharedCommunityMappers.docsToAccessoryTaxonomy(listOf(existing))
            val needsUpgrade = parsedCloud == null ||
                parsedCloud.catalogRevision < defaultTaxonomy.catalogRevision
            if (!needsUpgrade) {
                Result.success(false)
            } else {
                val upgraded = parsedCloud?.mergeWithDefaults(defaultTaxonomy) ?: defaultTaxonomy
                saveAccessoryTaxonomy(
                    taxonomy = upgraded,
                    auditSummary = "Upgraded Mods & Accessories Taxonomy to rev ${upgraded.catalogRevision} (${upgraded.categories.size} categories, ${upgraded.totalBrandsCount} brands, ${upgraded.totalProductsCount} products)"
                ).map { true }
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(
                FirestoreErrorHandler.handleFirestoreError(
                    e,
                    OperationType.WRITE,
                    "${AdminBackendContract.COL_CATALOGS}/${AdminBackendContract.DOC_ACCESSORY_TAXONOMY}"
                )
            )
        }
    }
}


