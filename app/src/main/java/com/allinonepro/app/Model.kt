package com.allinonepro.app

const val MAX_PER_SECTION = 999
const val APP_VERSION = "1.1.0"

data class AiAccount(
    val id: Int,
    val serviceId: String,
    val label: String,
    val email: String = "",
    val plan: String = "",
    val loginMethod: String = "",
    val notes: String = "",
    val signedIn: Boolean = false,
    val credits: Int? = null,
    val usedCycle: Int = 0,
    val addedAt: Long = 0L,
    val lastChecked: Long = 0L
)

data class ServiceState(
    val atOnce: Int = 0,
    val url: String = "",
    val proxy: String = "",
    val vpnFile: String = "",
    val checks: Int = 0,
    val lastRun: Long = 0L
) {
    fun atOnceFor(def: ServiceDef): Int = if (atOnce > 0) atOnce else def.defaultAtOnce
    fun urlFor(def: ServiceDef): String = url.ifBlank { def.defaultUrl }
}

data class AppSettings(
    val ngrokToken: String = "",
    val ngrokDomain: String = "",
    val connectorPassword: String = "",
    val autoStartConnector: Boolean = true,
    val autoRefreshCredits: Boolean = true,
    val refreshEveryHours: Int = 6,
    val supportWhatsApp: String = ""
)

data class LogEntry(val time: Long, val text: String)

data class ServiceDef(
    val id: String,
    val navLabel: String,
    val title: String,
    val desc: String,
    val emoji: String,
    val tint: Long,
    val atOnceOptions: List<Int>,
    val defaultAtOnce: Int,
    val maxWindows: Int,
    val defaultUrl: String,
    val plans: List<String>,
    val defaultPlan: String,
    val loginMethods: List<String> = emptyList(),
    val warning: String? = null,
    val topCheckAll: Boolean = false,
    val topAddMany: Boolean = false,
    val topAddBrowser: Boolean = false,
    val vpnControls: Boolean = false,
    val usesGoogleFlow: Boolean = false,
    val tracksCredits: Boolean = false,
    val steps: List<Pair<String, String>> = emptyList(),
    val helperOverride: String? = null,
    val urlLabel: String = ""
)

