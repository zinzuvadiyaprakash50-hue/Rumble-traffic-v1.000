package com.example.model

enum class ModuleCategory(val label: String) {
    CORE("Core Command"),
    AI("AI & Research"),
    NETWORK("Network & Assets"),
    ANALYTICS("Revenue & Reports"),
    SYSTEM("System & Workflows")
}

enum class AppModule(
    val number: Int,
    val title: String,
    val shortTitle: String,
    val category: ModuleCategory,
    val description: String,
    val externalRequirement: String? = null
) {
    MASTER_DASHBOARD(
        1, "Master Dashboard", "Dashboard", ModuleCategory.CORE,
        "Live overview of saved workspace data, system health, and compliance status."
    ),
    AI_CHAT_ASSISTANT(
        2, "AI Chat Assistant", "AI Chat", ModuleCategory.AI,
        "Live Gemini streaming creator assistant supporting English, Hindi, and Gujarati via Firebase AI Logic."
    ),
    ADVANCED_AUTOMATION_MANAGER(
        3, "Advanced Automation Manager", "Automation", ModuleCategory.CORE,
        "Manage compliant local diagnostic and audit jobs with real execution logs."
    ),
    SMART_SEARCH_ENGINE(
        4, "Smart Search Engine", "Smart Search", ModuleCategory.AI,
        "Instant search across all local modules, URLs, proxies, cookies, profiles, and drafts."
    ),
    FIVE_PAGE_URL_MANAGER(
        5, "Five Page URL Manager", "5-Page URLs", ModuleCategory.NETWORK,
        "Organize 5 URL page slots, import rumble.txt files, and run real HTTP reachability checks."
    ),
    WORKER_MANAGER(
        6, "Worker Manager", "Workers", ModuleCategory.SYSTEM,
        "Configure coroutine worker concurrency and inspect real active diagnostic jobs."
    ),
    INTERNATIONAL_COUNTRY_RESEARCH(
        7, "International Country Research", "Country Research", ModuleCategory.AI,
        "Store target market research and stream multilingual Gemini market briefs via Firebase AI Logic.",
        "Live ad-network CPM rate feeds require external analytics API credentials."
    ),
    COUNTRY_ANALYTICS(
        8, "Country Analytics", "Country Stats", ModuleCategory.ANALYTICS,
        "Track and visualize user-entered or imported country performance metrics."
    ),
    PROXY_DIAGNOSTICS(
        9, "Proxy Diagnostics", "Proxy Lab", ModuleCategory.NETWORK,
        "Import s5 proxy.txt or configure API S5 endpoints and run real TCP latency diagnostics.",
        "API S5 remote proxy fetches require your provider API endpoint and API key."
    ),
    USER_AGENT_MANAGER(
        10, "User Agent Manager", "User Agents", ModuleCategory.NETWORK,
        "Import RANDOM UA.txt, inspect browser/OS signatures, and pick active user agents."
    ),
    COOKIE_MANAGER(
        11, "Cookie Manager", "Cookies", ModuleCategory.NETWORK,
        "Import PRIMARY (1).txt, inspect cookie domains safely with masked values, and audit entries."
    ),
    GMAIL_PROFILE_MANAGER(
        12, "Gmail Profile Manager", "Gmail Profiles", ModuleCategory.NETWORK,
        "Track creator workspace email labels and channel roles locally (no raw passwords stored).",
        "Live Gmail/Google account sync requires Google OAuth credentials."
    ),
    AI_CONTENT_STUDIO(
        13, "AI Content Studio", "Content Studio", ModuleCategory.AI,
        "Stream compliant Rumble titles, SEO descriptions, tags, and hooks in EN / HI / GU via Gemini AI."
    ),
    REVENUE_ANALYZER(
        14, "Revenue Analyzer", "Revenue", ModuleCategory.ANALYTICS,
        "Calculate real CPM/RPM earnings from logged view & revenue records with visual trend bars.",
        "Automatic Rumble payout sync requires official platform API credentials."
    ),
    CONTENT_SCHEDULER(
        15, "Content Scheduler", "Scheduler", ModuleCategory.ANALYTICS,
        "Plan publish dates, checklists, and release statuses in your local Room database."
    ),
    AI_REPORT_GENERATOR(
        16, "AI Report Generator", "AI Reports", ModuleCategory.ANALYTICS,
        "Stream Gemini operational reports compiled from your real local workspace metrics."
    ),
    NOTIFICATION_CENTER(
        17, "Notification Center", "Notifications", ModuleCategory.SYSTEM,
        "Real-time audit trail of saved settings, file imports, diagnostics, and errors."
    ),
    SECURITY_CENTER(
        18, "Security Center", "Security", ModuleCategory.SYSTEM,
        "Compliance Guard, credential masking, data hygiene audit, and secure reset controls."
    ),
    SYSTEM_MONITOR(
        19, "System Monitor", "Sys Monitor", ModuleCategory.SYSTEM,
        "Live Android memory, CPU cores, network transport, and local database row telemetry."
    ),
    AUTOMATION_PROFILES(
        20, "Automation Profiles", "Profiles", ModuleCategory.SYSTEM,
        "Save, switch, and manage reusable Easy CPM configuration snapshots."
    ),
    API_CONTROL_CENTER(
        21, "API Control Center", "API Control", ModuleCategory.SYSTEM,
        "Configure external API keys & endpoints securely and run real HTTP connectivity pings.",
        "External provider endpoints require valid third-party API credentials."
    ),
    VISUAL_WORKFLOW_BUILDER(
        22, "Visual Workflow Builder", "Workflows", ModuleCategory.SYSTEM,
        "Build and execute step-by-step compliant diagnostic and reporting pipelines."
    ),
    EASY_CPM_CONFIGURATION(
        23, "EASY CPM Configuration", "Easy CPM", ModuleCategory.CORE,
        "Configure Threads (54), FILE/API S5 Proxy mode, file pickers, API key, Save/Load/Reset/Restart."
    );

    val formattedNumber: String get() = number.toString().padStart(2, '0')
}

enum class AiLanguage(val displayName: String, val nativeLabel: String, val code: String) {
    ENGLISH("English", "English", "en"),
    HINDI("Hindi", "हिन्दी", "hi"),
    GUJARATI("Gujarati", "ગુજરાતી", "gu")
}

enum class ProxyMode(val label: String) {
    FILE("FILE"),
    API_S5("API S5")
}
