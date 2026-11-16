package com.deliriousvoid.openvkmatcha.data.parser

import com.deliriousvoid.openvkmatcha.OpenVKMatchaApp
import com.deliriousvoid.openvkmatcha.R
import com.deliriousvoid.openvkmatcha.data.model.*
import com.deliriousvoid.openvkmatcha.util.MLog
import com.deliriousvoid.openvkmatcha.util.StringUtils
import org.json.JSONArray
import org.json.JSONException
import org.json.JSONObject

object JsonParsers {

    private fun resolveUrl(url: String?): String? {
        if (url.isNullOrBlank()) return null
        if (url.startsWith("http://") || url.startsWith("https://")) return url
        if (url.startsWith("//")) return "https:$url"
        
        var baseUrl = try {
            com.deliriousvoid.openvkmatcha.OpenVKMatchaApp.instance.api.baseUrl.removeSuffix("/")
        } catch (e: Exception) {
            ""
        }
        
        if (baseUrl.isBlank()) return url

        // OpenVK specific: if we are using api. subdomain for API, 
        // images might be on the root domain.
        if (url.startsWith("/") && baseUrl.contains("://api.")) {
            baseUrl = baseUrl.replace("://api.", "://")
        }

        return if (url.startsWith("/")) {
            "$baseUrl$url"
        } else {
            "$baseUrl/$url"
        }
    }

    private fun JSONObject.optStringClean(key: String): String? {
        if (isNull(key)) return null
        val value = optString(key)
        val clean = value.takeIf { it.isNotBlank() && it.lowercase() != "null" } ?: return null
        
        return try {
            val htmlCompatible = clean.replace("\r\n", "<br>").replace("\n", "<br>")
            android.text.Html.fromHtml(htmlCompatible, android.text.Html.FROM_HTML_MODE_LEGACY).toString().trim()
        } catch (_: Throwable) {
            clean
        }
    }

    private fun JSONObject.optUrl(key: String): String? {
        if (isNull(key)) return null
        val value = optString(key)
        val clean = value.takeIf { it.isNotBlank() && it.lowercase() != "null" } ?: return null
        return resolveUrl(clean)
    }

    private fun JSONObject.optBool(key: String, defaultValue: Boolean): Boolean {
        if (isNull(key)) return defaultValue
        val v = opt(key)
        return when (v) {
            is Boolean -> v
            is Int -> v == 1
            is Long -> v == 1L
            is String -> v == "1" || v.lowercase() == "true"
            else -> defaultValue
        }
    }

    private fun getString(id: Int): String {
        return runCatching { OpenVKMatchaApp.instance.languageManager.getStringOrDefault(id) }.getOrDefault("String_$id")
    }

    private fun getString(id: Int, vararg args: Any): String {
        return runCatching { OpenVKMatchaApp.instance.languageManager.getStringOrDefault(id, *args) }.getOrDefault("String_$id")
    }

    fun parseUser(json: JSONObject): UserProfile {
        val counters = json.optJSONObject("counters")
        val cropPhoto = json.optJSONObject("crop_photo")
        val photoFromCrop = cropPhoto?.optJSONObject("photo")?.optJSONArray("sizes")?.let { largestPhotoUrl(it) }
        val rawJsonStr = try { json.toString(2) } catch (_: Exception) { json.toString() }

        return UserProfile(
            id = json.optInt("id"),
            firstName = json.optStringClean("first_name") ?: "",
            lastName = json.optStringClean("last_name") ?: "",
            screenName = json.optStringClean("screen_name") ?: "",
            photo50 = json.optUrl("photo_50") ?: "",
            photo200 = json.optUrl("photo_200") ?: json.optUrl("photo_50") ?: "",
            photoMaxOrig = json.optUrl("photo_max") 
                ?: json.optUrl("photo_max_orig") 
                ?: json.optUrl("photo_400_orig") 
                ?: json.optUrl("photo_400")
                ?: photoFromCrop
                ?: json.optUrl("photo_200_orig")
                ?: json.optUrl("photo_200"),
            status = json.optStringClean("status") ?: "",
            online = json.optBool("online", false),
            verified = json.optBool("verified", false),
            friendsCount = counters?.optInt("friends", 0) ?: 0,
            followersCount = counters?.optInt("followers", 0) ?: 0,
            photosCount = counters?.optInt("photos", 0) ?: 0,
            audiosCount = counters?.optInt("audios", 0) ?: 0,
            groupsCount = counters?.optInt("groups", 0) ?: 0,
            giftsCount = counters?.optInt("gifts", 0) ?: 0,
            about = json.optStringClean("about") ?: "",
            isGroup = false,
            friendStatus = json.optInt("friend_status", -1).takeIf { it != -1 },
            blacklistedByMe = json.optBool("blacklisted_by_me", false),
            isIgnored = json.optBool("is_ignored", false),
            canPost = json.optBool("can_post", true),
            isClosed = json.optBool("is_closed", false) || json.optInt("is_closed", 0) != 0,
            canAccessClosed = json.optBool("can_access_closed", !(json.optBool("is_closed", false) || json.optInt("is_closed", 0) != 0)),

            // Extended
            bdate = json.optStringClean("bdate"),
            city = json.optJSONObject("city")?.optStringClean("title"),
            country = json.optJSONObject("country")?.optStringClean("title"),
            homeTown = json.optStringClean("home_town"),
            sex = json.optInt("sex").takeIf { it != 0 },
            relation = json.optInt("relation").takeIf { it != 0 },
            site = json.optStringClean("site"),
            mobilePhone = json.optStringClean("mobile_phone"),
            homePhone = json.optStringClean("home_phone"),
            skype = json.optStringClean("skype"),
            facebook = json.optStringClean("facebook"),
            twitter = json.optStringClean("twitter"),
            instagram = json.optStringClean("instagram"),
            universityName = json.optStringClean("university_name"),
            facultyName = json.optStringClean("faculty_name"),
            graduation = json.optInt("graduation").takeIf { it > 0 },
            activities = json.optStringClean("activities"),
            interests = json.optStringClean("interests"),
            music = json.optStringClean("music"),
            movies = json.optStringClean("movies"),
            tv = json.optStringClean("tv"),
            books = json.optStringClean("books"),
            games = json.optStringClean("games"),
            quotes = json.optStringClean("quotes"),
            telegram = json.optStringClean("telegram"),
            nickname = json.optStringClean("nickname"),
            lastSeen = json.optJSONObject("last_seen")?.let { parseLastSeen(it) },
            mobileOnline = json.optBool("online_mobile", false),
            rawJson = rawJsonStr
        )
    }

    private fun parseLastSeen(json: JSONObject): LastSeen {
        return LastSeen(
            platform = json.optInt("platform"),
            time = json.optLong("time")
        )
    }

    fun parseGroup(json: JSONObject): UserProfile {
        val counters = json.optJSONObject("counters") ?: json.optJSONObject("correct_counters")
        val rawJsonStr = try { json.toString(2) } catch (_: Exception) { json.toString() }
        
        val photos = counters?.optInt("photos") ?: json.optInt("photos_count") ?: 0
        val albums = counters?.optInt("albums") ?: json.optInt("albums_count") ?: 0
        val audios = counters?.optInt("audios") ?: json.optInt("audios_count") ?: 0
        val topics = counters?.optInt("topics") ?: json.optInt("topics_count") ?: 0
        val videos = counters?.optInt("videos") ?: json.optInt("videos_count") ?: 0
        val docs = counters?.optInt("docs") ?: json.optInt("docs_count") ?: 0

        val isClosedGroup = json.optBool("is_closed", false) || json.optInt("is_closed", 0) != 0
        val isMemberGroup = json.optBool("is_member", false)
        val isAdminGroup = json.optBool("is_admin", false)
        val canAccessClosedGroup = !isClosedGroup || isMemberGroup || isAdminGroup

        return UserProfile(
            id = -json.optInt("id").let { if (it > 0) it else -it }, // Force negative
            firstName = json.optStringClean("name") ?: "",
            lastName = "",
            screenName = json.optStringClean("screen_name") ?: "",
            photo50 = json.optUrl("photo_50") ?: "",
            photo200 = json.optUrl("photo_200") ?: json.optUrl("photo_50") ?: "",
            photoMaxOrig = json.optUrl("photo_max") 
                ?: json.optUrl("photo_400") 
                ?: json.optUrl("photo_max_orig")
                ?: json.optUrl("photo_400_orig")
                ?: json.optUrl("photo_200"),
            status = json.optStringClean("status") ?: "",
            online = false,
            verified = json.optBool("verified", false),
            friendsCount = 0,
            followersCount = json.optInt("members_count", 0),
            photosCount = if (photos > 0) photos else albums,
            audiosCount = audios,
            topicsCount = topics,
            about = json.optStringClean("description") ?: "",
            isGroup = true,
            isMember = isMemberGroup,
            isAdmin = isAdminGroup,
            adminLevel = json.optInt("admin_level", 0),
            isIgnored = json.optBool("is_ignored", false),
            canPost = json.optBool("can_post", false),
            isClosed = isClosedGroup,
            canAccessClosed = canAccessClosedGroup,
            site = json.optStringClean("site"),
            groupType = json.optString("type"),
            rawJson = rawJsonStr
        )
    }

    fun getResponseItems(response: JSONObject): JSONArray {
        val resp = response.opt("response") ?: response
        return when (resp) {
            is JSONArray -> resp
            is JSONObject -> resp.optJSONArray("items") ?: JSONArray()
            else -> JSONArray()
        }
    }

    fun getResponseObject(response: JSONObject): JSONObject {
        return response.optJSONObject("response") ?: response
    }

    fun parseUsers(response: JSONObject): List<UserProfile> {
        val array = getResponseItems(response)
        return (0 until array.length()).map { parseUser(array.getJSONObject(it)) }
    }

    fun parseLikers(response: JSONObject): Pair<List<UserProfile>, Int> {
        val responseObj = getResponseObject(response)
        val count = responseObj.optInt("count", 0)
        val itemsArray = responseObj.optJSONArray("items") ?: JSONArray()

        val profilesMap = mutableMapOf<Int, UserProfile>()
        responseObj.optJSONArray("profiles")?.let { profilesArray ->
            for (i in 0 until profilesArray.length()) {
                val user = parseUser(profilesArray.getJSONObject(i))
                profilesMap[user.id] = user
            }
        }
        responseObj.optJSONArray("groups")?.let { groupsArray ->
            for (i in 0 until groupsArray.length()) {
                val group = parseGroup(groupsArray.getJSONObject(i))
                profilesMap[group.id] = group
            }
        }

        val result = mutableListOf<UserProfile>()
        for (i in 0 until itemsArray.length()) {
            val item = itemsArray.opt(i)
            when (item) {
                is JSONObject -> {
                    if (item.has("first_name") || item.has("last_name")) {
                        result.add(parseUser(item))
                    } else if (item.has("name") || item.optInt("id") < 0) {
                        result.add(parseGroup(item))
                    } else {
                        val id = item.optInt("id")
                        profilesMap[id]?.let { result.add(it) } ?: result.add(parseUser(item))
                    }
                }
                is Int -> {
                    profilesMap[item]?.let { result.add(it) }
                }
                is Long -> {
                    profilesMap[item.toInt()]?.let { result.add(it) }
                }
            }
        }

        if (result.isEmpty() && profilesMap.isNotEmpty()) {
            result.addAll(profilesMap.values)
        }

        return Pair(result, if (count > 0) count else result.size)
    }

    fun parseCurrentUser(response: JSONObject): UserProfile {
        val array = getResponseItems(response)
        if (array.length() == 0) throw JSONException("Empty response array")
        return parseUser(array.getJSONObject(0))
    }

    fun parseNewsfeed(response: JSONObject): com.deliriousvoid.openvkmatcha.data.model.NewsfeedResponse {
        val responseObj = getResponseObject(response)
        val items = responseObj.optJSONArray("items") ?: JSONArray()
        val profiles = responseObj.optJSONArray("profiles") ?: JSONArray()
        val groups = responseObj.optJSONArray("groups") ?: JSONArray()
        val nextFrom = responseObj.optString("next_from").takeIf { it.isNotBlank() }
        
        return com.deliriousvoid.openvkmatcha.data.model.NewsfeedResponse(
            posts = parsePosts(items, profiles, groups, 0),
            nextFrom = nextFrom
        )
    }

    fun parseWall(response: JSONObject): List<Post> {
        val responseObj = getResponseObject(response)
        val items = responseObj.optJSONArray("items") ?: JSONArray()
        val profiles = responseObj.optJSONArray("profiles") ?: JSONArray()
        val groups = responseObj.optJSONArray("groups") ?: JSONArray()
        return parsePosts(items, profiles, groups, 0)
    }

