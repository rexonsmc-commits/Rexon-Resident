package com.example.ui.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.model.ComplaintPriority
import com.example.data.model.MaintenanceBill
import com.example.data.model.PaymentMethod
import com.example.data.model.ResidentInvitation
import com.example.data.model.UserProfile
import com.example.data.model.VehicleType
import com.example.data.model.VisitorPurpose
import com.example.data.remote.ResidentRepository
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

@OptIn(ExperimentalCoroutinesApi::class)
class ResidentViewModel(
    private val repository: ResidentRepository,
    private val currentUserId: String,
    private val currentUserEmail: String
) : ViewModel() {

    private val _actionMessage = MutableStateFlow<String?>(null)
    val actionMessage: StateFlow<String?> = _actionMessage.asStateFlow()

    private val _isMutating = MutableStateFlow(false)
    val isMutating: StateFlow<Boolean> = _isMutating.asStateFlow()

    private val invitationsFlow: Flow<List<ResidentInvitation>> =
        if (currentUserEmail.isBlank()) {
            flowOf(emptyList())
        } else {
            repository.observePendingInvitations(currentUserId, currentUserEmail)
                .catch { error ->
                    unwrapFirestoreErrorOrRethrow(error, "invitations")
                    emit(emptyList())
                }
        }

    val gateState: StateFlow<ResidentGateState> =
        repository.observeUserProfile(currentUserId)
            .flatMapLatest { profile ->
                when {
                    profile == null -> invitationsFlow.map { invites ->
                        if (invites.isNotEmpty()) {
                            ResidentGateState.InvitationAvailable(invites)
                        } else {
                            ResidentGateState.PendingAuthorization(
                                uid = currentUserId,
                                email = currentUserEmail,
                                reason = "Your account has not been linked to a society and flat by your Society Admin in Rexon Management App."
                            )
                        }
                    }
                    !profile.isActiveAuthorizedResident -> {
                        val reason = when {
                            !profile.status.equals("active", ignoreCase = true) ->
                                "Your resident account is currently inactive. Contact your Society Admin in Rexon Management App."
                            !profile.residentialAccess ->
                                "Residential App access is disabled for your profile. Contact your Society Admin."
                            profile.parsedRole == com.example.data.model.ResidentRole.UNKNOWN ->
                                "Only Flat Owners, Tenants, and Authorized Family Members can access the Residential App."
                            else ->
                                "Your flat or society assignment is incomplete. Contact your Society Admin."
                        }
                        flowOf(
                            ResidentGateState.PendingAuthorization(
                                uid = currentUserId,
                                email = currentUserEmail,
                                profile = profile,
                                reason = reason
                            )
                        )
                    }
                    else -> flowOf(ResidentGateState.Authorized(profile))
                }
            }
            .catch { error ->
                val root = unwrapFirestoreErrorOrRethrow(error, "user profile")
                emit(ResidentGateState.Error(root.message ?: "Unable to verify resident profile"))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
                initialValue = ResidentGateState.Loading
            )

    val dashboardState: StateFlow<UiState<ResidentDashboardBundle>> =
        gateState
            .flatMapLatest { gate ->
                if (gate !is ResidentGateState.Authorized) {
                    flowOf<UiState<ResidentDashboardBundle>>(UiState.Loading)
                } else {
                    observeAuthorizedBundle(gate.profile)
                        .map<ResidentDashboardBundle, UiState<ResidentDashboardBundle>> { UiState.Success(it) }
                        .catch { error ->
                            val root = unwrapFirestoreErrorOrRethrow(error, "dashboard data")
                            emit(UiState.Error(root.message ?: "Failed to sync residential data"))
                        }
                }
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
                initialValue = UiState.Loading
            )

    private fun observeAuthorizedBundle(profile: UserProfile): Flow<ResidentDashboardBundle> {
        val orgId = profile.organizationId
        val societyId = profile.societyId
        val flatId = profile.flatId

        val baseFlow = combine(
            repository.observeSociety(currentUserId, societyId).catch { unwrapFirestoreErrorOrRethrow(it, "society"); emit(null) },
            repository.observeFlat(currentUserId, flatId).catch { unwrapFirestoreErrorOrRethrow(it, "flat"); emit(null) },
            repository.observeFamilyMembers(currentUserId, orgId, societyId, flatId),
            repository.observeVehicles(currentUserId, orgId, societyId, flatId),
            repository.observeVisitors(currentUserId, orgId, societyId, flatId)
        ) { society, flat, family, vehicles, visitors ->
            ResidentDashboardBundle(
                profile = profile,
                society = society,
                flat = flat,
                familyMembers = family,
                vehicles = vehicles,
                visitors = visitors
            )
        }

        val financialAndHelpFlow = combine(
            repository.observeMaintenanceBills(currentUserId, orgId, societyId, flatId),
            repository.observePayments(currentUserId, orgId, societyId, flatId),
            repository.observeComplaints(currentUserId, orgId, societyId, flatId),
            repository.observeSupportTickets(currentUserId)
        ) { bills, payments, complaints, tickets ->
            Quad(bills, payments, complaints, tickets)
        }

        val communityFlow = combine(
            repository.observeNotices(currentUserId, orgId, societyId),
            repository.observeAnnouncements(currentUserId, orgId, societyId),
            repository.observeNotifications(currentUserId)
        ) { notices, announcements, notifications ->
            Triple(notices, announcements, notifications)
        }

        return combine(baseFlow, financialAndHelpFlow, communityFlow) { base, fin, comm ->
            base.copy(
                maintenanceBills = fin.first,
                payments = fin.second,
                complaints = fin.third,
                supportTickets = fin.fourth,
                notices = comm.first,
                announcements = comm.second,
                notifications = comm.third
            )
        }
    }

    fun clearActionMessage() {
        _actionMessage.value = null
    }

    fun claimInvitation(invitation: ResidentInvitation) = launchMutation(
        successMessage = "Welcome to ${invitation.societyName}, Flat ${invitation.flatNumber}!"
    ) {
        repository.claimInvitation(invitation)
    }

    fun updatePersonalProfile(
        displayName: String,
        phone: String?,
        emergencyContact: String?
    ) = launchMutation(successMessage = "Profile updated") {
        repository.updatePersonalProfile(currentUserId, displayName, phone, emergencyContact)
    }

    fun addFamilyMember(
        profile: UserProfile,
        name: String,
        relation: String,
        phone: String?,
        ageGroup: String?,
        residentialAccess: Boolean
    ) = launchMutation(successMessage = "Family member added") {
        repository.addFamilyMember(profile, name, relation, phone, ageGroup, residentialAccess)
    }

    fun deleteFamilyMember(memberId: String) = launchMutation(successMessage = "Family member removed") {
        repository.deleteFamilyMember(memberId)
    }

    fun addVehicle(
        profile: UserProfile,
        vehicleNumber: String,
        vehicleType: VehicleType,
        modelName: String?,
        color: String?,
        parkingSlot: String?
    ) = launchMutation(successMessage = "Vehicle registered") {
        repository.addVehicle(profile, vehicleNumber, vehicleType, modelName, color, parkingSlot)
    }

    fun deleteVehicle(vehicleId: String) = launchMutation(successMessage = "Vehicle removed") {
        repository.deleteVehicle(vehicleId)
    }

    fun preApproveVisitor(
        profile: UserProfile,
        visitorName: String,
        phone: String?,
        purpose: VisitorPurpose,
        vehicleNumber: String?
    ) {
        val passCode = (1000..9999).random().toString()
        launchMutation(successMessage = "Visitor pre-approved (Pass: $passCode)") {
            repository.preApproveVisitor(profile, visitorName, phone, purpose, vehicleNumber, passCode)
        }
    }

    fun respondToVisitor(visitorId: String, approve: Boolean) = launchMutation(
        successMessage = if (approve) "Visitor approved for entry" else "Visitor request declined"
    ) {
        repository.respondToVisitor(visitorId, approve)
    }

    fun submitPayment(
        profile: UserProfile,
        bill: MaintenanceBill,
        paymentMethod: PaymentMethod,
        transactionRef: String
    ) = launchMutation(successMessage = "Payment reference submitted for verification") {
        repository.submitPayment(profile, bill, paymentMethod, transactionRef)
    }

    fun raiseComplaint(
        profile: UserProfile,
        title: String,
        category: String,
        description: String,
        priority: ComplaintPriority
    ) = launchMutation(successMessage = "Complaint submitted to Society Helpdesk") {
        repository.raiseComplaint(profile, title, category, description, priority)
    }

    fun closeResolvedComplaint(complaintId: String) = launchMutation(successMessage = "Complaint marked closed") {
        repository.closeResolvedComplaint(complaintId)
    }

    fun markNotificationRead(notificationId: String) = launchMutation(successMessage = null) {
        repository.markNotificationRead(notificationId)
    }

    fun submitSupportTicket(
        profile: UserProfile,
        subject: String,
        category: String,
        message: String
    ) = launchMutation(successMessage = "Support ticket sent") {
        repository.submitSupportTicket(profile, subject, category, message)
    }

    private fun launchMutation(
        successMessage: String?,
        block: suspend () -> Result<Unit>
    ) {
        viewModelScope.launch {
            _isMutating.value = true
            val result = block()
            _isMutating.value = false
            result.onSuccess {
                if (successMessage != null) {
                    _actionMessage.value = successMessage
                }
            }.onFailure { error ->
                _actionMessage.value = error.localizedMessage ?: "Action could not be completed"
            }
        }
    }

    private fun unwrapFirestoreErrorOrRethrow(error: Throwable, label: String): Throwable {
        val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) throw error
        val root = firestoreError ?: error
        Log.w(TAG, "Error observing $label", root)
        return root
    }

    private data class Quad<A, B, C, D>(val first: A, val second: B, val third: C, val fourth: D)

    private companion object {
        const val TAG = "ResidentVM"
        const val STOP_TIMEOUT_MILLIS = 5000L
    }
}
