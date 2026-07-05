package com.sipcore.mobile

fun MailAttachmentDto.isCalendarInvite(): Boolean {

    val name = fileName.lowercase()
    val type = contentType.lowercase()

    return name.endsWith(".ics") ||
            type.contains("calendar") ||
            type.contains("text/calendar") ||
            type.contains("application/ics")
}