    private fun parsePosts(items: JSONArray, profiles: JSONArray, groups: JSONArray, depth: Int): List<Post> {
        val profileMap = parseProfileMap(profiles)
        val groupMap = parseGroupMap(groups)
        val posts = mutableListOf<Post>()

        for (i in 0 until items.length()) {
            val item = items.getJSONObject(i)
            val postData = if (item.optString("type") == "post" && item.has("post")) {
                item.getJSONObject("post")
            } else {
                item
            }

            val fromId = postData.optInt("from_id", postData.optInt("owner_id"))
            val author = resolveAuthor(fromId, profileMap, groupMap)

            val likes = postData.optJSONObject("likes")
            val comments = postData.optJSONObject("comments")
            val reposts = postData.optJSONObject("reposts")
            val views = postData.optJSONObject("views")
            val viewsCount = views?.optInt("count", 0) ?: postData.optInt("views", 0)
            val attachmentsArray = postData.optJSONArray("attachments")
            val copyHistoryArray = postData.optJSONArray("copy_history")
            
            val attachments = parseAttachments(attachmentsArray)

            val geo = postData.optJSONObject("geo")?.let { parseGeo(it) }

            val copyHistory = if (copyHistoryArray != null && copyHistoryArray.length() > 0 && depth < 5) {
                parsePosts(copyHistoryArray, profiles, groups, depth + 1)
            } else null

            val postSource = postData.optJSONObject("post_source")
            val platform = postSource?.optString("platform")?.takeIf { it.isNotBlank() }
                ?: postSource?.optString("type")?.takeIf { it.isNotBlank() }
            val sourceName = postSource?.optString("name")?.takeIf { it.isNotBlank() }
                ?: postSource?.optString("data")?.takeIf { it.isNotBlank() }

            val copyright = postData.optJSONObject("copyright")
            val copyrightLink = copyright?.optString("link")?.takeIf { it.isNotBlank() }
            val copyrightName = copyright?.optString("name")?.takeIf { it.isNotBlank() }

            posts.add(
                Post(
                    id = postData.optInt("id"),
                    ownerId = postData.optInt("owner_id"),
                    authorId = fromId,
                    authorName = author.name,
                    authorAvatar = author.avatar,
                    authorOnline = author.online,
                    authorMobileOnline = author.mobileOnline,
                    authorVerified = author.verified,
                    text = postData.optStringClean("text") ?: "",
                    date = postData.optLong("date"),
                    likeCount = likes?.optInt("count", 0) ?: 0,
                    commentCount = comments?.optInt("count", 0) ?: 0,
                    repostCount = reposts?.optInt("count", 0) ?: 0,
                    viewsCount = viewsCount,
                    isLiked = likes?.optBool("user_likes", false) ?: false,
                    isPinned = postData.optBool("is_pinned", false),
                    isNsfw = postData.optBool("explicit", false) || 
                             postData.optBool("is_explicit", false),
                    imageUrls = attachments.imageUrls,
                    videos = attachments.videos,
                    audios = attachments.audios,
                    documents = attachments.documents,
                    copyHistory = copyHistory,
                    platform = platform,
                    sourceName = sourceName,
                    copyrightName = copyrightName,
                    copyrightLink = copyrightLink,
                    poll = attachments.poll,
                    geo = geo,
                    canEdit = postData.optBool("can_edit", false),
                    canDelete = postData.optBool("can_delete", false),
                    canPin = postData.optBool("can_pin", false),
                    isArchived = postData.optBool("is_archived", false) || postData.optBool("archived", false),
                    canArchive = postData.optBool("can_archive", false),
                    rawJson = try { postData.toString(2) } catch (e: Exception) { postData.toString() }
                )
            )
        }
        return posts
    }

    fun parseConversations(response: JSONObject): List<Conversation> {
        val responseObj = getResponseObject(response)
        val items = responseObj.optJSONArray("items") ?: JSONArray()
        val profiles = parseProfileMap(responseObj.optJSONArray("profiles") ?: JSONArray())
        val groups = parseGroupMap(responseObj.optJSONArray("groups") ?: JSONArray())

        return (0 until items.length()).mapNotNull { index ->
            try {
                val item = items.getJSONObject(index)
                val conversation = item.optJSONObject("conversation") ?: item
                val lastMessageObj = item.optJSONObject("last_message") ?: conversation.optJSONObject("last_message")
                val peerObj = conversation.getJSONObject("peer")
                val peerId = peerObj.optInt("id")
                
                val peer = parsePeer(peerId, profiles, groups, conversation.optJSONObject("chat_settings"))
                
                val chatSettings = conversation.optJSONObject("chat_settings")?.let { cs ->
                    val photoObj = cs.optJSONObject("photo")
                    val photoUrl = largestPhotoUrl(photoObj?.optJSONArray("sizes"))
                        ?: photoObj?.optUrl("photo_200")
                        ?: photoObj?.optUrl("photo_100")
                        ?: photoObj?.optUrl("photo_50")
                        ?: cs.optUrl("photo_200")
                        ?: cs.optUrl("photo_100")
                        ?: cs.optUrl("photo_50")

                    ChatSettings(
                        title = cs.optStringClean("title") ?: peer.title,
                        membersCount = cs.optInt("members_count"),
                        adminId = cs.optInt("admin_id"),
                        photo = photoUrl,
                        pinnedMessage = cs.optJSONObject("pinned_message")?.let { parseMessageItem(it, peerId) },
                        state = cs.optString("state")
                    )
                }

                val (lastMessagePrefix, lastMessagePreview) = parseConversationLastMessagePreview(
                    lastMessageObj,
                    isChat = peer.type == PeerType.CHAT,
                    profiles = profiles,
                    groups = groups
                )
                val (lastMessageMediaUrl, lastMessageMediaType) = parseConversationLastMessageMedia(lastMessageObj) ?: Pair(null, null)

                val isLastMsgOut = lastMessageObj?.optInt("out", 0) == 1 || lastMessageObj?.optBool("out", false) == true

                Conversation(
                    peer = peer,
                    lastMessage = lastMessagePreview,
                    lastMessageDate = lastMessageObj?.optLong("date", 0) ?: 0,
                    unreadCount = conversation.optInt("unread_count", 0),
                    lastMessageId = conversation.optInt("last_message_id"),
                    inRead = conversation.optInt("in_read"),
                    outRead = conversation.optInt("out_read"),
                    chatSettings = chatSettings,
                    isImportant = conversation.optBool("important", false),
                    isAnswered = conversation.optBool("answered", false),
                    isMuted = parseIsMuted(item, conversation),
                    isLastMessageOutgoing = isLastMsgOut,
                    lastMessageMediaUrl = lastMessageMediaUrl,
                    lastMessageMediaType = lastMessageMediaType,
                    lastMessagePrefix = lastMessagePrefix
                )
            } catch (e: Exception) {
                null
            }
        }
    }

    private fun parseConversationLastMessageMedia(msgObj: JSONObject?): Pair<String, String>? {
        if (msgObj == null) return null

        val directSticker = msgObj.optJSONObject("sticker")
        if (directSticker != null) {
            val url = largestPhotoUrl(directSticker.optJSONArray("images") ?: directSticker.optJSONArray("images_with_background"))
                ?: directSticker.optUrl("photo_256")
                ?: directSticker.optUrl("photo_128")
                ?: directSticker.optUrl("photo_512")
                ?: directSticker.optUrl("photo_64")
                ?: directSticker.optUrl("url")
            if (!url.isNullOrBlank()) {
                return Pair(url, "sticker")
            }
        }

        val attachments = msgObj.optJSONArray("attachments")
        if (attachments != null && attachments.length() > 0) {
            for (i in 0 until attachments.length()) {
                val att = attachments.optJSONObject(i) ?: continue
                val type = att.optString("type").lowercase()

                when (type) {
                    "sticker" -> {
                        val sticker = att.optJSONObject("sticker") ?: att
                        val url = largestPhotoUrl(sticker.optJSONArray("images") ?: sticker.optJSONArray("images_with_background"))
                            ?: sticker.optUrl("photo_256")
                            ?: sticker.optUrl("photo_128")
                            ?: sticker.optUrl("photo_512")
                            ?: sticker.optUrl("photo_64")
                            ?: sticker.optUrl("url")
                        if (!url.isNullOrBlank()) {
                            return Pair(url, "sticker")
                        }
                    }
                    "photo" -> {
                        val photo = att.optJSONObject("photo") ?: att
                        val url = largestPhotoUrl(photo.optJSONArray("sizes"))
                            ?: photo.optUrl("photo_604")
                            ?: photo.optUrl("photo_130")
                            ?: photo.optUrl("photo_75")
                        if (!url.isNullOrBlank()) {
                            return Pair(url, "photo")
                        }
                    }
                    "video" -> {
                        val video = att.optJSONObject("video") ?: att
                        val url = largestPhotoUrl(video.optJSONArray("image") ?: video.optJSONArray("sizes"))
                            ?: video.optUrl("photo_300")
                            ?: video.optUrl("photo_800")
                            ?: video.optUrl("photo_130")
                        if (!url.isNullOrBlank()) {
                            return Pair(url, "video")
                        }
                    }
                    "doc", "document", "graffiti" -> {
                        val doc = att.optJSONObject("doc") ?: att.optJSONObject("document") ?: att
                        val previewPhoto = doc.optJSONObject("preview")?.optJSONObject("photo")
                        val url = largestPhotoUrl(previewPhoto?.optJSONArray("sizes"))
                            ?: if (type == "graffiti" || doc.optString("ext").lowercase() in listOf("png", "jpg", "jpeg", "gif", "webp")) doc.optUrl("url") else null
                        if (!url.isNullOrBlank()) {
                            return Pair(url, "photo")
                        }
                    }
                    "gift" -> {
                        val gift = att.optJSONObject("gift") ?: att
                        val url = gift.optUrl("thumb_256")
                            ?: gift.optUrl("thumb_192")
                            ?: gift.optUrl("thumb_96")
                            ?: gift.optUrl("thumb_48")
                            ?: gift.optUrl("thumb")
                            ?: gift.optUrl("photo_256")
                            ?: gift.optUrl("photo")
                            ?: gift.optUrl("image")
                        if (!url.isNullOrBlank()) {
                            return Pair(url, "gift")
                        }
                    }
                }
            }
        }

        val fwdArray = msgObj.optJSONArray("fwd_messages")
        if (fwdArray != null && fwdArray.length() > 0) {
            val fwdMedia = parseConversationLastMessageMedia(fwdArray.optJSONObject(0))
            if (fwdMedia != null) return fwdMedia
        }

        val replyObj = msgObj.optJSONObject("reply_message")
        if (replyObj != null) {
            val replyMedia = parseConversationLastMessageMedia(replyObj)
            if (replyMedia != null) return replyMedia
        }

        return null
    }

    private fun parseIsMuted(item: JSONObject, conversation: JSONObject): Boolean {
        val pushSettings = conversation.optJSONObject("push_settings")
            ?: item.optJSONObject("push_settings")
            ?: conversation.optJSONObject("chat_settings")?.optJSONObject("push_settings")

        if (pushSettings != null) {
            val soundObj = pushSettings.opt("sound")
            val isSoundDisabled = when (soundObj) {
                is Boolean -> !soundObj
                is Number -> soundObj.toInt() == 0
                is String -> soundObj == "0" || soundObj.lowercase() == "false"
                else -> false
            }
            if (isSoundDisabled) return true

            if (pushSettings.optBool("disabled_forever", false)) return true

            val disabledUntilObj = pushSettings.opt("disabled_until")
            val disabledUntil = when (disabledUntilObj) {
                is Number -> disabledUntilObj.toLong()
                is String -> disabledUntilObj.toLongOrNull() ?: 0L
                is Boolean -> if (disabledUntilObj) -1L else 0L
                else -> 0L
            }

            val nowSec = System.currentTimeMillis() / 1000
            if (disabledUntil == -1L || disabledUntil > nowSec) {
                return true
            }

            val settings = pushSettings.optInt("settings", 0)
            if (settings != 0 && (settings and 1) != 0) {
                return true
            }
        }

        val directSound = conversation.opt("sound") ?: item.opt("sound")
        if (directSound is Number && directSound.toInt() == 0) return true
        if (directSound is Boolean && !directSound) return true

        val directDisabledUntil = conversation.optLong("disabled_until", 0)
        if (directDisabledUntil == -1L || directDisabledUntil > (System.currentTimeMillis() / 1000)) return true

        return false
    }