val SERVICES: List<ServiceDef> = listOf(
    ServiceDef(
        id = "googleflow",
        navLabel = "Google Flow",
        title = "Google Flow accounts",
        desc = "Video and image generation · credits, resets and sign-ins",
        emoji = "🎬",
        tint = 0xFF2563EB,
        atOnceOptions = listOf(3, 5, 6, 10, 20, 50),
        defaultAtOnce = 6,
        maxWindows = 6,
        defaultUrl = "https://labs.google/flow",
        plans = listOf("Basic", "Pro", "Ultra", "Other"),
        defaultPlan = "Basic",
        tracksCredits = true,
        urlLabel = "labs.google/flow"
    ),
    ServiceDef(
        id = "muse",
        navLabel = "Muse",
        title = "Muse accounts",
        desc = "Meta's AI agent · Claude talks to Muse on each account",
        emoji = "💬",
        tint = 0xFF7C3AED,
        atOnceOptions = listOf(3, 4, 5, 10, 20, 50),
        defaultAtOnce = 4,
        maxWindows = 4,
        defaultUrl = "https://www.google.com/search?q=Muse+Meta+AI+agent+login",
        plans = listOf("Basic", "Pro", "Other"),
        defaultPlan = "Basic",
        warning = "Muse can act for you in the real world: send email, buy things, book things. Only connect accounts you trust, and never use many accounts for the same person.",
        vpnControls = true,
        urlLabel = "Search for Muse sign-in"
    ),
    ServiceDef(
        id = "chatgpt",
        navLabel = "ChatGPT",
        title = "ChatGPT accounts",
        desc = "Chat, images and answers · Claude uses ChatGPT on each account",
        emoji = "✨",
        tint = 0xFF10A37F,
        atOnceOptions = listOf(3, 5, 10, 20, 50),
        defaultAtOnce = 3,
        maxWindows = 3,
        defaultUrl = "https://chatgpt.com/",
        plans = listOf("Free", "Plus", "Pro", "Team", "Business", "Other"),
        defaultPlan = "Free",
        warning = "Using ChatGPT through automation may go against OpenAI's terms. Claude is told never to change settings or buy anything.",
        urlLabel = "chatgpt.com"
    ),
    ServiceDef(
        id = "gemini",
        navLabel = "Gemini",
        title = "Gemini accounts",
        desc = "Google's AI chat, images and research · runs inside your Google Flow browsers",
        emoji = "✦",
        tint = 0xFF4285F4,
        atOnceOptions = listOf(3, 5, 6, 10, 20, 50),
        defaultAtOnce = 3,
        maxWindows = 6,
        defaultUrl = "https://gemini.google.com/",
        plans = listOf("Basic", "Pro", "Ultra", "Other"),
        defaultPlan = "Basic",
        warning = "Gemini uses your Google Flow accounts (the same browser profiles). Add accounts in Google Flow — any account signed in to Google works here. Claude is told never to change Google settings.",
        usesGoogleFlow = true,
        helperOverride = "Gemini runs in your Google Flow browsers, so these are the Google Flow settings. At most 6 Chrome windows stay open; the oldest one closes when Claude opens another.",
        urlLabel = "gemini.google.com"
    ),
    ServiceDef(
        id = "metaai",
        navLabel = "Meta AI",
        title = "Meta AI accounts",
        desc = "Chat, images and short videos · Claude uses Meta AI on each account",
        emoji = "∞",
        tint = 0xFF0866FF,
        atOnceOptions = listOf(3, 5, 10, 20, 50),
        defaultAtOnce = 3,
        maxWindows = 3,
        defaultUrl = "https://www.meta.ai/",
        plans = listOf("Free", "Plus", "Other"),
        defaultPlan = "Free",
        loginMethods = listOf("Facebook", "Instagram", "Meta account"),
        warning = "Meta AI (meta.ai) logs in with Facebook, Instagram or a Meta account. Claude is told never to change settings.",
        urlLabel = "meta.ai"
    ),
    ServiceDef(
        id = "fbinsta",
        navLabel = "Facebook & Insta",
        title = "Facebook & Instagram",
        desc = "Pages and Instagram accounts · reels, photos, videos and stories",
        emoji = "📷",
        tint = 0xFFE1306C,
        atOnceOptions = listOf(3, 5, 10, 20, 50),
        defaultAtOnce = 3,
        maxWindows = 6,
        defaultUrl = "https://www.facebook.com/login/",
        plans = listOf("Personal", "Page", "Business", "Creator", "Other"),
        defaultPlan = "Personal",
        loginMethods = listOf("Facebook", "Instagram"),
        warning = "Use only your own accounts and your own pages, reels and photos. Posting from one device can get accounts checked or blocked, so keep a sensible gap before publishing.",
        topCheckAll = true,
        topAddBrowser = true,
        steps = listOf(
            "One browser per Facebook ID" to "Add an account, then sign in to Facebook (and to Instagram too if you use it).",
            "Its own VPN" to "Give each browser its own connection so every account opens with its own internet."
        ),
        urlLabel = "facebook.com/login"
    ),
    ServiceDef(
        id = "ai33",
        navLabel = "AI33 Pro voice",
        title = "AI33 Pro voice accounts",
        desc = "Text-to-speech voice-overs · in the browser or through the API (where supported)",
        emoji = "🎙",
        tint = 0xFFF97316,
        atOnceOptions = listOf(3, 5, 10, 20, 50),
        defaultAtOnce = 3,
        maxWindows = 3,
        defaultUrl = "https://ai33.pro/",
        plans = listOf("Free", "Pro", "Other"),
        defaultPlan = "Free",
        warning = "Making a voice-over spends that account's AI33 credits. Check the remaining credits before asking for a long script.",
        urlLabel = "ai33.pro"
    ),
    ServiceDef(
        id = "elevenlabs",
        navLabel = "ElevenLabs",
        title = "ElevenLabs voice accounts",
        desc = "Text-to-speech voice-overs · in the browser or through the API",
        emoji = "🔊",
        tint = 0xFFEA580C,
        atOnceOptions = listOf(3, 5, 10, 20, 50),
        defaultAtOnce = 3,
        maxWindows = 3,
        defaultUrl = "https://elevenlabs.io/app/sign-in",
        plans = listOf("Free", "Starter", "Creator", "Pro", "Business", "Other"),
        defaultPlan = "Free",
        warning = "Making a voice-over spends that account's ElevenLabs characters. Check the remaining quota before a long script — your draft is never lost.",
        topCheckAll = true,
        topAddMany = true,
        urlLabel = "elevenlabs.io"
    ),
    ServiceDef(
        id = "flowmusic",
        navLabel = "Flow Music",
        title = "Flow Music accounts",
        desc = "Music generation · Claude makes music with Flow Music on each account",
        emoji = "🎵",
        tint = 0xFFDB2777,
        atOnceOptions = listOf(3, 5, 6, 10, 20, 50),
        defaultAtOnce = 3,
        maxWindows = 6,
        defaultUrl = "https://www.google.com/search?q=Google+Flow+Music",
        plans = listOf("Basic", "Pro", "Other"),
        defaultPlan = "Basic",
        urlLabel = "Search for Flow Music"
    ),
    ServiceDef(
        id = "hark",
        navLabel = "Hark",
        title = "Hark accounts",
        desc = "Hark Pro personal assistant · Claude chats with Hark for you",
        emoji = "🛡",
        tint = 0xFF0EA5E9,
        atOnceOptions = listOf(3, 5, 10, 20, 50),
        defaultAtOnce = 3,
        maxWindows = 3,
        defaultUrl = "https://hark.com/",
        plans = listOf("Free", "Pro", "Other"),
        defaultPlan = "Free",
        warning = "Hark Pro (hark.com) can buy, book and send messages for you. Claude tells you what it will do and waits for your yes.",
        vpnControls = true,
        urlLabel = "hark.com"
    )
)

fun serviceById(id: String): ServiceDef? = SERVICES.firstOrNull { it.id == id }
