package com.example.data.remote

import android.content.Context
import com.example.R
import com.example.data.model.Complaint
import com.example.data.model.ComplaintPriority
import com.example.data.model.FamilyMember
import com.example.data.model.Flat
import com.example.data.model.MaintenanceBill
import com.example.data.model.PaymentMethod
import com.example.data.model.PaymentRecord
import com.example.data.model.ResidentInvitation
import com.example.data.model.ResidentNotification
import com.example.data.model.Society
import com.example.data.model.SocietyAnnouncement
import com.example.data.model.SocietyNotice
import com.example.data.model.SupportTicket
import com.example.data.model.UserProfile
import com.example.data.model.Vehicle
import com.example.data.model.VehicleType
import com.example.data.model.Visitor
import com.example.data.model.VisitorPurpose
import com.google.firebase.Firebase
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot.ServerTimestampBehavior
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

class ResidentRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireUserId(): String =
        auth.currentUser?.uid
            ?: throw IllegalStateException("User must be signed in with Google before accessing Firestore.")

    private fun <T> observeListQuery(
        uid: String,
        path: String,
        query: Query,
        clazz: Class<T>,
        sorter: (List<T>) -> List<T>
    ): Flow<List<T>> = flow {
        require(uid.isNotBlank()) { "Authenticated UID required." }
        emitAll(
            query.snapshots()
                .map { snapshot ->
                    sorter(snapshot.toObjects(clazz, ServerTimestampBehavior.ESTIMATE))
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(exceptionToLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    fun observeUserProfile(uid: String): Flow<UserProfile?> = flow {
        require(uid.isNotBlank()) { "Authenticated UID required." }
        val path = "users/$uid"
        emitAll(
            db.collection("users").document(uid)
                .snapshots()
                .map { snapshot ->
                    if (snapshot.exists()) {
                        snapshot.toObject(UserProfile::class.java, ServerTimestampBehavior.ESTIMATE)
                    } else null
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(exceptionToLog, OperationType.GET, path)
                    }
                    throw error
                }
        )
    }

    fun observePendingInvitations(uid: String, email: String): Flow<List<ResidentInvitation>> =
        observeListQuery(
            uid = uid,
            path = "resident_invitations",
            query = db.collection("resident_invitations").whereEqualTo("email", email),
            clazz = ResidentInvitation::class.java,
            sorter = { items ->
                items.filter { it.status.equals("pending", ignoreCase = true) }
                    .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
            }
        )

    fun observeSociety(uid: String, societyId: String): Flow<Society?> = flow {
        require(uid.isNotBlank() && societyId.isNotBlank())
        val path = "societies/$societyId"
        emitAll(
            db.collection("societies").document(societyId)
                .snapshots()
                .map { snapshot ->
                    if (snapshot.exists()) {
                        snapshot.toObject(Society::class.java, ServerTimestampBehavior.ESTIMATE)
                    } else null
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(exceptionToLog, OperationType.GET, path)
                    }
                    throw error
                }
        )
    }

    fun observeFlat(uid: String, flatId: String): Flow<Flat?> = flow {
        require(uid.isNotBlank() && flatId.isNotBlank())
        val path = "flats/$flatId"
        emitAll(
            db.collection("flats").document(flatId)
                .snapshots()
                .map { snapshot ->
                    if (snapshot.exists()) {
                        snapshot.toObject(Flat::class.java, ServerTimestampBehavior.ESTIMATE)
                    } else null
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(exceptionToLog, OperationType.GET, path)
                    }
                    throw error
                }
        )
    }

    fun observeFamilyMembers(uid: String, orgId: String, societyId: String, flatId: String): Flow<List<FamilyMember>> =
        observeListQuery(
            uid = uid,
            path = "family_members",
            query = db.collection("family_members")
                .whereEqualTo("organizationId", orgId)
                .whereEqualTo("societyId", societyId)
                .whereEqualTo("flatId", flatId),
            clazz = FamilyMember::class.java,
            sorter = { items -> items.sortedByDescending { it.createdAt ?: Timestamp(0, 0) } }
        )

    fun observeVehicles(uid: String, orgId: String, societyId: String, flatId: String): Flow<List<Vehicle>> =
        observeListQuery(
            uid = uid,
            path = "vehicles",
            query = db.collection("vehicles")
                .whereEqualTo("organizationId", orgId)
                .whereEqualTo("societyId", societyId)
                .whereEqualTo("flatId", flatId),
            clazz = Vehicle::class.java,
            sorter = { items -> items.sortedByDescending { it.createdAt ?: Timestamp(0, 0) } }
        )

    fun observeVisitors(uid: String, orgId: String, societyId: String, flatId: String): Flow<List<Visitor>> =
        observeListQuery(
            uid = uid,
            path = "visitors",
            query = db.collection("visitors")
                .whereEqualTo("organizationId", orgId)
                .whereEqualTo("societyId", societyId)
                .whereEqualTo("flatId", flatId),
            clazz = Visitor::class.java,
            sorter = { items -> items.sortedByDescending { it.createdAt ?: Timestamp(0, 0) } }
        )

    fun observeMaintenanceBills(uid: String, orgId: String, societyId: String, flatId: String): Flow<List<MaintenanceBill>> =
        observeListQuery(
            uid = uid,
            path = "maintenance_bills",
            query = db.collection("maintenance_bills")
                .whereEqualTo("organizationId", orgId)
                .whereEqualTo("societyId", societyId)
                .whereEqualTo("flatId", flatId),
            clazz = MaintenanceBill::class.java,
            sorter = { items -> items.sortedByDescending { it.createdAt ?: Timestamp(0, 0) } }
        )

    fun observePayments(uid: String, orgId: String, societyId: String, flatId: String): Flow<List<PaymentRecord>> =
        observeListQuery(
            uid = uid,
            path = "payments",
            query = db.collection("payments")
                .whereEqualTo("organizationId", orgId)
                .whereEqualTo("societyId", societyId)
                .whereEqualTo("flatId", flatId),
            clazz = PaymentRecord::class.java,
            sorter = { items -> items.sortedByDescending { it.createdAt ?: Timestamp(0, 0) } }
        )

    fun observeComplaints(uid: String, orgId: String, societyId: String, flatId: String): Flow<List<Complaint>> =
        observeListQuery(
            uid = uid,
            path = "complaints",
            query = db.collection("complaints")
                .whereEqualTo("organizationId", orgId)
                .whereEqualTo("societyId", societyId)
                .whereEqualTo("flatId", flatId),
            clazz = Complaint::class.java,
            sorter = { items -> items.sortedByDescending { it.createdAt ?: Timestamp(0, 0) } }
        )

    fun observeNotices(uid: String, orgId: String, societyId: String): Flow<List<SocietyNotice>> =
        observeListQuery(
            uid = uid,
            path = "notices",
            query = db.collection("notices")
                .whereEqualTo("organizationId", orgId)
                .whereEqualTo("societyId", societyId),
            clazz = SocietyNotice::class.java,
            sorter = { items -> items.sortedByDescending { it.createdAt ?: Timestamp(0, 0) } }
        )

    fun observeAnnouncements(uid: String, orgId: String, societyId: String): Flow<List<SocietyAnnouncement>> =
        observeListQuery(
            uid = uid,
            path = "announcements",
            query = db.collection("announcements")
                .whereEqualTo("organizationId", orgId)
                .whereEqualTo("societyId", societyId),
            clazz = SocietyAnnouncement::class.java,
            sorter = { items ->
                items.sortedWith(
                    compareByDescending<SocietyAnnouncement> { it.pinned }
                        .thenByDescending { it.createdAt ?: Timestamp(0, 0) }
                )
            }
        )

    fun observeNotifications(uid: String): Flow<List<ResidentNotification>> =
        observeListQuery(
            uid = uid,
            path = "notifications",
            query = db.collection("notifications").whereEqualTo("userId", uid),
            clazz = ResidentNotification::class.java,
            sorter = { items -> items.sortedByDescending { it.createdAt ?: Timestamp(0, 0) } }
        )

    fun observeSupportTickets(uid: String): Flow<List<SupportTicket>> =
        observeListQuery(
            uid = uid,
            path = "support_tickets",
            query = db.collection("support_tickets").whereEqualTo("userId", uid),
            clazz = SupportTicket::class.java,
            sorter = { items -> items.sortedByDescending { it.createdAt ?: Timestamp(0, 0) } }
        )

    // --- Mutations ---

    suspend fun claimInvitation(invitation: ResidentInvitation): Result<Unit> {
        var path = "users"
        return try {
            val user = auth.currentUser
                ?: throw IllegalStateException("Google Sign-In required before claiming invitation.")
            val uid = user.uid
            val email = user.email ?: throw IllegalStateException("Authenticated email unavailable.")
            require(invitation.id.isNotBlank()) { "Invitation ID is missing." }

            val userRef = db.collection("users").document(uid)
            val inviteRef = db.collection("resident_invitations").document(invitation.id)
            path = userRef.path

            val displayName = invitation.displayName.ifBlank { user.displayName ?: "Resident" }.take(80)
            val userPayload = mapOf<String, Any?>(
                "uid" to uid,
                "email" to email,
                "displayName" to displayName,
                "role" to invitation.role,
                "organizationId" to invitation.organizationId,
                "societyId" to invitation.societyId,
                "societyName" to invitation.societyName,
                "towerId" to invitation.towerId.takeIf { it.isNotBlank() },
                "towerName" to invitation.towerName.takeIf { it.isNotBlank() },
                "wingId" to invitation.wingId.takeIf { it.isNotBlank() },
                "wingName" to invitation.wingName.takeIf { it.isNotBlank() },
                "flatId" to invitation.flatId,
                "flatNumber" to invitation.flatNumber,
                "status" to "active",
                "residentialAccess" to true,
                "invitationId" to invitation.id,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null }

            val inviteUpdate = mapOf<String, Any>(
                "status" to "accepted",
                "acceptedByUid" to uid,
                "updatedAt" to FieldValue.serverTimestamp()
            )

            db.runBatch { batch ->
                batch.set(userRef, userPayload)
                batch.update(inviteRef, inviteUpdate)
            }.await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun updatePersonalProfile(
        uid: String,
        displayName: String,
        phone: String?,
        emergencyContact: String?
    ): Result<Unit> {
        val path = "users/$uid"
        return try {
            val signedInUid = requireUserId()
            check(signedInUid == uid) { "Refusing cross-user profile update." }
            val trimmedName = displayName.trim()
            require(trimmedName.length in 1..80) { "Name must be between 1 and 80 characters." }
            val trimmedPhone = phone?.trim()?.take(24) ?: ""
            val trimmedEmergency = emergencyContact?.trim()?.take(60) ?: ""

            db.collection("users").document(uid).update(
                mapOf(
                    "displayName" to trimmedName,
                    "phone" to trimmedPhone,
                    "emergencyContact" to trimmedEmergency,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun addFamilyMember(
        profile: UserProfile,
        name: String,
        relation: String,
        phone: String?,
        ageGroup: String?,
        residentialAccess: Boolean
    ): Result<Unit> {
        var path = "family_members"
        return try {
            val uid = requireUserId()
            val trimmedName = name.trim()
            val trimmedRelation = relation.trim()
            require(trimmedName.length in 1..80) { "Member name must be 1 to 80 characters." }
            require(trimmedRelation.length in 1..40) { "Relation must be 1 to 40 characters." }

            val docRef = db.collection("family_members").document()
            path = docRef.path
            val payload = mapOf<String, Any?>(
                "organizationId" to profile.organizationId,
                "societyId" to profile.societyId,
                "flatId" to profile.flatId,
                "name" to trimmedName,
                "relation" to trimmedRelation,
                "phone" to phone?.trim()?.takeIf { it.isNotBlank() }?.take(24),
                "ageGroup" to ageGroup?.trim()?.takeIf { it.isNotBlank() }?.take(30),
                "residentialAccess" to residentialAccess,
                "status" to "active",
                "addedByUid" to uid,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null }

            docRef.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteFamilyMember(memberId: String): Result<Unit> {
        val path = "family_members/$memberId"
        return try {
            requireUserId()
            require(memberId.isNotBlank())
            db.collection("family_members").document(memberId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun addVehicle(
        profile: UserProfile,
        vehicleNumber: String,
        vehicleType: VehicleType,
        modelName: String?,
        color: String?,
        parkingSlot: String?
    ): Result<Unit> {
        var path = "vehicles"
        return try {
            val uid = requireUserId()
            val formattedNumber = vehicleNumber.trim().uppercase()
            require(formattedNumber.length in 3..24) { "Vehicle number must be 3 to 24 characters." }

            val docRef = db.collection("vehicles").document()
            path = docRef.path
            val payload = mapOf<String, Any?>(
                "organizationId" to profile.organizationId,
                "societyId" to profile.societyId,
                "flatId" to profile.flatId,
                "vehicleNumber" to formattedNumber,
                "vehicleType" to vehicleType.rawValue,
                "modelName" to modelName?.trim()?.takeIf { it.isNotBlank() }?.take(60),
                "color" to color?.trim()?.takeIf { it.isNotBlank() }?.take(30),
                "parkingSlot" to parkingSlot?.trim()?.takeIf { it.isNotBlank() }?.take(30),
                "status" to "active",
                "addedByUid" to uid,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null }

            docRef.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteVehicle(vehicleId: String): Result<Unit> {
        val path = "vehicles/$vehicleId"
        return try {
            requireUserId()
            require(vehicleId.isNotBlank())
            db.collection("vehicles").document(vehicleId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun preApproveVisitor(
        profile: UserProfile,
        visitorName: String,
        phone: String?,
        purpose: VisitorPurpose,
        vehicleNumber: String?,
        passCode: String
    ): Result<Unit> {
        var path = "visitors"
        return try {
            val uid = requireUserId()
            val trimmedName = visitorName.trim()
            require(trimmedName.length in 1..80) { "Visitor name must be 1 to 80 characters." }

            val docRef = db.collection("visitors").document()
            path = docRef.path
            val payload = mapOf<String, Any?>(
                "organizationId" to profile.organizationId,
                "societyId" to profile.societyId,
                "flatId" to profile.flatId,
                "visitorName" to trimmedName,
                "phone" to phone?.trim()?.takeIf { it.isNotBlank() }?.take(24),
                "purpose" to purpose.rawValue,
                "vehicleNumber" to vehicleNumber?.trim()?.uppercase()?.takeIf { it.isNotBlank() }?.take(24),
                "gateName" to "Main Gate",
                "status" to "approved",
                "passCode" to passCode.take(16),
                "createdByUid" to uid,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null }

            docRef.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun respondToVisitor(visitorId: String, approve: Boolean): Result<Unit> {
        val path = "visitors/$visitorId"
        return try {
            requireUserId()
            require(visitorId.isNotBlank())
            db.collection("visitors").document(visitorId).update(
                mapOf(
                    "status" to if (approve) "approved" else "rejected",
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun submitPayment(
        profile: UserProfile,
        bill: MaintenanceBill,
        paymentMethod: PaymentMethod,
        transactionRef: String
    ): Result<Unit> {
        var path = "payments"
        return try {
            val uid = requireUserId()
            val refText = transactionRef.trim()
            require(refText.length in 3..80) { "Transaction reference must be 3 to 80 characters." }
            require(bill.totalAmount > 0.0) { "Bill amount must be positive." }

            val docRef = db.collection("payments").document()
            path = docRef.path
            val payload = mapOf(
                "organizationId" to profile.organizationId,
                "societyId" to profile.societyId,
                "flatId" to profile.flatId,
                "billId" to bill.id,
                "billingPeriod" to bill.billingPeriod.take(60),
                "amountPaid" to bill.totalAmount,
                "paymentMethod" to paymentMethod.rawValue,
                "transactionRef" to refText,
                "paidByUid" to uid,
                "paidByName" to profile.displayName.ifBlank { "Resident" }.take(80),
                "status" to "pending_verification",
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            docRef.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun raiseComplaint(
        profile: UserProfile,
        title: String,
        category: String,
        description: String,
        priority: ComplaintPriority
    ): Result<Unit> {
        var path = "complaints"
        return try {
            val uid = requireUserId()
            val trimmedTitle = title.trim()
            val trimmedDesc = description.trim()
            val trimmedCategory = category.trim()
            require(trimmedTitle.length in 3..120) { "Title must be 3 to 120 characters." }
            require(trimmedCategory.length in 2..40) { "Category must be 2 to 40 characters." }
            require(trimmedDesc.length in 5..1000) { "Description must be 5 to 1000 characters." }

            val docRef = db.collection("complaints").document()
            path = docRef.path
            val payload = mapOf(
                "organizationId" to profile.organizationId,
                "societyId" to profile.societyId,
                "flatId" to profile.flatId,
                "title" to trimmedTitle,
                "category" to trimmedCategory,
                "description" to trimmedDesc,
                "priority" to priority.rawValue,
                "status" to "open",
                "createdByUid" to uid,
                "createdByName" to profile.displayName.ifBlank { "Resident" }.take(80),
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            docRef.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun closeResolvedComplaint(complaintId: String): Result<Unit> {
        val path = "complaints/$complaintId"
        return try {
            requireUserId()
            require(complaintId.isNotBlank())
            db.collection("complaints").document(complaintId).update(
                mapOf(
                    "status" to "closed",
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun markNotificationRead(notificationId: String): Result<Unit> {
        val path = "notifications/$notificationId"
        return try {
            requireUserId()
            require(notificationId.isNotBlank())
            db.collection("notifications").document(notificationId).update(
                mapOf(
                    "read" to true,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun submitSupportTicket(
        profile: UserProfile,
        subject: String,
        category: String,
        message: String
    ): Result<Unit> {
        var path = "support_tickets"
        return try {
            val uid = requireUserId()
            val trimmedSubject = subject.trim()
            val trimmedMessage = message.trim()
            val trimmedCategory = category.trim()
            require(trimmedSubject.length in 3..120) { "Subject must be 3 to 120 characters." }
            require(trimmedCategory.length in 2..50) { "Category must be 2 to 50 characters." }
            require(trimmedMessage.length in 5..1000) { "Message must be 5 to 1000 characters." }

            val docRef = db.collection("support_tickets").document()
            path = docRef.path
            val payload = mapOf(
                "organizationId" to profile.organizationId,
                "societyId" to profile.societyId,
                "flatId" to profile.flatId,
                "userId" to uid,
                "userName" to profile.displayName.ifBlank { "Resident" }.take(80),
                "subject" to trimmedSubject,
                "category" to trimmedCategory,
                "message" to trimmedMessage,
                "status" to "open",
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            docRef.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }
}
