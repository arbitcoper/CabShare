package com.project.cabshare.v2.domain.model

import java.util.Date

data class PlaceLocation(
    val placeId: String = "",
    val name: String = "",
    val address: String = "",
    val lat: Double = 0.0,
    val lng: Double = 0.0,
    val geohash5: String = "",
    val city: String = ""
)

data class V2UserProfile(
    val uid: String = "",
    val displayName: String = "",
    val photoUrl: String = "",
    val verifiedOrg: String? = null,
    val fcmToken: String? = null,
    val joinedRoomIds: List<String> = emptyList(),
    val completedRidesCount: Int = 0,
    val createdAt: Date = Date()
)

data class PrivateUserInfo(
    val email: String = "",
    val upiId: String = ""
)

enum class RoomVisibility {
    PUBLIC,
    PRIVATE
}

data class Room(
    val roomId: String = "",
    val name: String = "",
    val description: String = "",
    val visibility: RoomVisibility = RoomVisibility.PUBLIC,
    val code: String = "",
    val salt: String = "",
    val creatorUid: String = "",
    val memberCount: Int = 1,
    val location: PlaceLocation? = null,
    val geohash5: String = "",
    val createdAt: Date = Date()
)

enum class RoomRole {
    ADMIN,
    MEMBER
}

data class RoomMember(
    val uid: String = "",
    val displayName: String = "",
    val role: RoomRole = RoomRole.MEMBER,
    val joinedAt: Date = Date()
)

enum class RideVisibility {
    OPEN,
    PUBLIC,
    PRIVATE
}

enum class RideStatus {
    OPEN,
    FULL,
    CANCELLED
}

enum class TripTag {
    NONE,
    TRAIN,
    FLIGHT
}

data class ParticipantSummary(
    val uid: String = "",
    val displayName: String = "",
    val photoUrl: String = ""
)

data class V2Ride(
    val rideId: String = "",
    val roomId: String? = null,
    val roomVisibility: RideVisibility = RideVisibility.OPEN,
    val origin: PlaceLocation = PlaceLocation(),
    val destination: PlaceLocation = PlaceLocation(),
    val originGeohash5: String = "",
    val destGeohash5: String = "",
    // Seeded for Phase 2 (1-to-many / multi-stop route matching) without DB migration
    val waypoints: List<PlaceLocation> = emptyList(),
    val encodedPolyline: String = "",
    val dateTime: Date = Date(),
    val maxPassengers: Int = 4,
    val seatCount: Int = 1,
    val creatorUid: String = "",
    val participantUids: List<String> = emptyList(),
    val pendingUids: List<String> = emptyList(),
    val participantsSummary: Map<String, ParticipantSummary> = emptyMap(),
    val notes: String = "",
    val tripTag: TripTag = TripTag.NONE,
    val tripNumber: String = "",
    val tripName: String = "",
    val status: RideStatus = RideStatus.OPEN,
    val deletedHistoryUids: List<String> = emptyList(),
    val createdAt: Date = Date()
)

enum class V2RequestStatus {
    PENDING,
    ACCEPTED,
    REJECTED
}

data class V2JoinRequest(
    val uid: String = "",
    val displayName: String = "",
    val message: String = "",
    val status: V2RequestStatus = V2RequestStatus.PENDING,
    val createdAt: Date = Date()
)

enum class SplitType {
    EQUAL,
    EXACT,
    SHARES
}

data class Expense(
    val expenseId: String = "",
    val paidByUid: String = "",
    val title: String = "",
    val amountPaise: Long = 0L,
    val splitType: SplitType = SplitType.EQUAL,
    val splits: Map<String, Long> = emptyMap(),
    val createdAt: Date = Date()
)

enum class SettlementStatus {
    PENDING,
    PAID_CLAIMED,
    CONFIRMED
}

data class Settlement(
    val settlementId: String = "",
    val fromUid: String = "",
    val toUid: String = "",
    val amountPaise: Long = 0L,
    val status: SettlementStatus = SettlementStatus.PENDING,
    val updatedAt: Date = Date()
)

data class V2ChatMessage(
    val messageId: String = "",
    val senderUid: String = "",
    val senderName: String = "",
    val text: String = "",
    val createdAt: Long = System.currentTimeMillis()
)

enum class V2NotificationType {
    REQUEST_RECEIVED,
    REQUEST_ACCEPTED,
    REQUEST_REJECTED,
    PASSENGER_JOINED,
    RIDE_CANCELLED,
    SETTLEMENT_REQUESTED,
    OTHER
}

data class V2Notification(
    val id: String = "",
    val type: V2NotificationType = V2NotificationType.OTHER,
    val title: String = "",
    val body: String = "",
    val rideId: String? = null,
    val roomId: String? = null,
    val isRead: Boolean = false,
    val createdAt: Date = Date()
)
