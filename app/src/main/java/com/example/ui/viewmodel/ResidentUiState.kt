package com.example.ui.viewmodel

import com.example.data.model.Complaint
import com.example.data.model.FamilyMember
import com.example.data.model.Flat
import com.example.data.model.MaintenanceBill
import com.example.data.model.PaymentRecord
import com.example.data.model.ResidentInvitation
import com.example.data.model.ResidentNotification
import com.example.data.model.Society
import com.example.data.model.SocietyAnnouncement
import com.example.data.model.SocietyNotice
import com.example.data.model.SupportTicket
import com.example.data.model.UserProfile
import com.example.data.model.Vehicle
import com.example.data.model.Visitor

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

sealed interface ResidentGateState {
    data object Loading : ResidentGateState
    data class Authorized(val profile: UserProfile) : ResidentGateState
    data class InvitationAvailable(val invitations: List<ResidentInvitation>) : ResidentGateState
    data class PendingAuthorization(
        val uid: String,
        val email: String,
        val profile: UserProfile? = null,
        val reason: String
    ) : ResidentGateState
    data class Error(val message: String) : ResidentGateState
}

data class ResidentDashboardBundle(
    val profile: UserProfile,
    val society: Society? = null,
    val flat: Flat? = null,
    val familyMembers: List<FamilyMember> = emptyList(),
    val vehicles: List<Vehicle> = emptyList(),
    val visitors: List<Visitor> = emptyList(),
    val maintenanceBills: List<MaintenanceBill> = emptyList(),
    val payments: List<PaymentRecord> = emptyList(),
    val complaints: List<Complaint> = emptyList(),
    val notices: List<SocietyNotice> = emptyList(),
    val announcements: List<SocietyAnnouncement> = emptyList(),
    val notifications: List<ResidentNotification> = emptyList(),
    val supportTickets: List<SupportTicket> = emptyList()
)
