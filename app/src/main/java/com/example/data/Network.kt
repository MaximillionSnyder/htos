package com.example.data

import okhttp3.MultipartBody
import okhttp3.RequestBody
import retrofit2.Response
import retrofit2.http.*

// Models for OAuth responses
data class HuaweiTokenResponse(
    val access_token: String,
    val refresh_token: String?,
    val expires_in: Long
)

data class StravaTokenResponse(
    val access_token: String,
    val refresh_token: String,
    val expires_at: Long, // epoch seconds
    val athlete: StravaAthlete?
)

data class StravaAthlete(
    val id: Long,
    val firstname: String?,
    val lastname: String?,
    val username: String?
)

// Huawei Health Kit REST Models
data class HuaweiActivityRecordListResponse(
    val activityRecord: List<HuaweiActivityRecord>?
)

data class HuaweiActivityRecord(
    val id: String,
    val name: String?,
    val activityType: Int,
    val startTime: Long, // epoch millis
    val endTime: Long,   // epoch millis
    val activeTime: Long?, // millis
    val activityRecordMetadata: HuaweiMetadata?,
    val statistic: HuaweiStatistics?
)

data class HuaweiMetadata(
    val distance: Double?, // meters
    val calories: Double?  // kcal
)

data class HuaweiStatistics(
    val heartRate: HuaweiHeartRateStat?
)

data class HuaweiHeartRateStat(
    val avg: Double?,
    val max: Double?
)

// Strava Upload Response Model
data class StravaUploadResponse(
    val id: Long,
    val id_str: String?,
    val external_id: String?,
    val status: String,
    val error: String?
)

// Huawei OAuth REST Interface
interface HuaweiOAuthApi {
    @FormUrlEncoded
    @POST("oauth2/v3/token")
    suspend fun getAccessToken(
        @Field("grant_type") grantType: String,
        @Field("code") code: String,
        @Field("client_id") clientId: String,
        @Field("client_secret") clientSecret: String,
        @Field("redirect_uri") redirectUri: String
    ): HuaweiTokenResponse

    @FormUrlEncoded
    @POST("oauth2/v3/token")
    suspend fun refreshAccessToken(
        @Field("grant_type") grantType: String,
        @Field("refresh_token") refreshToken: String,
        @Field("client_id") clientId: String,
        @Field("client_secret") clientSecret: String
    ): HuaweiTokenResponse
}

// Huawei Health Kit REST API (Base URL configured dynamically)
interface HuaweiHealthApi {
    @GET("healthkit/v2/activityRecords")
    suspend fun getActivityRecords(
        @Header("Authorization") bearerToken: String,
        @Header("x-app-id") appId: String,
        @Query("startTime") startTime: Long,
        @Query("endTime") endTime: Long
    ): Response<HuaweiActivityRecordListResponse>
}

// Strava REST API
interface StravaApi {
    @FormUrlEncoded
    @POST("api/v3/oauth/token")
    suspend fun exchangeToken(
        @Field("client_id") clientId: String,
        @Field("client_secret") clientSecret: String,
        @Field("code") code: String,
        @Field("grant_type") grantType: String = "authorization_code"
    ): StravaTokenResponse

    @FormUrlEncoded
    @POST("api/v3/oauth/token")
    suspend fun refreshToken(
        @Field("client_id") clientId: String,
        @Field("client_secret") clientSecret: String,
        @Field("refresh_token") refreshToken: String,
        @Field("grant_type") grantType: String = "refresh_token"
    ): StravaTokenResponse

    @Multipart
    @POST("api/v3/uploads")
    suspend fun uploadActivity(
        @Header("Authorization") bearerToken: String,
        @Part file: MultipartBody.Part,
        @Part("data_type") dataType: RequestBody,
        @Part("sport_type") sportType: RequestBody?,
        @Part("name") name: RequestBody?,
        @Part("description") description: RequestBody?,
        @Part("private") private: RequestBody? // "1" for private
    ): Response<StravaUploadResponse>

    @GET("api/v3/uploads/{uploadId}")
    suspend fun checkUploadStatus(
        @Header("Authorization") bearerToken: String,
        @Path("uploadId") uploadId: Long
    ): Response<StravaUploadResponse>
}
