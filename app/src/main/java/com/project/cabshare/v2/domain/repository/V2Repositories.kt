package com.project.cabshare.v2.domain.repository

import com.project.cabshare.v2.domain.model.*
import kotlinx.coroutines.flow.Flow
import java.util.Date

interface AuthRepository {
    val currentUid: String?
    fun observeAuthState(): Flow<String?>
    suspend fun signInWithGoogleIdToken(idToken: String): Result<V2UserProfile>
    suspend fun signInWithEmail(email: String, password: String): Result<V2UserProfile>
    suspend fun registerWithEmail(email: String, password: String, displayName: String): Result<V2UserProfile>
    suspend fun signOut()
    suspend fun getFirebaseIdToken(): String?
}

interface UserProfileRepository {
    suspend fun getProfile(uid: String): V2UserProfile?
    suspend fun upsertProfile(profile: V2UserProfile)
    suspend fun getPrivateInfo(uid: String): PrivateUserInfo?
    suspend fun updatePrivateInfo(uid: String, info: PrivateUserInfo)
    suspend fun updateFcmToken(uid: String, token: String)
}

interface LocationSearchRepository {
    suspend fun searchPlaces(query: String, biasLat: Double? = null, biasLng: Double? = null): List<PlaceLocation>
    suspend fun getCurrentLocation(): PlaceLocation?
}

interface RoomRepository {
    suspend fun fetchNearbyPublicRooms(centerLat: Double, centerLng: Double, limit: Int = 20): List<Room>
    suspend fun fetchUserRooms(uid: String): List<Room>
    suspend fun createRoom(room: Room, rawPasscode: String?): String
    suspend fun joinPublicRoom(roomId: String, member: RoomMember)
    suspend fun joinPrivateRoomByCode(code: String, rawPasscode: String, member: RoomMember): Result<Room>
    suspend fun leaveRoom(roomId: String, uid: String)
}

interface V2RideRepository {
    suspend fun fetchNearbyOpenRides(centerLat: Double, centerLng: Double, radiusKm: Double = 15.0, limit: Int = 20): List<V2Ride>
    suspend fun fetchRoomRides(roomId: String, limit: Int = 20): List<V2Ride>
    suspend fun fetchUserUpcomingRides(uid: String): List<V2Ride>
    suspend fun fetchUserPastRides(uid: String, beforeDate: Date? = null, limit: Int = 20): List<V2Ride>
    fun observeRide(rideId: String): Flow<V2Ride?>
    suspend fun createRide(ride: V2Ride): String
    suspend fun cancelRide(rideId: String, creatorUid: String)
    suspend fun requestToJoin(rideId: String, request: V2JoinRequest)
    suspend fun acceptJoinRequest(rideId: String, requesterUid: String): Boolean
    suspend fun rejectJoinRequest(rideId: String, requesterUid: String)
    suspend fun leaveRide(rideId: String, uid: String)
    suspend fun hideRideFromHistory(rideId: String, uid: String)
}

interface V2ChatRepository {
    fun connect()
    fun disconnect()
    fun observeLatestMessages(rideId: String, limit: Int = 50): Flow<List<V2ChatMessage>>
    suspend fun sendMessage(rideId: String, message: V2ChatMessage)
}

interface ExpenseRepository {
    fun observeExpenses(rideId: String): Flow<List<Expense>>
    suspend fun addExpense(rideId: String, expense: Expense): String
    suspend fun deleteExpense(rideId: String, expenseId: String)
    fun observeSettlements(rideId: String): Flow<List<Settlement>>
    suspend fun upsertSettlement(rideId: String, settlement: Settlement)
}

interface NotificationRepository {
    fun observeNotifications(uid: String, limit: Int = 30): Flow<List<V2Notification>>
    suspend fun createInAppNotification(targetUid: String, notification: V2Notification)
    suspend fun markAsRead(uid: String, notificationId: String)
    suspend fun sendBackgroundPush(targetUid: String, notification: V2Notification)
}
