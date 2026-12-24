package com.kicklite.data.remote

import com.kicklite.data.dto.ChannelDetailsDto
import com.kicklite.data.dto.ChannelVideoDto
import retrofit2.Response
import retrofit2.http.GET
import retrofit2.http.Path
import retrofit2.http.Query

interface KickChannelApi {
    
    @GET("v2/channels/{username}")
    suspend fun getChannelDetails(
        @Path("username") username: String
    ): Response<ChannelDetailsDto>
    
    @GET("v2/channels/{username}/videos")
    suspend fun getChannelVideos(
        @Path("username") username: String
    ): Response<List<ChannelVideoDto>>
    
    @GET("v2/channels/{username}/clips")
    suspend fun getChannelClips(
        @Path("username") username: String,
        @Query("sort") sort: String = "view", // view | date
        @Query("time") time: String = "week", // day | week | month | all
        @Query("cursor") cursor: String? = null
    ): Response<com.kicklite.data.dto.ClipsResponseDto>
    
    /** Channel + global emote sets; shape: [{id, slug, emotes:[{id, name, subscribers_only}]}]. */
    @GET("v2/emotes/{slug}")
    suspend fun getEmotes(
        @Path("slug") slug: String
    ): Response<com.google.gson.JsonArray>

    @GET("v2/channels/{slug}/leaderboards")
    suspend fun getLeaderboards(@Path("slug") slug: String): Response<com.google.gson.JsonObject>

    @GET("v2/channels/{slug}/chatroom")
    suspend fun getChatroom(@Path("slug") slug: String): Response<com.google.gson.JsonObject>

    @GET("v2/channels/{slug}/chatroom/rules")
    suspend fun getChatroomRules(@Path("slug") slug: String): Response<com.google.gson.JsonObject>

    @GET("v2/channels/{slug}/users/{username}")
    suspend fun getChannelUser(
        @Path("slug") slug: String,
        @Path("username") username: String
    ): Response<com.google.gson.JsonObject>

    @GET("v2/channels/{slug}/links")
    suspend fun getLinks(@Path("slug") slug: String): Response<com.google.gson.JsonElement>

    companion object {
        const val BASE_URL = "https://kick.com/api/"
    }
}