    private fun parseConversationLastMessagePreview(
        msgObj: JSONObject?,
        isChat: Boolean,
        profiles: Map<Int, AuthorInfo>,
        groups: Map<Int, AuthorInfo>
    ): Pair<String?, String> {
        if (msgObj == null) return Pair(null, "")
        val rawText = msgObj.optStringClean("text")
            ?.takeIf { it.isNotBlank() }
            ?: msgObj.optStringClean("body")
            ?.takeIf { it.isNotBlank() }

        val contentPreview = when {
            msgObj.has("action") && (
                msgObj.optJSONObject("action")?.optString("type")?.let {
                    it.contains("money", ignoreCase = true) || it.contains("transfer", ignoreCase = true) || it.contains("vote", ignoreCase = true) || it.contains("point", ignoreCase = true)
                } == true ||
                msgObj.optString("action").let {
                    it.contains("money", ignoreCase = true) || it.contains("transfer", ignoreCase = true) || it.contains("vote", ignoreCase = true) || it.contains("point", ignoreCase = true)
                } ||
                msgObj.optStringClean("action_text")?.let {
                    it.contains("голос", ignoreCase = true) || it.contains("перевод", ignoreCase = true)
                } == true
            ) -> {
                msgObj.optStringClean("action_text")
                    ?: msgObj.optJSONObject("action")?.optStringClean("text")
                    ?: msgObj.optJSONObject("action")?.optStringClean("message")
                    ?: rawText
                    ?: "[Перевод голосов]"
            }
            !rawText.isNullOrBlank() -> rawText
            msgObj.optJSONArray("fwd_messages")?.let { it.length() > 0 } == true -> "[Пересланное сообщение]"
            msgObj.has("action") -> {
                val action = msgObj.optJSONObject("action")
                val actionType = action?.optString("type")
                when (actionType) {
                    "chat_photo_update" -> "[Обновлено фото беседы]"
                    "chat_photo_remove" -> "[Удалено фото беседы]"
                    "chat_title_update" -> "[Изменено название беседы]"
                    "chat_invite_user" -> "[Приглашен участник]"
                    "chat_kick_user" -> "[Исключен участник]"
                    "chat_pin_message" -> "[Закреплено сообщение]"
                    "chat_unpin_message" -> "[Откреплено сообщение]"
                    else -> "[Системное сообщение]"
                }
            }
            else -> {
                val attachments = msgObj.optJSONArray("attachments")
                if (attachments != null && attachments.length() > 0) {
                    val types = mutableListOf<String>()
                    for (i in 0 until attachments.length()) {
                        val att = attachments.optJSONObject(i)
                        val type = att?.optString("type")?.lowercase()
                        val label = when (type) {
                            "photo" -> "Фотография"
                            "video" -> "Видео"
                            "audio", "audio_message", "voice" -> {
                                val audioData = att?.optJSONObject("audio") ?: att?.optJSONObject("audio_message") ?: att?.optJSONObject("voice")
                                val artist = audioData?.optStringClean("artist") ?: ""
                                val title = audioData?.optStringClean("title") ?: ""
                                when {
                                    artist.isNotBlank() && title.isNotBlank() -> "[♫ $artist - $title]"
                                    title.isNotBlank() -> "[♫ $title]"
                                    artist.isNotBlank() -> "[♫ $artist]"
                                    else -> "[♫ Аудиозапись]"
                                }
                            }
                            "doc", "document" -> "[Документ]"
                            "wall" -> "[Запись]"
                            "poll" -> "[Опрос]"
                            "sticker" -> "Стикер"
                            "gift" -> "[Подарок]"
                            "money_transfer", "money_transfer_accepted", "votes_transfer" -> "[Перевод голосов]"
                            "link" -> "[Ссылка]"
                            else -> "[Вложение]"
                        }
                        types.add(label)
                    }
                    types.joinToString(" ").ifBlank { com.deliriousvoid.openvkmatcha.Constants.UNSUPPORTED_MESSAGE_TEXT }
                } else {
                    com.deliriousvoid.openvkmatcha.Constants.UNSUPPORTED_MESSAGE_TEXT
                }
            }
        }

        val finalContentPreview = if (contentPreview.isBlank()) com.deliriousvoid.openvkmatcha.Constants.UNSUPPORTED_MESSAGE_TEXT else contentPreview

        val isOut = msgObj.optInt("out", 0) == 1
        val fromId = msgObj.optInt("from_id", 0)

        val prefix = when {
            isOut -> "Вы: "
            isChat && fromId != 0 -> {
                val author = profiles[fromId] ?: groups[fromId] ?: profiles[kotlin.math.abs(fromId)] ?: groups[kotlin.math.abs(fromId)]
                val authorFirstName = author?.name?.split(" ")?.firstOrNull()
                if (!authorFirstName.isNullOrBlank()) "$authorFirstName: " else null
            }
            else -> null
        }

        val fullText = if (prefix != null) "$prefix$finalContentPreview" else finalContentPreview
        return Pair(prefix, fullText)
    }

    private fun extractChatPhotoUrl(cs: JSONObject?): String {
        if (cs == null) return ""
        val photoObj = cs.optJSONObject("photo")
        if (photoObj != null) {
            largestPhotoUrl(photoObj.optJSONArray("sizes"))?.let { if (it.isNotBlank()) return it }
            photoObj.optUrl("photo_200")?.let { if (it.isNotBlank()) return it }
            photoObj.optUrl("photo_100")?.let { if (it.isNotBlank()) return it }
            photoObj.optUrl("photo_50")?.let { if (it.isNotBlank()) return it }
            photoObj.optUrl("photo_max")?.let { if (it.isNotBlank()) return it }
        }
        if (cs.has("photo")) {
            val p = cs.opt("photo")
            if (p is String && p.isNotBlank() && p != "null") return p
        }
        cs.optUrl("photo_200")?.let { if (it.isNotBlank()) return it }
        cs.optUrl("photo_100")?.let { if (it.isNotBlank()) return it }
        cs.optUrl("photo_50")?.let { if (it.isNotBlank()) return it }
        cs.optUrl("photo_max")?.let { if (it.isNotBlank()) return it }
        return ""
    }

    private fun extractChatMembersCount(cs: JSONObject?): Int {
        if (cs == null) return 0
        return cs.optInt("members_count", 0)
            .takeIf { it > 0 }
            ?: cs.optInt("membersCount", 0)
            .takeIf { it > 0 }
            ?: cs.optInt("count", 0)
            .takeIf { it > 0 }
            ?: cs.optInt("users_count", 0)
    }

    private fun parsePeer(
        id: Int, 
        profiles: Map<Int, AuthorInfo>, 
        groups: Map<Int, AuthorInfo>,
        chatSettings: JSONObject? = null
    ): Peer {
        return when {
            id >= 2000000000 -> {
                val photoUrl = extractChatPhotoUrl(chatSettings)
                val membersCount = extractChatMembersCount(chatSettings)

                Peer(
                    id = id,
                    type = PeerType.CHAT,
                    title = chatSettings?.optStringClean("title") ?: getString(R.string.title_chat),
                    photo = photoUrl,
                    membersCount = if (membersCount > 0) membersCount else null
                )
            }
            id < 0 -> {
                val group = groups[id] ?: groups[kotlin.math.abs(id)] ?: profiles[id] ?: profiles[kotlin.math.abs(id)]
                Peer(
                    id = id,
                    type = PeerType.GROUP,
                    title = group?.name?.takeIf { it.isNotBlank() } ?: "Сообщество ${kotlin.math.abs(id)}",
                    photo = group?.avatar ?: "",
                    verified = group?.verified ?: false
                )
            }
            id == 0 || (com.deliriousvoid.openvkmatcha.OpenVKMatchaApp.instance.accountManager.getCurrentAccount()?.userId?.toIntOrNull()?.let { it > 0 && id == it } == true) -> {
                Peer(
                    id = id,
                    type = PeerType.USER,
                    title = OpenVKMatchaApp.instance.languageManager.getStringOrDefault(R.string.saved_messages, "Сохранённые сообщения"),
                    photo = com.deliriousvoid.openvkmatcha.Constants.SAVED_MESSAGES_AVATAR
                )
            }
            else -> {
                val user = profiles[id] ?: profiles[kotlin.math.abs(id)] ?: groups[id] ?: groups[-id]
                val name = user?.name?.takeIf { it.isNotBlank() } ?: "Пользователь $id"
                Peer(
                    id = id,
                    type = PeerType.USER,
                    title = name,
                    photo = user?.avatar ?: "",
                    online = user?.online ?: false,
                    mobileOnline = user?.mobileOnline ?: false,
                    verified = user?.verified ?: false,
                    lastSeen = user?.lastSeen
                )
            }
        }
    }

    fun parseMessages(response: JSONObject, peerId: Int): ParsedHistory {
        val responseObj = getResponseObject(response)
        val items = responseObj.optJSONArray("items") ?: JSONArray()
        val messages = (0 until items.length()).map { index ->
            parseMessageItem(items.getJSONObject(index), peerId)
        }

        val authors = mutableMapOf<Int, AuthorInfo>()
        responseObj.optJSONArray("profiles")?.let { authors.putAll(parseProfileMap(it)) }
        responseObj.optJSONArray("groups")?.let { authors.putAll(parseGroupMap(it)) }

        return ParsedHistory(messages, authors)
    }

    fun parseSingleMessageItem(msg: JSONObject, peerId: Int): ChatMessage {
        return parseMessageItem(msg, peerId)
    }

    fun parseProfilesAndGroups(response: JSONObject): Map<Int, AuthorInfo> {
        val responseObj = getResponseObject(response)
        val authors = mutableMapOf<Int, AuthorInfo>()
        responseObj.optJSONArray("profiles")?.let { authors.putAll(parseProfileMap(it)) }
        responseObj.optJSONArray("groups")?.let { authors.putAll(parseGroupMap(it)) }
        return authors
    }

