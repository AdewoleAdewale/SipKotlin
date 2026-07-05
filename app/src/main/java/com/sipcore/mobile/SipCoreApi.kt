package com.sipcore.mobile

import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.Query

interface SipCoreApi {

    @GET("api/extensions")
    suspend fun getExtensions(): List<ExtensionDto>

    @POST("api/chat/save")
    suspend fun saveChatMessage(
        @Body request: SaveChatMessageRequest
    )

    @GET("api/chat/conversation")
    suspend fun getConversation(
        @Query("userA") userA: String,
        @Query("userB") userB: String
    ): List<RemoteChatMessage>

    @POST("api/chat/delete")
    suspend fun deleteMessage(
        @Body request: MessageActionRequest
    )

    @POST("api/chat/reaction")
    suspend fun reactToMessage(
        @Body request: ReactionRequest
    )
}
