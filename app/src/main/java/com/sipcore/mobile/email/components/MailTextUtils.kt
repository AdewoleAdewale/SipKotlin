package com.sipcore.mobile

fun cleanMailText(value: String?): String {
    if (value.isNullOrBlank()) return ""
    var text = value
    text = text.replace(Regex("(?s)<!--.*?-->"), " ")
    text = text.replace(Regex("(?is)<script[^>]*>.*?</script>"), " ")
    text = text.replace(Regex("(?is)<style[^>]*>.*?</style>"), " ")
    text = text.replace(Regex("(?is)<br\\s*/?>"), "\n")
    text = text.replace(Regex("(?is)</p>"), "\n\n")
    text = text.replace(Regex("(?is)<[^>]+>"), " ")
    text = text
        .replace("&nbsp;", " ")
        .replace("&amp;", "&")
        .replace("&lt;", "<")
        .replace("&gt;", ">")
        .replace("&quot;", "\"")
        .replace("&#39;", "'")
    text = text.replace(Regex("[\\u0000-\\u001F\\u007F]"), " ")
    text = text.replace(Regex("[ \\t\\x0B\\f\\r]+"), " ")
    text = text.replace(Regex("\\n\\s+"), "\n")
    text = text.replace(Regex("\\n{3,}"), "\n\n")
    return text.trim()
}

fun buildEnterpriseHtmlBody(
    body: String,
    bold: Boolean,
    italic: Boolean,
    underline: Boolean,
    bullets: Boolean,
    numbered: Boolean,
    align: String,
    textColor: String,
    signatureEnabled: Boolean,
    senderEmail: String
): String {
    var safe = body.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;")
    safe = when {
        bullets -> safe.lines().filter { it.isNotBlank() }.joinToString("") { "<li>$it</li>" }.let { "<ul>$it</ul>" }
        numbered -> safe.lines().filter { it.isNotBlank() }.joinToString("") { "<li>$it</li>" }.let { "<ol>$it</ol>" }
        else -> safe.replace("\n", "<br/>")
    }
    if (underline) safe = "<u>$safe</u>"
    if (italic) safe = "<i>$safe</i>"
    if (bold) safe = "<b>$safe</b>"
    val color = when (textColor) { "Blue" -> "#0B5FFF"; "Red" -> "#D32F2F"; else -> "#1F2937" }
    val alignment = align.lowercase()
    val signature = if (signatureEnabled) """
        <br/><br/>
        <div style="border-top:1px solid #ddd;padding-top:10px;color:#555;">
            Sent from SIPCore Mail<br/>$senderEmail
        </div>
    """.trimIndent() else ""
    return """
        <div style="font-family:Arial,sans-serif;font-size:14px;line-height:1.6;text-align:$alignment;color:$color;">
            $safe
            $signature
        </div>
    """.trimIndent()
}

fun applyMailTemplate(template: String, currentBody: String): String {
    if (template == "None") return currentBody
    val templateText = when (template) {
        "Follow Up" -> "Hello,\n\nI am following up on our previous conversation.\n\n"
        "Meeting" -> "Hello,\n\nPlease find below the details for our meeting.\n\n"
        "Support" -> "Hello,\n\nThank you for contacting support. We are reviewing your request.\n\n"
        "Sales" -> "Hello,\n\nThank you for your interest. Please find more details below.\n\n"
        else -> ""
    }
    return templateText + currentBody
}