    private fun parseMessageItem(msg: JSONObject, peerId: Int): ChatMessage {
        val attachments = mutableListOf<MessageAttachment>()
        msg.optJSONArray("attachments")?.let { array ->
            for (i in 0 until array.length()) {
                parseAttachment(array.getJSONObject(i))?.let { attachments.add(it) }
            }
        }

        val directStickerObj = msg.optJSONObject("sticker")
        val rootStickerId = msg.optInt("sticker_id", 0).takeIf { it > 0 }
            ?: directStickerObj?.optInt("id", directStickerObj.optInt("sticker_id", 0))?.takeIf { it > 0 }

        if (rootStickerId != null && attachments.none { it is MessageAttachment.Sticker }) {
            val productId = directStickerObj?.optInt("product_id") ?: 0
            val images = directStickerObj?.optJSONArray("images") ?: directStickerObj?.optJSONArray("images_with_background")
            val url = largestPhotoUrl(images)
                ?: directStickerObj?.optUrl("photo_512")
                ?: directStickerObj?.optUrl("photo_256")
                ?: directStickerObj?.optUrl("photo_128")
                ?: directStickerObj?.optUrl("photo_64")
                ?: directStickerObj?.optUrl("url")
                ?: ""
            attachments.add(
                MessageAttachment.Sticker(
                    id = rootStickerId,
                    productId = productId,
                    url = url,
                    width = directStickerObj?.optInt("width", 256) ?: 256,
                    height = directStickerObj?.optInt("height", 256) ?: 256
                )
            )
        }

        val actionObj = msg.optJSONObject("action")
        val actionType = actionObj?.optStringClean("type") ?: msg.optStringClean("action")
        val actionTextRaw = actionObj?.optStringClean("text")
            ?: actionObj?.optStringClean("message")
            ?: msg.optStringClean("action_text")
            ?: ""

        val finalAttachments = attachments.toMutableList()
        val hasAction = msg.has("action") || msg.has("action_mid") || !actionType.isNullOrBlank()

        val isMoneyTransferAction = hasAction && (!actionType.isNullOrBlank() && (
            actionType.contains("money", ignoreCase = true) ||
            actionType.contains("transfer", ignoreCase = true) ||
            actionType.contains("vote", ignoreCase = true) ||
            actionType.contains("point", ignoreCase = true)
        ) || (msg.has("action_text") && msg.optStringClean("action_text")?.let {
            it.contains("голос", ignoreCase = true) || it.contains("перевод", ignoreCase = true)
        } == true))

        val isMoneyTransfer = isMoneyTransferAction || finalAttachments.any { it is MessageAttachment.MoneyTransfer }

        fun isSystemHeader(t: String?): Boolean {
            if (t.isNullOrBlank()) return false
            val trim = t.trim()
            return Regex(""".*(?:перев[её]л|переда|отправ)[аил]*\s+вам\s+\d+\s+голос.*""", RegexOption.IGNORE_CASE).matches(trim)
        }

        if (isMoneyTransfer) {
            val existingTransfer = finalAttachments.filterIsInstance<MessageAttachment.MoneyTransfer>().firstOrNull()

            var amount = existingTransfer?.amount ?: 0
            if (amount == 0) {
                amount = actionObj?.optInt("amount")?.takeIf { it > 0 }
                    ?: actionObj?.optInt("votes")?.takeIf { it > 0 }
                    ?: actionObj?.optJSONObject("amount")?.optInt("value")?.takeIf { it > 0 }
                    ?: msg.optInt("amount").takeIf { it > 0 }
                    ?: msg.optInt("votes").takeIf { it > 0 }
                    ?: 0
            }
            if (amount == 0) {
                val textToScan = "$actionTextRaw ${msg.optStringClean("text") ?: ""}"
                val matchWithGolos = Regex("""(\d+)\s*(?:голос|голосов|голоса)""", RegexOption.IGNORE_CASE).find(textToScan)
                if (matchWithGolos != null) {
                    amount = matchWithGolos.groupValues[1].toIntOrNull() ?: 0
                } else {
                    val matchAnyDigit = Regex("""(\d+)""").find(textToScan)
                    if (matchAnyDigit != null) {
                        amount = matchAnyDigit.groupValues[1].toIntOrNull() ?: 0
                    }
                }
            }

            var note: String? = existingTransfer?.message
            if (isSystemHeader(note)) note = null

            if (note.isNullOrBlank()) {
                val candidate1 = actionObj?.optStringClean("message")
                val candidate2 = actionObj?.optStringClean("comment")
                val candidate3 = msg.optStringClean("text")
                val candidate4 = actionObj?.optStringClean("text")

                note = when {
                    !candidate1.isNullOrBlank() && !isSystemHeader(candidate1) -> candidate1
                    !candidate2.isNullOrBlank() && !isSystemHeader(candidate2) -> candidate2
                    !candidate3.isNullOrBlank() && !isSystemHeader(candidate3) -> candidate3
                    !candidate4.isNullOrBlank() && !isSystemHeader(candidate4) -> candidate4
                    else -> null
                }
            }

            val amountText = existingTransfer?.amountText
                ?: if (amount > 0) "$amount ${StringUtils.getGolosString(amount)}" else null

            finalAttachments.removeAll { it is MessageAttachment.MoneyTransfer }
            finalAttachments.add(
                MessageAttachment.MoneyTransfer(
                    id = existingTransfer?.id ?: actionObj?.optInt("id") ?: msg.optInt("id"),
                    amount = amount,
                    amountText = amountText,
                    message = note
                )
            )
        }

        val action = if (isMoneyTransfer) null else if (!actionType.isNullOrBlank()) {
            val memberId = if (actionObj?.has("member_id") == true) {
                actionObj.optInt("member_id")
            } else if (msg.has("action_mid")) {
                msg.optInt("action_mid")
            } else null

            val text = actionObj?.optStringClean("text")
                ?: actionObj?.optStringClean("message")
                ?: msg.optStringClean("action_text")
                ?: msg.optStringClean("action_email")

            com.deliriousvoid.openvkmatcha.data.model.MessageAction(
                type = actionType,
                memberId = memberId?.takeIf { it != 0 },
                text = text
            )
        } else null

        val rawMessageText = msg.optStringClean("text") ?: ""
        val cleanMessageText = if (isMoneyTransfer) {
            val transferAtt = finalAttachments.filterIsInstance<MessageAttachment.MoneyTransfer>().firstOrNull()
            if (rawMessageText.isBlank() || rawMessageText == transferAtt?.message || isSystemHeader(rawMessageText)) {
                ""
            } else {
                rawMessageText
            }
        } else {
            rawMessageText
        }

        return ChatMessage(
            id = msg.optInt("id"),
            peerId = peerId,
            fromId = msg.optInt("from_id").takeIf { it != 0 } ?: msg.optInt("user_id").takeIf { it != 0 } ?: msg.optInt("author_id", 0),
            text = cleanMessageText,
            date = msg.optLong("date"),
            isOutgoing = msg.optInt("out", 0) == 1,
            isRead = msg.optInt("read_state", 0) == 1,
            isEdited = (msg.has("update_time") && !msg.isNull("update_time") && msg.optLong("update_time", 0L) > 0L) ||
                       (msg.has("edit_date") && !msg.isNull("edit_date") && msg.optLong("edit_date", 0L) > 0L) ||
                       msg.optBoolean("is_edited", false) ||
                       msg.optInt("is_edited", 0) == 1 ||
                       msg.optBoolean("edited", false) ||
                       msg.optInt("edited", 0) == 1,
            isPinned = msg.optBool("is_pinned", false),
            isImportant = msg.optBool("important", false),
            isDeleted = msg.optBool("is_deleted", false) || msg.optInt("deleted", 0) == 1,
            attachments = finalAttachments,
            replyMessage = msg.optJSONObject("reply_message")?.let { parseMessageItem(it, peerId) },
            fwdMessages = msg.optJSONArray("fwd_messages")?.let { array ->
                (0 until array.length()).map { parseMessageItem(array.getJSONObject(it), peerId) }
            } ?: emptyList(),
            stickerId = rootStickerId ?: finalAttachments.filterIsInstance<MessageAttachment.Sticker>().firstOrNull()?.id,
            action = action,
            rawJson = try { msg.toString(2) } catch (e: Exception) { msg.toString() },
            conversationMessageId = msg.optInt("conversation_message_id", 0).takeIf { it > 0 }
                ?: msg.optInt("local_id", 0).takeIf { it > 0 },
        )
    }

    private fun parseAttachment(json: JSONObject): MessageAttachment? {
        val type = json.optString("type")
        val data = json.optJSONObject(type) ?: json

        return when (type) {
            "photo", "graffiti" -> {
                val previewPhoto = data.optJSONObject("preview")?.optJSONObject("photo")
                val url = largestPhotoUrl(previewPhoto?.optJSONArray("sizes"))
                    ?: largestPhotoUrl(data.optJSONArray("sizes"))
                    ?: data.optJSONObject("preview")?.optJSONObject("graffiti")?.optUrl("src")
                    ?: data.optUrl("photo_1280")
                    ?: data.optUrl("photo_807")
                    ?: data.optUrl("photo_604")
                    ?: data.optUrl("photo_130")
                    ?: data.optUrl("photo_75")
                    ?: data.optUrl("photo_256")
                    ?: data.optUrl("photo_512")
                    ?: data.optUrl("src")
                    ?: data.optUrl("url")
                    ?: json.optUrl("url")
                    ?: ""
                MessageAttachment.Photo(
                    id = data.optInt("id"),
                    ownerId = data.optInt("owner_id"),
                    url = url,
                    width = data.optInt("width"),
                    height = data.optInt("height"),
                    accessKey = data.optString("access_key")
                )
            }
            "video" -> MessageAttachment.Video(
                id = data.optInt("id"),
                ownerId = data.optInt("owner_id"),
                title = data.optStringClean("title") ?: "",
                duration = data.optInt("duration"),
                thumbnailUrl = largestPhotoUrl(data.optJSONArray("image") ?: data.optJSONArray("sizes"))
                    ?: data.optUrl("photo_320")
                    ?: data.optUrl("photo_640")
                    ?: json.optUrl("photo_320")
                    ?: json.optUrl("photo_640"),
                accessKey = data.optString("access_key")
            )
            "audio", "audio_message", "voice" -> {
                val audioObj = data.optJSONObject("audio") ?: data.optJSONObject("audio_message") ?: data.optJSONObject("voice") ?: data
                val url = audioObj.optUrl("url")
                    ?: audioObj.optUrl("link_mp3")
                    ?: audioObj.optUrl("link_ogg")
                    ?: json.optUrl("url")
                    ?: json.optUrl("link_mp3")
                    ?: json.optUrl("link_ogg")
                val artist = audioObj.optStringClean("artist") ?: "Аудиозапись"
                val title = audioObj.optStringClean("title") ?: "Аудиозапись"
                MessageAttachment.Audio(
                    id = audioObj.optInt("id"),
                    ownerId = audioObj.optInt("owner_id"),
                    artist = artist,
                    title = title,
                    duration = audioObj.optInt("duration"),
                    url = url.takeIf { !it.isNullOrBlank() }
                )
            }
            "doc" -> {
                val ext = data.optString("ext").lowercase()
                val docType = data.optInt("type", 0)
                if (docType == 5 || ext in listOf("mp3", "ogg", "wav", "m4a", "aac")) {
                    val title = data.optStringClean("title") ?: "Аудиозапись"
                    MessageAttachment.Audio(
                        id = data.optInt("id"),
                        ownerId = data.optInt("owner_id"),
                        artist = "Аудиозапись",
                        title = title,
                        duration = data.optInt("duration"),
                        url = data.optUrl("url") ?: json.optUrl("url")
                    )
                } else {
                    MessageAttachment.Doc(
                        id = data.optInt("id"),
                        ownerId = data.optInt("owner_id"),
                        title = data.optStringClean("title") ?: "",
                        size = data.optInt("size"),
                        ext = data.optString("ext"),
                        url = data.optUrl("url"),
                        previewUrl = data.optJSONObject("preview")?.optJSONObject("photo")?.let { largestPhotoUrl(it.optJSONArray("sizes")) }
                            ?: data.optJSONObject("preview")?.optJSONObject("graffiti")?.optUrl("src"),
                        previewGifUrl = data.optJSONObject("preview")?.optJSONObject("video")?.optUrl("src")
                    )
                }
            }
            "wall" -> {
                val wallAttachments = mutableListOf<MessageAttachment>()
                data.optJSONArray("attachments")?.let { array ->
                    for (i in 0 until array.length()) {
                        parseAttachment(array.getJSONObject(i))?.let { wallAttachments.add(it) }
                    }
                }
                MessageAttachment.Wall(
                    id = data.optInt("id"),
                    ownerId = data.optInt("owner_id"),
                    text = data.optStringClean("text") ?: "",
                    date = data.optLong("date"),
                    attachments = wallAttachments
                )
            }
            "sticker" -> {
                val stickerId = data.optInt("id").takeIf { it > 0 }
                    ?: data.optInt("sticker_id").takeIf { it > 0 }
                    ?: json.optInt("sticker_id")
                val productId = data.optInt("product_id")
                val images = data.optJSONArray("images") ?: data.optJSONArray("images_with_background")
                val url = largestPhotoUrl(images)
                    ?: data.optUrl("photo_512")
                    ?: data.optUrl("photo_256")
                    ?: data.optUrl("photo_128")
                    ?: data.optUrl("photo_64")
                    ?: data.optUrl("url")
                    ?: data.optUrl("photo_352")
                    ?: json.optUrl("photo_256")
                    ?: json.optUrl("url")
                    ?: ""
                MessageAttachment.Sticker(
                    id = stickerId,
                    productId = productId,
                    url = url,
                    width = data.optInt("width", 256),
                    height = data.optInt("height", 256)
                )
            }
            "gift" -> {
                val giftObj = data.optJSONObject("gift") ?: data
                val giftId = giftObj.optInt("id").takeIf { it != 0 } ?: giftObj.optInt("gift_id")
                val url = giftObj.optUrl("thumb_256")
                    ?: giftObj.optUrl("thumb_192")
                    ?: giftObj.optUrl("thumb_96")
                    ?: giftObj.optUrl("thumb_48")
                    ?: giftObj.optUrl("thumb")
                    ?: giftObj.optUrl("photo_256")
                    ?: giftObj.optUrl("photo")
                    ?: giftObj.optUrl("image")
                    ?: data.optUrl("thumb_256")
                    ?: ""
                val giftMessage = giftObj.optStringClean("message") ?: data.optStringClean("message")
                MessageAttachment.Gift(
                    id = giftId,
                    url = url,
                    message = giftMessage
                )
            }
            "money_transfer", "money_transfer_accepted", "votes_transfer" -> {
                val transferObj = data.optJSONObject("money_transfer") ?: data
                val id = transferObj.optInt("id")
                var amount = transferObj.optInt("amount")
                if (amount == 0) {
                    val amountObj = transferObj.optJSONObject("amount")
                    amount = amountObj?.optInt("value") ?: amountObj?.optInt("amount") ?: 0
                }
                if (amount == 0) {
                    amount = transferObj.optInt("votes")
                }
                val amountText = transferObj.optStringClean("amount_text")
                    ?: transferObj.optJSONObject("amount")?.optStringClean("text")
                val message = transferObj.optStringClean("comment")
                    ?: transferObj.optStringClean("message")
                    ?: transferObj.optStringClean("text")
                MessageAttachment.MoneyTransfer(
                    id = id,
                    amount = amount,
                    amountText = amountText,
                    message = message
                )
            }
            "link" -> MessageAttachment.Link(
                url = data.optString("url"),
                title = data.optStringClean("title") ?: "",
                description = data.optStringClean("description"),
                photoUrl = data.optJSONObject("photo")?.let { largestPhotoUrl(it.optJSONArray("sizes")) }
            )
            else -> null
        }
    }

