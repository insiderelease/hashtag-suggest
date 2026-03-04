package com.hashtagsuggest.data.model.api

import com.squareup.moshi.Json
import com.squareup.moshi.JsonClass

/**
 * Data class per la risposta delle info profilo web.
 */
@JsonClass(generateAdapter = true)
data class WebProfileInfoResponse(
    @Json(name = "data")
    val data: WebProfileData? = null,
    
    @Json(name = "status")
    val status: String? = null
)

@JsonClass(generateAdapter = true)
data class WebProfileData(
    @Json(name = "user")
    val user: WebProfileUser? = null
)

@JsonClass(generateAdapter = true)
data class WebProfileUser(
    @Json(name = "pk")
    val pk: String? = null,
    
    @Json(name = "username")
    val username: String? = null,
    
    @Json(name = "full_name")
    val fullName: String? = null,
    
    @Json(name = "profile_pic_url")
    val profilePicUrl: String? = null,
    
    @Json(name = "is_private")
    val isPrivate: Boolean? = null,
    
    @Json(name = "is_verified")
    val isVerified: Boolean? = null,
    
    @Json(name = "is_business_account")
    val isBusinessAccount: Boolean? = null,
    
    @Json(name = "follower_count")
    val followerCount: Int? = null,
    
    @Json(name = "following_count")
    val followingCount: Int? = null,
    
    @Json(name = "media_count")
    val mediaCount: Int? = null
)

/**
 * Data class per la risposta dei post recenti di un hashtag.
 */
@JsonClass(generateAdapter = true)
data class HashtagRecentResponse(
    @Json(name = "recent")
    val recent: RecentSection? = null,
    
    @Json(name = "status")
    val status: String? = null
)

@JsonClass(generateAdapter = true)
data class RecentSection(
    @Json(name = "sections")
    val sections: List<Section>? = null
)

@JsonClass(generateAdapter = true)
data class Section(
    @Json(name = "layout_content")
    val layoutContent: LayoutContent? = null
)

@JsonClass(generateAdapter = true)
data class LayoutContent(
    @Json(name = "medias")
    val medias: List<MediaWrapper>? = null
)

@JsonClass(generateAdapter = true)
data class MediaWrapper(
    @Json(name = "media")
    val media: Media? = null
)

@JsonClass(generateAdapter = true)
data class Media(
    @Json(name = "pk")
    val pk: String? = null,
    
    @Json(name = "user")
    val user: MediaUser? = null,
    
    @Json(name = "taken_at")
    val takenAt: Long? = null,
    
    @Json(name = "caption")
    val caption: Caption? = null
)

@JsonClass(generateAdapter = true)
data class MediaUser(
    @Json(name = "pk")
    val pk: String? = null,
    
    @Json(name = "username")
    val username: String? = null,
    
    @Json(name = "full_name")
    val fullName: String? = null,
    
    @Json(name = "profile_pic_url")
    val profilePicUrl: String? = null,
    
    @Json(name = "is_private")
    val isPrivate: Boolean? = null,
    
    @Json(name = "is_verified")
    val isVerified: Boolean? = null
)

@JsonClass(generateAdapter = true)
data class Caption(
    @Json(name = "text")
    val text: String? = null
)

/**
 * Data class per la risposta delle info utente.
 */
@JsonClass(generateAdapter = true)
data class UserInfoResponse(
    @Json(name = "user")
    val user: UserInfo? = null,
    
    @Json(name = "status")
    val status: String? = null
)

@JsonClass(generateAdapter = true)
data class UserInfo(
    @Json(name = "pk")
    val pk: String? = null,
    
    @Json(name = "username")
    val username: String? = null,
    
    @Json(name = "full_name")
    val fullName: String? = null,
    
    @Json(name = "profile_pic_url")
    val profilePicUrl: String? = null,
    
    @Json(name = "biography")
    val biography: String? = null,
    
    @Json(name = "follower_count")
    val followerCount: Int? = null,
    
    @Json(name = "following_count")
    val followingCount: Int? = null,
    
    @Json(name = "media_count")
    val mediaCount: Int? = null,
    
    @Json(name = "is_private")
    val isPrivate: Boolean? = null,
    
    @Json(name = "is_verified")
    val isVerified: Boolean? = null,
    
    @Json(name = "is_business")
    val isBusiness: Boolean? = null,
    
    @Json(name = "external_url")
    val externalUrl: String? = null
)

/**
 * Data class per la risposta del feed utente.
 */
@JsonClass(generateAdapter = true)
data class UserFeedResponse(
    @Json(name = "items")
    val items: List<FeedItem>? = null,
    
    @Json(name = "status")
    val status: String? = null
)

@JsonClass(generateAdapter = true)
data class FeedItem(
    @Json(name = "pk")
    val pk: String? = null,
    
    @Json(name = "taken_at")
    val takenAt: Long? = null,
    
    @Json(name = "caption")
    val caption: Caption? = null
)

/**
 * Data class per la risposta explore (fallback hashtag).
 */
@JsonClass(generateAdapter = true)
data class ExploreResponse(
    @Json(name = "items")
    val items: List<ExploreItem>? = null,
    
    @Json(name = "status")
    val status: String? = null
)

@JsonClass(generateAdapter = true)
data class ExploreItem(
    @Json(name = "media")
    val media: Media? = null
)

/**
 * Data class per errori API Instagram.
 */
@JsonClass(generateAdapter = true)
data class InstagramErrorResponse(
    @Json(name = "message")
    val message: String? = null,
    
    @Json(name = "status")
    val status: String? = null,
    
    @Json(name = "error_type")
    val errorType: String? = null,
    
    @Json(name = "checkpoint_url")
    val checkpointUrl: String? = null,
    
    @Json(name = "lock")
    val lock: Boolean? = null,
    
    @Json(name = "feedback_title")
    val feedbackTitle: String? = null,
    
    @Json(name = "feedback_message")
    val feedbackMessage: String? = null,
    
    @Json(name = "spam")
    val spam: Boolean? = null,
    
    @Json(name = "feedback_action")
    val feedbackAction: String? = null,
    
    @Json(name = "feedback_url")
    val feedbackUrl: String? = null
)

/**
 * Enum per i tipi di errore Instagram.
 */
enum class InstagramErrorType {
    RATE_LIMIT,           // 429 Too Many Requests
    CHALLENGE_REQUIRED,   // Challenge richiesto
    LOGIN_REQUIRED,       // Sessione scaduta
    SPAM_DETECTED,        // Spam rilevato
    UNKNOWN               // Errore sconosciuto
}
