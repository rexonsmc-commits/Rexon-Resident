package com.example.data.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

enum class ResidentRole(val rawValue: String, val label: String) {
    FLAT_OWNER("flat_owner", "Flat Owner"),
    TENANT("tenant", "Tenant"),
    FAMILY_MEMBER("family_member", "Family Member"),
    UNKNOWN("unknown", "Unassigned");

    val canManageFlatMembersAndBilling: Boolean
        get() = this == FLAT_OWNER || this == TENANT

    companion object {
        fun fromRaw(raw: String): ResidentRole =
            when (raw.trim().lowercase()) {
                "flat_owner", "owner" -> FLAT_OWNER
                "tenant", "resident" -> TENANT
                "family_member", "authorized_family_member", "family" -> FAMILY_MEMBER
                else -> UNKNOWN
            }
    }
}

enum class VehicleType(val rawValue: String) {
    CAR("Car"),
    BIKE("Bike"),
    SCOOTER("Scooter"),
    EV("EV");

    companion object {
        fun fromRaw(raw: String): VehicleType =
            entries.firstOrNull { it.rawValue.equals(raw, ignoreCase = true) } ?: CAR
    }
}

enum class VisitorPurpose(val rawValue: String) {
    GUEST("Guest"),
    DELIVERY("Delivery"),
    CAB("Cab"),
    SERVICE("Service");

    companion object {
        fun fromRaw(raw: String): VisitorPurpose =
            entries.firstOrNull { it.rawValue.equals(raw, ignoreCase = true) } ?: GUEST
    }
}

enum class VisitorStatus(val rawValue: String, val label: String) {
    PENDING_APPROVAL("pending_approval", "Awaiting Approval"),
    APPROVED("approved", "Approved"),
    REJECTED("rejected", "Declined"),
    CHECKED_IN("checked_in", "Inside Society"),
    CHECKED_OUT("checked_out", "Checked Out");

    companion object {
        fun fromRaw(raw: String): VisitorStatus =
            entries.firstOrNull { it.rawValue.equals(raw, ignoreCase = true) } ?: PENDING_APPROVAL
    }
}

enum class BillStatus(val rawValue: String, val label: String) {
    UNPAID("unpaid", "Pending"),
    OVERDUE("overdue", "Overdue"),
    PAID("paid", "Paid");

    companion object {
        fun fromRaw(raw: String): BillStatus =
            entries.firstOrNull { it.rawValue.equals(raw, ignoreCase = true) } ?: UNPAID
    }
}

enum class PaymentMethod(val rawValue: String) {
    UPI("UPI"),
    BANK_TRANSFER("Bank Transfer"),
    CARD("Card"),
    CHEQUE("Cheque");

    companion object {
        fun fromRaw(raw: String): PaymentMethod =
            entries.firstOrNull { it.rawValue.equals(raw, ignoreCase = true) } ?: UPI
    }
}

enum class PaymentStatus(val rawValue: String, val label: String) {
    PENDING_VERIFICATION("pending_verification", "Verifying"),
    VERIFIED("verified", "Verified"),
    FAILED("failed", "Failed");

    companion object {
        fun fromRaw(raw: String): PaymentStatus =
            entries.firstOrNull { it.rawValue.equals(raw, ignoreCase = true) } ?: PENDING_VERIFICATION
    }
}

enum class ComplaintPriority(val rawValue: String) {
    LOW("Low"),
    MEDIUM("Medium"),
    HIGH("High");

    companion object {
        fun fromRaw(raw: String): ComplaintPriority =
            entries.firstOrNull { it.rawValue.equals(raw, ignoreCase = true) } ?: MEDIUM
    }
}

enum class ComplaintStatus(val rawValue: String, val label: String) {
    OPEN("open", "Open"),
    IN_PROGRESS("in_progress", "In Progress"),
    RESOLVED("resolved", "Resolved"),
    CLOSED("closed", "Closed");

    companion object {
        fun fromRaw(raw: String): ComplaintStatus =
            entries.firstOrNull { it.rawValue.equals(raw, ignoreCase = true) } ?: OPEN
    }
}

enum class NoticePriority(val rawValue: String, val label: String) {
    NORMAL("normal", "Notice"),
    IMPORTANT("important", "Important"),
    URGENT("urgent", "Urgent");

    companion object {
        fun fromRaw(raw: String): NoticePriority =
            entries.firstOrNull { it.rawValue.equals(raw, ignoreCase = true) } ?: NORMAL
    }
}

@Keep
@IgnoreExtraProperties
data class UserProfile(
    @DocumentId val id: String = "",
    val uid: String = "",
    val email: String = "",
    val displayName: String = "",
    val phone: String = "",
    val emergencyContact: String = "",
    val role: String = "",
    val organizationId: String = "",
    val societyId: String = "",
    val societyName: String = "",
    val towerId: String = "",
    val towerName: String = "",
    val wingId: String = "",
    val wingName: String = "",
    val flatId: String = "",
    val flatNumber: String = "",
    val status: String = "",
    val residentialAccess: Boolean = false,
    val invitationId: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val parsedRole: ResidentRole get() = ResidentRole.fromRaw(role)
    val isActiveAuthorizedResident: Boolean
        get() = status.equals("active", ignoreCase = true) &&
            residentialAccess &&
            parsedRole != ResidentRole.UNKNOWN &&
            organizationId.isNotBlank() &&
            societyId.isNotBlank() &&
            flatId.isNotBlank()
}