    fun parseAudio(response: JSONObject): List<AudioTrack> {
        val items = getResponseItems(response)
        return (0 until items.length()).map { index ->
            parseAudioItem(items.getJSONObject(index))
        }
    }

    fun parseAudioItem(audio: JSONObject): AudioTrack {
        val url = audio.optUrl("url")
        return AudioTrack(
            id = audio.optInt("id"),
            ownerId = audio.optInt("owner_id"),
            artist = audio.optStringClean("artist") ?: getString(R.string.audio_unknown_artist),
            title = audio.optStringClean("title") ?: getString(R.string.audio_unknown_title),
            duration = audio.optInt("duration", 0),
            url = url,
            remoteUrl = url,
            artworkUrl = null,
            isAdded = audio.optBool("is_added", false) ||
                      audio.optBool("added", false) ||
                      audio.optBool("user_added", false),
            accessKey = audio.optString("access_key").takeIf { it.isNotBlank() },
            isReady = audio.optBool("ready", true)
        )
    }

    fun parsePlaylists(response: JSONObject): List<Playlist> {
        val responseObj = response.optJSONObject("response") ?: response
        val items = responseObj.optJSONArray("items") ?: JSONArray()
        return (0 until items.length()).map { index ->
            val item = items.getJSONObject(index)
            val photoObj = item.optJSONObject("photo")
            val thumbsObj = item.optJSONObject("thumbs")
            val coverObj = item.optJSONObject("cover")
            
            // Try to find track count in various fields
            fun getCount(key: String) = item.opt(key)?.toString()?.toIntOrNull()
            val count = getCount("count")
                ?: getCount("size")
                ?: getCount("track_count")
                ?: getCount("tracks_count")
                ?: getCount("total")
                ?: getCount("items_count")
                ?: 0

            // Try to find cover photo in various fields
            val photoUrl = item.optUrl("cover_url")
                ?: item.optUrl("photo_300")
                ?: item.optUrl("photo_600")
                ?: item.optUrl("photo")
                ?: photoObj?.optUrl("photo_300")
                ?: photoObj?.optUrl("photo_600")
                ?: thumbsObj?.optUrl("photo_300")
                ?: thumbsObj?.optUrl("photo_600")
                ?: coverObj?.optUrl("photo_300")
                ?: coverObj?.optUrl("photo_600")
                ?: item.optUrl("photo_max")

            Playlist(
                id = item.optInt("id"),
                ownerId = item.optInt("owner_id"),
                title = item.optStringClean("title") ?: getString(R.string.title_playlist),
                description = item.optStringClean("description") ?: "",
                trackCount = count,
                photoUrl = photoUrl
            )
        }
    }



    private fun resolveAuthor(id: Int, profiles: Map<Int, AuthorInfo>, groups: Map<Int, AuthorInfo>): AuthorInfo {
        if (id == 0) {
            return AuthorInfo(
                id = 0,
                name = OpenVKMatchaApp.instance.languageManager.getStringOrDefault(R.string.saved_messages, "Сохранённые сообщения"),
                avatar = com.deliriousvoid.openvkmatcha.Constants.SAVED_MESSAGES_AVATAR,
                verified = false
            )
        }
        if (id > 0) {
            val profile = profiles[id]
            if (profile != null && profile.name.isNotBlank() && profile.name != "DELETED" && profile.name != "DELETED ") {
                return profile
            }
            groups[-id]?.let { return it }
            if (profile != null && profile.name.isNotBlank()) return profile
            return AuthorInfo(id, "Пользователь $id", "", false)
        } else {
            groups[id]?.let { return it }
            profiles[-id]?.let { return it }
            return AuthorInfo(id, "Сообщество ${kotlin.math.abs(id)}", "", false)
        }
    }

    private fun parseProfileMap(profiles: JSONArray): Map<Int, AuthorInfo> {
        val map = mutableMapOf<Int, AuthorInfo>()
        for (i in 0 until profiles.length()) {
            val p = profiles.getJSONObject(i)
            val id = p.optInt("id").let { if (it != 0) it else p.optInt("uid") }
            if (id == 0) continue
            
            val fn = p.optString("first_name").takeIf { it.isNotBlank() && it.lowercase() != "null" } ?: ""
            val ln = p.optString("last_name").takeIf { it.isNotBlank() && it.lowercase() != "null" } ?: ""
            var name = "$fn $ln".trim()
            if (name.isBlank()) {
                name = p.optString("name").takeIf { it.isNotBlank() && it.lowercase() != "null" }
                    ?: p.optString("screen_name").takeIf { it.isNotBlank() && it.lowercase() != "null" }
                    ?: "Пользователь $id"
            }

            val lastSeenObj = p.optJSONObject("last_seen")
            val lastSeen = if (lastSeenObj != null) {
                LastSeen(
                    platform = lastSeenObj.optInt("platform"),
                    time = lastSeenObj.optLong("time")
                )
            } else null

            map[id] = AuthorInfo(
                id = id,
                name = name,
                avatar = p.optUrl("photo_200") ?: p.optUrl("photo_100") ?: p.optUrl("photo_50") ?: p.optUrl("photo_max") ?: p.optUrl("photo") ?: "",
                verified = p.optBool("verified", false),
                online = p.optBool("online", false),
                mobileOnline = p.optBool("online_mobile", false),
                lastSeen = lastSeen,
            )
        }
        return map
    }

    private fun parseGroupMap(groups: JSONArray): Map<Int, AuthorInfo> {
        val map = mutableMapOf<Int, AuthorInfo>()
        for (i in 0 until groups.length()) {
            val g = groups.getJSONObject(i)
            val rawId = when {
                g.has("id") -> g.optInt("id")
                g.has("gid") -> g.optInt("gid")
                g.has("uid") -> g.optInt("uid")
                else -> 0
            }
            if (rawId == 0) continue
            
            val absId = kotlin.math.abs(rawId)
            val name = g.optString("name").takeIf { it.isNotBlank() && it.lowercase() != "null" }
                ?: g.optString("screen_name").takeIf { it.isNotBlank() && it.lowercase() != "null" }
                ?: "Сообщество $absId"

            val info = AuthorInfo(
                id = -absId,
                name = name,
                avatar = g.optUrl("photo_200") ?: g.optUrl("photo_100") ?: g.optUrl("photo_50") ?: g.optUrl("photo_max") ?: g.optUrl("photo") ?: "",
                verified = g.optBool("verified", false),
            )
            map[-absId] = info
            map[absId] = info
        }
        return map
    }

    fun parseNotifications(response: JSONObject, isArchived: Boolean = false): NotificationsResponse {
        val responseObj = getResponseObject(response)
        val items = responseObj.optJSONArray("items") ?: JSONArray()
        val profiles = responseObj.optJSONArray("profiles") ?: JSONArray()
        val groups = responseObj.optJSONArray("groups") ?: JSONArray()
        val nextFrom = responseObj.optString("next_from").takeIf { it.isNotBlank() }
        val lastViewed = responseObj.optLong("last_viewed", 0)

        val profileMap = parseProfileMap(profiles)
        val groupMap = parseGroupMap(groups)
        
        val parsedItems = mutableListOf<Notification>()
        for (i in 0 until items.length()) {
            val item = items.getJSONObject(i)
            val type = item.optString("type")
            val date = item.optLong("date")
            val parent = item.optJSONObject("parent")
            
            // Handle feedback whether it's a JSONObject or JSONArray
            val feedbackObj = item.optJSONObject("feedback")
            val feedbackArr = item.optJSONArray("feedback")
            
            val feedbackItemsList = mutableListOf<JSONObject>()
            val feedbackIntsList = mutableListOf<Int>()
            
            if (feedbackObj != null) {
                val itemsArr = feedbackObj.optJSONArray("items")
                if (itemsArr != null) {
                    for (j in 0 until itemsArr.length()) {
                        val obj = itemsArr.optJSONObject(j)
                        if (obj != null) feedbackItemsList.add(obj)
                        else {
                            val id = itemsArr.optInt(j, 0)
                            if (id != 0) feedbackIntsList.add(id)
                        }
                    }
                } else {
                    feedbackItemsList.add(feedbackObj)
                }
            } else if (feedbackArr != null) {
                for (j in 0 until feedbackArr.length()) {
                    val obj = feedbackArr.optJSONObject(j)
                    if (obj != null) feedbackItemsList.add(obj)
                    else {
                        val id = feedbackArr.optInt(j, 0)
                        if (id != 0) feedbackIntsList.add(id)
                    }
                }
            }
            
            // Robust fromId extraction with multiple fallbacks
            var fromId = 0
            
            fun extractFromId(obj: JSONObject?): Int {
                if (obj == null) return 0
                val fId = obj.optInt("from_id", 0)
                if (fId != 0) return fId
                
                val uId = obj.optInt("user_id", 0)
                if (uId != 0) return uId
                
                val aId = obj.optInt("author_id", 0)
                if (aId != 0) return aId

                val nestedUser = obj.optJSONObject("user") 
                    ?: obj.optJSONObject("profile") 
                    ?: obj.optJSONObject("author") 
                    ?: obj.optJSONObject("group")
                if (nestedUser != null) {
                    val nestedId = extractFromId(nestedUser)
                    if (nestedId != 0) return nestedId
                }

                val oId = obj.optInt("owner_id", 0)
                if (oId != 0 && (profileMap.containsKey(oId) || groupMap.containsKey(oId) || groupMap.containsKey(-kotlin.math.abs(oId)))) {
                    return oId
                }

                val dId = obj.optInt("id", 0)
                if (dId != 0 && (profileMap.containsKey(dId) || groupMap.containsKey(dId) || groupMap.containsKey(-kotlin.math.abs(dId)))) {
                    return dId
                }

                return 0
            }

            // 1. Check feedback items list
            for (obj in feedbackItemsList) {
                fromId = extractFromId(obj)
                if (fromId != 0) break
            }

            // 2. Check feedback integers list
            if (fromId == 0) {
                for (id in feedbackIntsList) {
                    if (profileMap.containsKey(id) || groupMap.containsKey(id) || groupMap.containsKey(-kotlin.math.abs(id))) {
                        fromId = id
                        break
                    }
                }
            }

            // 3. Fallback to raw integer ID in feedbackIntsList if no profile/group map entry found
            if (fromId == 0 && feedbackIntsList.isNotEmpty()) {
                fromId = feedbackIntsList.first()
            }
            
            // 4. Check direct fields in item
            if (fromId == 0) fromId = extractFromId(item)
            
            // 5. Fallback for comments where author might be in feedback.id
            if (fromId == 0 && (type == "comment_post" || type == "comment_photo")) {
                val commentAuthorId = feedbackObj?.optInt("id", 0) ?: 0
                if (profileMap.containsKey(commentAuthorId) || groupMap.containsKey(commentAuthorId) || groupMap.containsKey(-kotlin.math.abs(commentAuthorId))) {
                    fromId = commentAuthorId
                }
            }

            // 6. Fallback for gifts
            if (fromId == 0 && type == "sent_gift") {
                val giftFrom = parent?.optInt("id", 0) ?: 0
                if (profileMap.containsKey(giftFrom) || groupMap.containsKey(giftFrom) || groupMap.containsKey(-kotlin.math.abs(giftFrom))) {
                    fromId = giftFrom
                }
            }

            // 7. Fallback if single profile/group or non-empty profileMap/groupMap in response
            if (fromId == 0) {
                if (profileMap.size == 1) {
                    fromId = profileMap.keys.first()
                } else if (groupMap.size == 1) {
                    fromId = groupMap.keys.first()
                } else if (profileMap.isNotEmpty()) {
                    fromId = profileMap.keys.first()
                } else if (groupMap.isNotEmpty()) {
                    fromId = groupMap.keys.first()
                }
            }
            
            MLog.d("MatchaDebug", "Extracted fromId for type $type: $fromId")
            
            // Extract IDs for navigation
            var ownerId = 0
            var itemId = 0
            
            fun resolvePost(obj: JSONObject?) {
                if (obj == null || itemId != 0) return
                
                // 1. Check for nested 'post' object (common in reply_comment)
                val p = obj.optJSONObject("post")
                if (p != null) {
                    itemId = p.optInt("id", 0)
                    ownerId = p.optInt("to_id", 0).takeIf { it != 0 } 
                        ?: p.optInt("owner_id", 0).takeIf { it != 0 }
                        ?: p.optInt("from_id", 0)
                    if (itemId != 0) return
                }
                
                // 2. Check for 'post_id' field (common in like_comment)
                val pid = obj.optInt("post_id", 0)
                if (pid != 0) {
                    itemId = pid
                    ownerId = obj.optInt("to_id", 0).takeIf { it != 0 }
                        ?: obj.optInt("owner_id", 0).takeIf { it != 0 }
                        ?: obj.optInt("from_id", 0)
                    if (itemId != 0) return
                }
            }

            val feedback = feedbackObj
            // Try resolving post from all possible sources
            resolvePost(parent)
            resolvePost(feedback)
            resolvePost(item)
            
            // Fallback to direct IDs if no post container was found
            if (itemId == 0) {
                if (type == "mention") {
                    itemId = feedback?.optInt("id", 0) ?: 0
                    ownerId = feedback?.optInt("to_id", 0) ?: feedback?.optInt("from_id", 0) ?: 0
                } else if (parent != null) {
                    itemId = parent.optInt("id", 0)
                    ownerId = parent.optInt("owner_id", 0).takeIf { it != 0 } ?: parent.optInt("to_id", 0).takeIf { it != 0 } ?: parent.optInt("from_id", 0)
                } else if (feedback != null) {
                    itemId = feedback.optInt("id", 0)
                    ownerId = feedback.optInt("owner_id", 0).takeIf { it != 0 } ?: feedback.optInt("to_id", 0).takeIf { it != 0 } ?: feedback.optInt("from_id", 0)
                }
            }
            
            MLog.d("MatchaDebug", "Final IDs for type $type: ownerId=$ownerId, itemId=$itemId")
            
            val author = resolveAuthor(fromId, profileMap, groupMap)
            
            val actionText = when (type) {
                "like_post" -> getString(R.string.notif_like_post)
                "like_comment" -> getString(R.string.notif_like_comment)
                "reply_comment" -> getString(R.string.notif_reply_comment)
                "reply_post" -> getString(R.string.notif_reply_post)
                "mention" -> getString(R.string.notif_mention)
                "comment_post" -> getString(R.string.notif_comment_post)
                "comment_photo" -> getString(R.string.notif_comment_photo)
                "copy_post", "copy_quote", "repost", "wall_copy" -> getString(R.string.notif_copy_post)
                "follow" -> getString(R.string.notif_follow)
                "sent_gift" -> getString(R.string.notif_sent_gift)
                "wall" -> getString(R.string.notif_wall_post)
                else -> getString(R.string.notif_unknown_action, type)
            }

            fun extractCleanText(obj: JSONObject?): String? {
                if (obj == null) return null
                val fields = arrayOf("text", "message", "body")
                for (f in fields) {
                    val v = obj.optStringClean(f)
                    if (v != null) return v
                }
                return null
            }

            fun getAttachmentMarkers(obj: JSONObject?): String {
                if (obj == null) return ""
                val sb = StringBuilder()
                val attachments = obj.optJSONArray("attachments") ?: obj.optJSONArray("attachment")
                if (attachments != null) {
                    val seen = mutableSetOf<String>()
                    for (j in 0 until attachments.length()) {
                        val att = attachments.optJSONObject(j)
                        val attType = att?.optString("type") ?: continue
                        if (seen.contains(attType)) continue
                        seen.add(attType)
                        
                        val label = when (attType) {
                            "photo" -> getString(R.string.attach_photo_marker)
                            "video" -> getString(R.string.attach_video_marker)
                            "audio" -> getString(R.string.attach_audio_marker)
                            "doc" -> getString(R.string.attach_doc_marker)
                            "link" -> getString(R.string.attach_link_marker)
                            "wall" -> getString(R.string.attach_wall_marker)
                            else -> "[$attType]"
                        }
                        if (sb.isNotEmpty()) sb.append(" ")
                        sb.append(label)
                    }
                }
                
                val nestedItems = obj.optJSONArray("items")
                if (nestedItems != null && nestedItems.length() > 0) {
                    val markers = getAttachmentMarkers(nestedItems.optJSONObject(0))
                    if (markers.isNotBlank()) {
                        if (sb.isNotEmpty()) sb.append(" ")
                        sb.append(markers)
                    }
                }
                
                return sb.toString()
            }

            fun getFullText(obj: JSONObject?): String? {
                if (obj == null) return null
                val text = extractCleanText(obj)
                val markers = getAttachmentMarkers(obj)
                return when {
                    text != null && markers.isNotBlank() -> "$markers $text"
                    text != null -> text
                    markers.isNotBlank() -> markers
                    else -> null
                }
            }

            // Extract main content text (e.g. comment)
            val firstFeedbackItem = feedback?.optJSONArray("items")?.optJSONObject(0)
            val extractedContent = getFullText(firstFeedbackItem) ?: getFullText(feedback) ?: getFullText(item)
            val extractedParent = if (type == "sent_gift") null else getFullText(parent)

            // Ported logic from MatchaOLD: show certain types in the grey context box
            val (mainText, parentContextText) = when (type) {
                "comment_post", "reply_comment", "reply_post", "mention", "comment_photo" -> {
                    // Try to get content text. If missing, fallback to parent text 
                    // so the box doesn't disappear completely.
                    val boxText = extractedContent ?: extractedParent
                    null to boxText
                }
                "sent_gift" -> {
                    val giftText = if (author.name.isNotBlank()) getString(R.string.notif_gift_from, author.name) else getString(R.string.title_gift)
                    giftText to null
                }
                else -> {
                    extractedContent to extractedParent
                }
            }

            val notificationId = "${if (isArchived) "archived_" else ""}${type}_${date}_$i"

            parsedItems.add(
                Notification(
                    id = notificationId,
                    type = type,
                    action = actionText,
                    date = date,
                    authorId = fromId,
                    authorName = author.name,
                    authorAvatar = author.avatar,
                    authorOnline = author.online,
                    authorMobileOnline = author.mobileOnline,
                    authorVerified = author.verified,
                    text = mainText,
                    parentText = parentContextText,
                    ownerId = ownerId,
                    itemId = itemId,
                    isRead = if (isArchived) true else date <= lastViewed,
                    isArchived = isArchived
                )
            )
        }
        
        return NotificationsResponse(
            items = parsedItems,
            nextFrom = nextFrom,
            unreadCount = 0
        )
    }

