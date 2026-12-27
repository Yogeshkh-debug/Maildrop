package com.example.domain

enum class InboxPurpose(
    val id: String,
    val title: String,
    val shortLabel: String,
    val usernamePrefix: String,
    val defaultExpiryHours: Int,
    val tip: String
) {
    GENERAL(
        id = "general",
        title = "General Sign-up",
        shortLabel = "General",
        usernamePrefix = "drop",
        defaultExpiryHours = 24,
        tip = "Balanced 24-hour disposable inbox for everyday sign-ups."
    ),
    SHOPPING(
        id = "shopping",
        title = "Shopping & Deals",
        shortLabel = "Shopping",
        usernamePrefix = "shop",
        defaultExpiryHours = 168,
        tip = "Lasts 7 days so receipts, order updates, and promo codes arrive safely."
    ),
    NEWSLETTERS(
        id = "newsletters",
        title = "Newsletters & Blogs",
        shortLabel = "News",
        usernamePrefix = "read",
        defaultExpiryHours = 0,
        tip = "No auto-destruct timer so ongoing reading digests stay organized."
    ),
    DOWNLOADS(
        id = "downloads",
        title = "One-Time Downloads",
        shortLabel = "Download",
        usernamePrefix = "file",
        defaultExpiryHours = 1,
        tip = "Auto-expires in 1 hour after grabbing a PDF, asset, or link."
    ),
    DEV_TESTING(
        id = "dev_testing",
        title = "Dev, QA & AI Sandbox",
        shortLabel = "Dev / AI",
        usernamePrefix = "dev",
        defaultExpiryHours = 168,
        tip = "Great for testing sign-up flows, sandboxes, and API developer portals."
    ),
    SOCIAL(
        id = "social",
        title = "Forums & Communities",
        shortLabel = "Social",
        usernamePrefix = "club",
        defaultExpiryHours = 24,
        tip = "Keeps community notifications separate from your personal inbox."
    ),
    EVENTS(
        id = "events",
        title = "Webinars & Events",
        shortLabel = "Events",
        usernamePrefix = "pass",
        defaultExpiryHours = 168,
        tip = "Stays active 7 days for tickets, reminders, and follow-up links."
    )
}