@Keep
@IgnoreExtraProperties
data class ResidentInvitation(
    @DocumentId val id: String = "",
    val email: String = "",
    val displayName: String = "",
    val role: String = "",
    val organizationId: String = "",
    val societyId: String = "",
    val societyName: String = "",
    val towerId: String = "",
    val towerName: String = "",
    val wingId: String = "",
    val wingName: String = "",
    val flatId: String = "",
    val flatNumber: String = "",
    val status: String = "",
    val acceptedByUid: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val parsedRole: ResidentRole get() = ResidentRole.fromRaw(role)
}

@Keep
@IgnoreExtraProperties
data class Society(
    @DocumentId val id: String = "",
    val organizationId: String = "",
    val name: String = "",
    val address: String = "",
    val city: String = "",
    val helplinePhone: String = "",
    val securityGatePhone: String = "",
    val officeEmail: String = "",
    val visitorApprovalEnabled: Boolean = true,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class Flat(
    @DocumentId val id: String = "",
    val organizationId: String = "",
    val societyId: String = "",
    val towerId: String = "",
    val towerName: String = "",
    val wingId: String = "",
    val wingName: String = "",
    val flatNumber: String = "",
    val floor: Long = 0L,
    val areaSqFt: Long = 0L,
    val occupancyType: String = "owner_occupied",
    val intercomExt: String = "",
    val parkingSlots: String = "",
    val visitorApprovalEnabled: Boolean = true,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class FamilyMember(
    @DocumentId val id: String = "",
    val organizationId: String = "",
    val societyId: String = "",
    val flatId: String = "",
    val name: String = "",
    val relation: String = "",
    val phone: String = "",
    val ageGroup: String = "",
    val residentialAccess: Boolean = true,
    val status: String = "active",
    val addedByUid: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class Vehicle(
    @DocumentId val id: String = "",
    val organizationId: String = "",
    val societyId: String = "",
    val flatId: String = "",
    val vehicleNumber: String = "",
    val vehicleType: String = "Car",
    val modelName: String = "",
    val color: String = "",
    val parkingSlot: String = "",
    val stickerNumber: String = "",
    val status: String = "active",
    val addedByUid: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val parsedType: VehicleType get() = VehicleType.fromRaw(vehicleType)
}

@Keep
@IgnoreExtraProperties
data class Visitor(
    @DocumentId val id: String = "",
    val organizationId: String = "",
    val societyId: String = "",
    val flatId: String = "",
    val visitorName: String = "",
    val phone: String = "",
    val purpose: String = "Guest",
    val vehicleNumber: String = "",
    val gateName: String = "",
    val status: String = "pending_approval",
    val passCode: String = "",
    val createdByUid: String = "",
    val entryTime: Timestamp? = null,
    val exitTime: Timestamp? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val parsedPurpose: VisitorPurpose get() = VisitorPurpose.fromRaw(purpose)
    val parsedStatus: VisitorStatus get() = VisitorStatus.fromRaw(status)
}

@Keep
@IgnoreExtraProperties
data class MaintenanceBill(
    @DocumentId val id: String = "",
    val organizationId: String = "",
    val societyId: String = "",
    val flatId: String = "",
    val billingPeriod: String = "",
    val dueDate: String = "",
    val baseAmount: Double = 0.0,
    val waterCharges: Double = 0.0,
    val sinkingFund: Double = 0.0,
    val penaltyAmount: Double = 0.0,
    val totalAmount: Double = 0.0,
    val status: String = "unpaid",
    val notes: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val parsedStatus: BillStatus get() = BillStatus.fromRaw(status)
}

@Keep
@IgnoreExtraProperties
data class PaymentRecord(
    @DocumentId val id: String = "",
    val organizationId: String = "",
    val societyId: String = "",
    val flatId: String = "",
    val billId: String = "",
    val billingPeriod: String = "",
    val amountPaid: Double = 0.0,
    val paymentMethod: String = "UPI",
    val transactionRef: String = "",
    val receiptNumber: String = "",
    val paidByUid: String = "",
    val paidByName: String = "",
    val status: String = "pending_verification",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val parsedStatus: PaymentStatus get() = PaymentStatus.fromRaw(status)
}

@Keep
@IgnoreExtraProperties
data class Complaint(
    @DocumentId val id: String = "",
    val organizationId: String = "",
    val societyId: String = "",
    val flatId: String = "",
    val title: String = "",
    val category: String = "",
    val description: String = "",
    val priority: String = "Medium",
    val status: String = "open",
    val createdByUid: String = "",
    val createdByName: String = "",
    val adminResponse: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val parsedPriority: ComplaintPriority get() = ComplaintPriority.fromRaw(priority)
    val parsedStatus: ComplaintStatus get() = ComplaintStatus.fromRaw(status)
}

@Keep
@IgnoreExtraProperties
data class SocietyNotice(
    @DocumentId val id: String = "",
    val organizationId: String = "",
    val societyId: String = "",
    val title: String = "",
    val body: String = "",
    val category: String = "",
    val priority: String = "normal",
    val issuedBy: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val parsedPriority: NoticePriority get() = NoticePriority.fromRaw(priority)
}

@Keep
@IgnoreExtraProperties
data class SocietyAnnouncement(
    @DocumentId val id: String = "",
    val organizationId: String = "",
    val societyId: String = "",
    val title: String = "",
    val body: String = "",
    val category: String = "",
    val eventDateText: String = "",
    val venue: String = "",
    val pinned: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class ResidentNotification(
    @DocumentId val id: String = "",
    val organizationId: String = "",
    val societyId: String = "",
    val flatId: String = "",
    val userId: String = "",
    val title: String = "",
    val message: String = "",
    val type: String = "",
    val read: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class SupportTicket(
    @DocumentId val id: String = "",
    val organizationId: String = "",
    val societyId: String = "",
    val flatId: String = "",
    val userId: String = "",
    val userName: String = "",
    val subject: String = "",
    val category: String = "",
    val message: String = "",
    val status: String = "open",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)