    fun parseComments(response: JSONObject): CommentsResponse {
        val responseObj = getResponseObject(response)
        val items = responseObj.optJSONArray("items") ?: JSONArray()
        val count = responseObj.optInt("count", 0)
        val profiles = responseObj.optJSONArray("profiles") ?: JSONArray()
        val groups = responseObj.optJSONArray("groups") ?: JSONArray()
        val canPost = responseObj.optBool("can_post", true)

        val profileMap = parseProfileMap(profiles)
        val groupMap = parseGroupMap(groups)

        val parsedComments = (0 until items.length()).map { i ->
            val item = items.getJSONObject(i)
            val fromId = item.optInt("from_id", item.optInt("uid", item.optInt("user_id")))
            val author = resolveAuthor(fromId, profileMap, groupMap)
            val likes = item.optJSONObject("likes")
            val attachmentsArray = item.optJSONArray("attachments")
                ?: item.optJSONObject("attachment")?.let { JSONArray().put(it) }
                ?: item.optJSONObject("attachments")?.let { JSONArray().put(it) }
            val attachments = parseAttachments(attachmentsArray)
            val directStickerObj = item.optJSONObject("sticker")
            val rootStickerId = item.optInt("sticker_id").takeIf { it > 0 }
                ?: item.optInt("sticker").takeIf { it > 0 }
                ?: directStickerObj?.optInt("id", directStickerObj.optInt("sticker_id", 0))?.takeIf { it > 0 }
            val stickerFromRoot = if (directStickerObj != null || rootStickerId != null) {
                parseStickerAttachment(directStickerObj ?: item, item)
            } else null
            val commentSticker = attachments.sticker ?: stickerFromRoot

            Comment(
                id = item.optInt("id"),
                fromId = author.id,
                ownerId = item.optInt("owner_id"),
                date = item.optLong("date"),
                text = item.optStringClean("text") ?: item.optStringClean("message") ?: "",
                authorName = author.name,
                authorAvatar = author.avatar,
                authorOnline = author.online,
                authorMobileOnline = author.mobileOnline,
                authorVerified = author.verified,
                likeCount = likes?.optInt("count") ?: 0,
                isLiked = likes?.optBool("user_likes", false) ?: false,
                canDelete = item.optBool("can_delete", false),
                imageUrls = attachments.imageUrls,
                videos = attachments.videos,
                audios = attachments.audios,
                documents = attachments.documents,
                poll = attachments.poll,
                sticker = commentSticker,
                replyToComment = item.optInt("reply_to_comment").takeIf { it != 0 },
                replyToUser = item.optInt("reply_to_user").takeIf { it != 0 },
                rawJson = try { item.toString(2) } catch (e: Exception) { item.toString() }
            )
        }

        return CommentsResponse(
            items = parsedComments,
            count = count,
            canPost = canPost
        )
    }

    fun parseGifts(response: JSONObject): GiftsResponse {
        val responseObj = getResponseObject(response)
        val items = responseObj.optJSONArray("items") ?: JSONArray()
        val count = responseObj.optInt("count", 0)
        
        // OpenVK might return profiles/groups inside 'response' or even at the root
        val profiles = responseObj.optJSONArray("profiles") ?: response.optJSONArray("profiles") ?: JSONArray()
        val groups = responseObj.optJSONArray("groups") ?: response.optJSONArray("groups") ?: JSONArray()
        
        val profileMap = parseProfileMap(profiles)
        val groupMap = parseGroupMap(groups)

        val parsedGifts = (0 until items.length()).map { i ->
            val item = items.getJSONObject(i)
            val giftObj = item.optJSONObject("gift") ?: JSONObject()
            val fromId = item.optInt("from_id")

            // Try to find author in maps
            val author = resolveAuthor(fromId, profileMap, groupMap)
            
            // Check if we actually found a real name in the profiles/groups list
            val isAuthorInList = if (fromId > 0) profileMap.containsKey(fromId) else groupMap.containsKey(fromId)
            
            val senderName = if (fromId != 0 && isAuthorInList && author.name.isNotBlank() &&
                author.name != "DELETED" && !author.name.startsWith("id$fromId") && !author.name.startsWith("club")) {
                author.name
            } else {
                // Last fallback: if the API included some basic user info in the item itself (non-standard but possible)
                item.optJSONObject("user")?.let { u ->
                    val fn = u.optString("first_name", "")
                    val ln = u.optString("last_name", "")
                    "$fn $ln".trim().takeIf { it.isNotBlank() }
                }
            }

            Gift(
                id = item.optInt("id"),
                fromId = fromId,
                message = item.optStringClean("message") ?: "",
                date = item.optLong("date"),
                thumb256 = giftObj.optUrl("thumb_256") ?: "",
                senderName = senderName
            )
        }

        return GiftsResponse(
            items = parsedGifts,
            count = count
        )
    }

    fun parseProfileInfo(response: JSONObject): EditableProfileInfo {
        val obj = getResponseObject(response)
        var bdateVisibility = obj.optInt("bdate_visibility", 1)
        if (bdateVisibility == 0) bdateVisibility = 1

        return EditableProfileInfo(
            firstName = obj.optStringClean("first_name") ?: "",
            lastName = obj.optStringClean("last_name") ?: "",
            screenName = obj.optStringClean("screen_name") ?: "",
            sex = obj.optInt("sex", 0),
            relation = obj.optInt("relation", 0),
            bdate = obj.optStringClean("bdate") ?: "",
            bdateVisibility = bdateVisibility,
            homeTown = obj.optStringClean("home_town") ?: "",
            status = obj.optStringClean("status") ?: "",
            photo200 = obj.optStringClean("photo_200"),
            about = obj.optStringClean("about") ?: "",
            activities = obj.optStringClean("activities") ?: "",
            interests = obj.optStringClean("interests") ?: "",
            music = obj.optStringClean("music") ?: "",
            movies = obj.optStringClean("movies") ?: "",
            tv = obj.optStringClean("tv") ?: "",
            books = obj.optStringClean("books") ?: "",
            games = obj.optStringClean("games") ?: "",
            quotes = obj.optStringClean("quotes") ?: ""
        )
    }

    fun parseGroupSettings(response: JSONObject): GroupSettings {
        val obj = getResponseObject(response)
        return GroupSettings(
            title = obj.optStringClean("title") ?: "",
            description = obj.optStringClean("description") ?: "",
            screenName = obj.optStringClean("screen_name") ?: "",
            website = obj.optStringClean("website") ?: ""
        )
    }

    fun parseGiftCategories(response: JSONObject): List<GiftCategory> {
        val items = getResponseItems(response)
        return (0 until items.length()).map { i ->
            val item = items.getJSONObject(i)
            GiftCategory(
                id = item.optInt("id"),
                title = item.optStringClean("title") ?: item.optStringClean("name") ?: "",
                photo = item.optUrl("photo") ?: item.optUrl("image") ?: item.optUrl("icon") ?: item.optUrl("thumb") ?: item.optUrl("thumb_256")
            )
        }
    }

    fun parseGiftsInCategory(response: JSONObject): List<SelectableGift> {
        MLog.data("MatchaParser", "FULL RESPONSE gifts.getGiftsInCategory", response.toString())
        val items = getResponseItems(response)
        return (0 until items.length()).map { i ->
            val item = items.getJSONObject(i)
            val giftObj = item.optJSONObject("gift") ?: item
            
            var giftId = giftObj.optInt("id").takeIf { it != 0 } 
                ?: item.optInt("gift_id").takeIf { it != 0 }
                ?: item.optInt("id").takeIf { it != 0 }
                ?: giftObj.optInt("gift_id").takeIf { it != 0 }
                ?: item.optInt("tid")
            
            // Fallback: try to extract ID from image URL if it follows /gift(\d+)_ pattern
            if (giftId == 0) {
                val imageUrl = giftObj.optString("image") ?: giftObj.optString("photo") ?: giftObj.optString("thumb") ?: ""
                if (imageUrl.contains("gift")) {
                    val match = Regex("gift(\\d+)_").find(imageUrl)
                    if (match != null) {
                        giftId = match.groupValues[1].toIntOrNull() ?: 0
                    }
                }
            }

            if (giftId == 0) {
                MLog.e("MatchaParser", "Failed to parse gift ID from: $item")
            }

            SelectableGift(
                id = giftId,
                thumb256 = giftObj.optUrl("thumb_256") ?: giftObj.optUrl("thumb") ?: giftObj.optUrl("photo") ?: giftObj.optUrl("image") ?: giftObj.optUrl("photo_256") ?: "",
                price = giftObj.optInt("price").takeIf { giftObj.has("price") } ?: item.optInt("price").takeIf { item.has("price") },
                priceStr = (giftObj.optString("price_str").takeIf { it.isNotBlank() && it != "null" } 
                    ?: item.optString("price_str").takeIf { it.isNotBlank() && it != "null" }),
                left = giftObj.optInt("left").takeIf { giftObj.has("left") } ?: item.optInt("left").takeIf { item.has("left") } ?: item.optInt("usages_left").takeIf { item.has("usages_left") }
            )
        }
    }

    fun parsePhotos(response: JSONObject): PhotosResponse {
        val respObj = getResponseObject(response)
        val itemsArray = respObj.optJSONArray("items") ?: JSONArray()
        val count = respObj.optInt("count", 0)
        
        val photos = (0 until itemsArray.length()).map { 
            parsePhoto(itemsArray.getJSONObject(it))
        }
        return PhotosResponse(photos, count)
    }

    fun parseAlbums(response: JSONObject): List<PhotoAlbum> {
        val items = getResponseItems(response)
        return (0 until items.length()).map { parseAlbum(items.getJSONObject(it)) }
    }

    fun parseTopics(response: JSONObject): TopicsResponse {
        val responseObj = getResponseObject(response)
        val items = responseObj.optJSONArray("items") ?: JSONArray()
        val count = responseObj.optInt("count", 0)
        val topics = (0 until items.length()).map { parseTopic(items.getJSONObject(it)) }
        return TopicsResponse(topics, count)
    }

    private fun parseTopic(json: JSONObject): Topic {
        val id = json.optInt("id").takeIf { it != 0 } ?: json.optInt("tid")
        return Topic(
            id = id,
            ownerId = json.optInt("owner_id", json.optInt("group_id")),
            title = json.optStringClean("title") ?: "",
            created = json.optLong("created"),
            updated = json.optLong("updated"),
            createdBy = json.optInt("created_by"),
            commentsCount = json.optInt("comments", 0),
            isClosed = json.optInt("is_closed", 0) == 1,
            isFixed = json.optInt("is_fixed", 0) == 1
        )
    }

    fun parseTopicComments(response: JSONObject): TopicCommentsResponse {
        val responseObj = getResponseObject(response)
        val items = responseObj.optJSONArray("items") ?: JSONArray()
        val count = responseObj.optInt("count", 0)
        val profiles = parseProfileMap(responseObj.optJSONArray("profiles") ?: JSONArray())
        val groups = parseGroupMap(responseObj.optJSONArray("groups") ?: JSONArray())

        val comments = (0 until items.length()).map { i ->
            val item = items.getJSONObject(i)
            val fromId = item.optInt("from_id").takeIf { it != 0 } ?: item.optInt("uid")
            val author = resolveAuthor(fromId, profiles, groups)
            val attachmentsArray = item.optJSONArray("attachments") 
                ?: item.optJSONObject("attachment")?.let { JSONArray().put(it) }
                ?: item.optJSONObject("attachments")?.let { JSONArray().put(it) }
                ?: JSONArray()
                
            val attachments = parseAttachments(attachmentsArray)
            val directStickerObj = item.optJSONObject("sticker")
            val rootStickerId = item.optInt("sticker_id").takeIf { it > 0 }
                ?: item.optInt("sticker").takeIf { it > 0 }
                ?: directStickerObj?.optInt("id", directStickerObj.optInt("sticker_id", 0))?.takeIf { it > 0 }
            val stickerFromRoot = if (directStickerObj != null || rootStickerId != null) {
                parseStickerAttachment(directStickerObj ?: item, item)
            } else null
            val commentSticker = attachments.sticker ?: stickerFromRoot

            // Likes can be in 'likes' object or flat
            val likesObj = item.optJSONObject("likes")
            val likeCount = likesObj?.optInt("count") 
                ?: item.optInt("count") 
                ?: item.optInt("likes") 
                ?: 0
            val isLiked = likesObj?.optInt("user_likes") == 1 
                || item.optInt("user_likes") == 1 
                || item.optBool("user_likes", false)

            TopicComment(
                id = item.optInt("id"),
                fromId = author.id,
                ownerId = item.optInt("owner_id").takeIf { it != 0 } ?: item.optInt("group_id"),
                topicId = item.optInt("topic_id").takeIf { it != 0 } ?: item.optInt("tid"),
                date = item.optLong("date"),
                text = item.optStringClean("text") ?: "",
                authorName = author.name,
                authorAvatar = author.avatar,
                authorOnline = author.online,
                authorMobileOnline = author.mobileOnline,
                authorVerified = author.verified,
                imageUrls = attachments.imageUrls,
                videos = attachments.videos,
                audios = attachments.audios,
                documents = attachments.documents,
                poll = attachments.poll,
                sticker = commentSticker,
                likeCount = likeCount,
                isLiked = isLiked,
                replyToComment = item.optInt("reply_to_comment").takeIf { it != 0 },
                replyToUser = item.optInt("reply_to_user").takeIf { it != 0 },
                rawJson = try { item.toString(2) } catch (e: Exception) { item.toString() }
            )
        }
        
        val profilesList = (0 until (responseObj.optJSONArray("profiles")?.length() ?: 0)).map { 
            parseUser(responseObj.getJSONArray("profiles").getJSONObject(it))
        }
        val groupsList = (0 until (responseObj.optJSONArray("groups")?.length() ?: 0)).map {
            parseGroup(responseObj.getJSONArray("groups").getJSONObject(it))
        }

        return TopicCommentsResponse(comments, count, profilesList, groupsList)
    }

    private data class ParsedAttachments(
        val imageUrls: List<String> = emptyList(),
        val videos: List<Video> = emptyList(),
        val audios: List<AudioTrack> = emptyList(),
        val documents: List<Document> = emptyList(),
        val poll: Poll? = null,
        val sticker: MessageAttachment.Sticker? = null
    )

    private fun parseStickerAttachment(data: JSONObject, json: JSONObject = data): MessageAttachment.Sticker? {
        val stickerId = data.optInt("id").takeIf { it > 0 }
            ?: data.optInt("sticker_id").takeIf { it > 0 }
            ?: data.optInt("stk_id").takeIf { it > 0 }
            ?: json.optInt("sticker_id").takeIf { it > 0 }
            ?: json.optInt("id").takeIf { it > 0 }
            ?: json.optInt("stk_id").takeIf { it > 0 }
        val productId = data.optInt("product_id", json.optInt("product_id"))
        val images = data.optJSONArray("images") ?: data.optJSONArray("images_with_background")
            ?: json.optJSONArray("images") ?: json.optJSONArray("images_with_background")
            ?: data.optJSONArray("sizes") ?: json.optJSONArray("sizes")
        var url = largestPhotoUrl(images)
            ?: data.optUrl("photo_512")
            ?: data.optUrl("photo_256")
            ?: data.optUrl("photo_128")
            ?: data.optUrl("photo_64")
            ?: data.optUrl("photo_352")
            ?: data.optUrl("photo_max")
            ?: data.optUrl("url")
            ?: data.optUrl("src")
            ?: data.optUrl("photo")
            ?: json.optUrl("photo_512")
            ?: json.optUrl("photo_256")
            ?: json.optUrl("photo_128")
            ?: json.optUrl("photo_64")
            ?: json.optUrl("photo_352")
            ?: json.optUrl("photo_max")
            ?: json.optUrl("url")
            ?: json.optUrl("src")
            ?: json.optUrl("photo")
            ?: ""

        if (url.isBlank() && stickerId != null && stickerId > 0) {
            url = "https://vk.com/sticker/1-$stickerId-256.png"
        }

        if (url.isBlank() && stickerId == null) return null

        return MessageAttachment.Sticker(
            id = stickerId ?: 0,
            productId = productId,
            url = url,
            width = data.optInt("width", json.optInt("width", 256)),
            height = data.optInt("height", json.optInt("height", 256))
        )
    }

    private fun parseAttachments(attachments: JSONArray?): ParsedAttachments {
        val images = mutableListOf<String>()
        val videos = mutableListOf<Video>()
        val audios = mutableListOf<AudioTrack>()
        val documents = mutableListOf<Document>()
        var poll: Poll? = null
        var sticker: MessageAttachment.Sticker? = null
        if (attachments != null) {
            for (j in 0 until attachments.length()) {
                val attachment = attachments.getJSONObject(j)
                val type = attachment.optString("type")
                
                // OpenVK Board API special: attachments can be flat or missing 'type' wrapper
                if (type.isBlank()) {
                    if (attachment.has("sizes") || attachment.has("src") || attachment.has("photo_604") || attachment.has("photo_max")) {
                        val sizes = attachment.optJSONArray("sizes")
                        val url = largestPhotoUrl(sizes) 
                            ?: attachment.optUrl("src") 
                            ?: attachment.optUrl("photo_604")
                            ?: attachment.optUrl("photo_max")
                        if (url != null) images.add(url)
                    } else if (attachment.has("artist") && attachment.has("title")) {
                        audios.add(parseAudioItem(attachment))
                    } else if (attachment.has("player")) {
                        videos.add(parseVideo(attachment))
                    } else if (attachment.has("ext") && attachment.has("size")) {
                        documents.add(parseDocument(attachment))
                    } else if (attachment.has("sticker") || attachment.has("sticker_id") || attachment.has("stk_id")) {
                        val stickerObj = attachment.optJSONObject("sticker") ?: attachment
                        sticker = parseStickerAttachment(stickerObj, attachment)
                    }
                    continue
                }

                when (type) {
                    "photo" -> {
                        val photo = attachment.optJSONObject("photo") ?: attachment
                        val sizes = photo.optJSONArray("sizes")
                        val url = largestPhotoUrl(sizes) 
                            ?: photo.optUrl("src") 
                            ?: photo.optUrl("photo_604")
                            ?: photo.optUrl("photo_max")
                        if (url != null) images.add(url)
                    }
                    "video" -> {
                        val video = attachment.optJSONObject("video") ?: attachment
                        videos.add(parseVideo(video))
                    }
                    "audio" -> {
                        val audio = attachment.optJSONObject("audio") ?: attachment
                        audios.add(parseAudioItem(audio))
                    }
                    "doc" -> {
                        val doc = attachment.optJSONObject("doc") ?: attachment
                        documents.add(parseDocument(doc))
                    }
                    "poll" -> {
                        val pollObj = attachment.optJSONObject("poll") ?: attachment
                        poll = parsePoll(pollObj)
                    }
                    "sticker" -> {
                        val stickerObj = attachment.optJSONObject("sticker") ?: attachment
                        sticker = parseStickerAttachment(stickerObj, attachment)
                    }
                }
            }
        }
        return ParsedAttachments(images, videos, audios, documents, poll, sticker)
    }

    private fun parseAlbum(json: JSONObject): PhotoAlbum {
        val thumbArray = json.optJSONArray("sizes")
        val thumbUrl = largestPhotoUrl(thumbArray) 
            ?: json.optUrl("thumb_src") 
            ?: json.optUrl("thumb_url")
            ?: json.optUrl("photo_2560")
            ?: json.optUrl("photo_1280")
            ?: json.optUrl("photo_604")
            ?: json.optUrl("photo_max")

        return PhotoAlbum(
            id = json.optInt("id"),
            ownerId = json.optInt("owner_id"),
            title = json.optStringClean("title") ?: "",
            description = json.optStringClean("description") ?: "",
            size = json.optInt("size", 0),
            thumbUrl = thumbUrl,
            created = json.optLong("created"),
            updated = json.optLong("updated"),
            canUpload = json.optBool("can_upload", false)
        )
    }

    private fun parsePhoto(json: JSONObject): Photo {
        val sizesArray = json.optJSONArray("sizes") ?: JSONArray()
        val sizes = (0 until sizesArray.length()).map { i ->
            val s = sizesArray.getJSONObject(i)
            PhotoSize(
                type = s.optString("type", ""),
                url = s.optUrl("url") ?: s.optUrl("src") ?: "",
                width = s.optInt("width", 0),
                height = s.optInt("height", 0)
            )
        }
        
        // Comprehensive fallbacks for OpenVK/VK legacy formats
        val largest = largestPhotoUrl(sizesArray) 
            ?: json.optUrl("photo_2560")
            ?: json.optUrl("photo_1280")
            ?: json.optUrl("photo_807")
            ?: json.optUrl("photo_604")
            ?: json.optUrl("photo_max")
            ?: json.optUrl("src_big")
            ?: json.optUrl("url")
            
        val smallest = thumbnailPhotoUrl(sizesArray)
            ?: json.optUrl("photo_130")
            ?: json.optUrl("photo_75")
            ?: json.optUrl("src_small")
            ?: json.optUrl("src")
            ?: largest

        return Photo(
            id = json.optInt("id"),
            ownerId = json.optInt("owner_id"),
            albumId = json.optInt("album_id"),
            userId = json.optInt("user_id"),
            text = json.optStringClean("text") ?: "",
            date = json.optLong("date"),
            sizes = sizes,
            url = largest ?: "",
            thumbUrl = smallest ?: ""
        )
    }

    private fun thumbnailPhotoUrl(sizes: JSONArray?): String? {
        if (sizes == null || sizes.length() == 0) return null
        
        val sizeList = mutableListOf<Pair<Int, String>>()
        for (i in 0 until sizes.length()) {
            val size = sizes.getJSONObject(i)
            val url = size.optUrl("url") ?: size.optUrl("src") ?: size.optUrl("photo") ?: continue
            val w = size.optInt("width", 0)
            sizeList.add(w to url)
        }
        
        if (sizeList.isEmpty()) return null
        
        // Sort by width ascending
        sizeList.sortBy { it.first }
        
        // Find first that is >= 320px (good for grid on modern screens)
        // If none found, the last one (largest available) will be used
        return sizeList.firstOrNull { it.first >= 320 }?.second 
            ?: sizeList.lastOrNull()?.second
    }

    fun parseVideo(json: JSONObject): Video {
        val files = json.optJSONObject("files")
        val videoUrl = files?.let {
            it.optUrl("mp4_1080")
                ?: it.optUrl("mp4_720")
                ?: it.optUrl("mp4_480")
                ?: it.optUrl("mp4_360")
                ?: it.optUrl("mp4_240")
        }

        val sizes = json.optJSONArray("image") ?: json.optJSONArray("sizes")
        val thumb = largestPhotoUrl(sizes) ?: json.optUrl("photo_320") ?: json.optUrl("photo_640")

        return Video(
            id = json.optInt("id"),
            ownerId = json.optInt("owner_id"),
            title = json.optStringClean("title") ?: "",
            duration = json.optInt("duration", 0),
            thumbnailUrl = thumb,
            videoUrl = videoUrl,
            playerUrl = json.optUrl("player"),
            accessKey = json.optString("access_key").takeIf { it.isNotBlank() },
            date = json.optLong("date"),
            views = json.optInt("views")
        )
    }

    fun parsePoll(json: JSONObject): Poll {
        val answersArray = json.optJSONArray("answers") ?: JSONArray()
        val answers = (0 until answersArray.length()).map { i ->
            val a = answersArray.getJSONObject(i)
            Answer(
                id = a.optInt("id"),
                text = a.optStringClean("text") ?: "",
                votes = a.optInt("votes", 0),
                rate = a.optDouble("rate", 0.0)
            )
        }
        
        val answerIdsArray = json.optJSONArray("answer_ids")
        val answerIds = if (answerIdsArray != null) {
            (0 until answerIdsArray.length()).map { answerIdsArray.optInt(it) }
        } else {
            val singleId = json.optInt("answer_id", 0)
            if (singleId != 0) listOf(singleId) else emptyList()
        }

        return Poll(
            id = json.optInt("id"),
            ownerId = json.optInt("owner_id"),
            created = json.optLong("created"),
            question = json.optStringClean("question") ?: "",
            votes = json.optInt("votes", 0),
            answers = answers,
            anonymous = json.optBool("anonymous", false),
            multiple = json.optBool("multiple", false),
            closed = json.optBool("closed", false),
            isBoard = json.optBool("is_board", false),
            canVote = json.optBool("can_vote", false),
            canEdit = json.optBool("can_edit", false),
            canReport = json.optBool("can_report", false),
            canShare = json.optBool("can_share", false),
            answerIds = answerIds,
            endDate = json.optLong("end_date", 0)
        )
    }

    private fun parseGeo(json: JSONObject): Geo {
        val coordinates = json.optStringClean("coordinates")
        val name = json.optStringClean("name") ?: json.optStringClean("title")
        
        var lat = 0.0
        var lon = 0.0
        if (!coordinates.isNullOrBlank()) {
            val parts = coordinates.split(Regex("[, ]+"))
            if (parts.size >= 2) {
                lat = parts[0].toDoubleOrNull() ?: 0.0
                lon = parts[1].toDoubleOrNull() ?: 0.0
            }
        }

        val placeObj = json.opt("place")
        val parsedPlace = when (placeObj) {
            is JSONObject -> parsePlace(placeObj)
            is String -> if (placeObj.isNotBlank() && placeObj.lowercase() != "null") {
                Place(0, placeObj, lat, lon, 0, null, null, null, null)
            } else null
            else -> null
        }

        // Final name resolution: geo.name -> place.title -> geo.title -> default "Место"
        val hasCoords = lat != 0.0 || lon != 0.0
        val resolvedName = name ?: parsedPlace?.title?.takeIf { it.isNotBlank() } ?: if (hasCoords) getString(R.string.geo_place) else null
        
        var finalPlace = if (parsedPlace != null) {
            if (resolvedName != null) parsedPlace.copy(title = resolvedName) else parsedPlace
        } else if (resolvedName != null) {
            Place(0, resolvedName, lat, lon, 0, null, null, null, null)
        } else null

        // Ensure coordinates are injected into place if it has none but geo has them
        if (finalPlace != null && finalPlace.latitude == 0.0 && finalPlace.longitude == 0.0 && hasCoords) {
            finalPlace = finalPlace.copy(latitude = lat, longitude = lon)
        }

        return Geo(
            type = json.optString("type", ""),
            coordinates = coordinates,
            place = finalPlace
        )
    }

    private fun parsePlace(json: JSONObject): Place {
        val cityObj = json.opt("city")
        val city = when (cityObj) {
            is JSONObject -> cityObj.optStringClean("title") ?: cityObj.optStringClean("name")
            is String -> cityObj.takeIf { it.isNotBlank() && it.lowercase() != "null" }
            else -> null
        }

        val countryObj = json.opt("country")
        val country = when (countryObj) {
            is JSONObject -> countryObj.optStringClean("title") ?: countryObj.optStringClean("name")
            is String -> countryObj.takeIf { it.isNotBlank() && it.lowercase() != "null" }
            else -> null
        }

        return Place(
            id = json.optInt("id"),
            title = json.optStringClean("title") 
                ?: json.optStringClean("name") 
                ?: json.optStringClean("place_name")
                ?: "",
            latitude = json.optDouble("latitude", 0.0),
            longitude = json.optDouble("longitude", 0.0),
            created = json.optLong("created"),
            icon = json.optStringClean("icon"),
            country = country,
            city = city,
            address = json.optStringClean("address")
        )
    }

    fun parseDocument(json: JSONObject): Document {
        val preview = json.optJSONObject("preview")
        val photo = preview?.optJSONObject("photo")
        val video = preview?.optJSONObject("video")
        
        val previewUrl = largestPhotoUrl(photo?.optJSONArray("sizes"))
        val previewGifUrl = video?.optUrl("src")

        // Try 'url' first, then 'link'
        val docUrl = json.optUrl("url") ?: json.optUrl("link")

        return Document(
            id = json.optInt("id"),
            ownerId = json.optInt("owner_id"),
            title = json.optStringClean("title") ?: getString(R.string.title_file),
            size = json.optInt("size"),
            ext = json.optString("ext", ""),
            url = docUrl,
            date = json.optLong("date"),
            type = json.optInt("type"),
            previewUrl = previewUrl,
            previewGifUrl = previewGifUrl,
            accessKey = json.optString("access_key").takeIf { it.isNotBlank() }
        )
    }

    fun parseNote(json: JSONObject): Note {
        return Note(
            id = json.optInt("id", json.optInt("nid")),
            ownerId = json.optInt("owner_id", json.optInt("user_id")),
            title = json.optStringClean("title") ?: "",
            text = json.optStringClean("text") ?: json.optStringClean("message") ?: json.optStringClean("body") ?: "",
            date = json.optLong("date"),
            commentsCount = json.optInt("comments"),
            viewUrl = json.optUrl("view_url")
        )
    }

    fun parseNotes(response: JSONObject): NotesResponse {
        val respObj = getResponseObject(response)
        val items = respObj.optJSONArray("items") ?: JSONArray()
        val count = respObj.optInt("count", items.length())
        
        val list = mutableListOf<Note>()
        for (i in 0 until items.length()) {
            list.add(parseNote(items.getJSONObject(i)))
        }
        return NotesResponse(list, count)
    }

    fun largestPhotoUrl(sizes: JSONArray?): String? {
        if (sizes == null) return null
        var bestUrl: String? = null
        var bestScore = -1
        for (i in 0 until sizes.length()) {
            val size = sizes.getJSONObject(i)
            val url = size.optUrl("url") 
                ?: size.optUrl("src") 
                ?: size.optUrl("photo")
                ?: size.optUrl("link")
            
            if (url != null) {
                val w = size.optInt("width", 0)
                val h = size.optInt("height", 0)
                val type = size.optString("type")
                
                val typePriority = when(type) {
                    "w" -> 10000
                    "z" -> 9000
                    "y" -> 8000
                    "x" -> 7000
                    "m" -> 1000
                    "s" -> 100
                    else -> 0
                }
                
                val currentScore = (if (w > 0 && h > 0) w * h else w) + typePriority
                if (currentScore >= bestScore) {
                    bestScore = currentScore
                    bestUrl = url
                }
            }
        }
        return bestUrl
    }

    fun parseStickerPacks(response: JSONObject): List<StickerPack> {
        val items = getResponseItems(response)
        val packs = mutableListOf<StickerPack>()
        for (i in 0 until items.length()) {
            val item = items.optJSONObject(i) ?: continue
            val packId = item.optInt("id", item.optInt("product_id"))
            val title = item.optStringClean("title") ?: item.optStringClean("name") ?: "Стикерпак"
            val iconUrl = item.optUrl("icon_256") ?: item.optUrl("icon_128") ?: item.optUrl("photo_256")
            
            val stickersArray = item.optJSONArray("stickers")
            val stickerItems = mutableListOf<StickerItem>()
            if (stickersArray != null) {
                for (j in 0 until stickersArray.length()) {
                    val st = stickersArray.optJSONObject(j) ?: continue
                    val stickerId = st.optInt("id", st.optInt("sticker_id"))
                    val imagesArray = st.optJSONArray("images") ?: st.optJSONArray("sizes")
                    val url = largestPhotoUrl(imagesArray) 
                        ?: st.optUrl("photo_512")
                        ?: st.optUrl("photo_256")
                        ?: st.optUrl("photo_128")
                        ?: st.optUrl("url")
                        ?: ""
                    val animUrl = st.optUrl("animation_url")
                    if (stickerId != 0 && url.isNotBlank()) {
                        stickerItems.add(StickerItem(stickerId, packId, url, animUrl))
                    }
                }
            }
            packs.add(StickerPack(packId, title, iconUrl, stickerItems))
        }
        return packs
    }
}
