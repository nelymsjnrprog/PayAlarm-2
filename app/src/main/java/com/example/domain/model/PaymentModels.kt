package com.example.domain.model

enum class PayCycle(val label: String, val intervalDays: Int?) {
    DAILY("Daily", 1),
    WEEKLY("Weekly", 7),
    BIWEEKLY("Bi-weekly", 14),
    MONTHLY("Monthly", 30),
    CUSTOM("One-time", null)
}

enum class PaymentStatus(val label: String) {
    UPCOMING("Upcoming"),
    DUE("Due"),
    PAID("Paid")
}

enum class AlarmStatus(val label: String) {
    SCHEDULED("Scheduled"),
    TRIGGERED("Triggered"),
    SNOOZED("Snoozed"),
    CANCELLED("Cancelled")
}

enum class AlarmSoundMode(val label: String, val description: String) {
    SYSTEM_ALARM("System Alarm", "Uses your device's default alarm tone"),
    NOTIFICATION_CHIME("Notification Chime", "Uses a softer default notification chime"),
    SILENT("Silent", "Visual notification only without sound")
}

enum class LeadTimeOption(val label: String, val minutesBefore: Int) {
    AT_DUE_TIME("At due time", 0),
    THIRTY_MIN("30 min before", 30),
    ONE_HOUR("1 hour before", 60),
    ONE_DAY("1 day before", 1440)
}

enum class CurrencyOption(val code: String, val symbol: String, val label: String) {
    USD("USD", "$", "US Dollar ($)"),
    EUR("EUR", "€", "Euro (€)"),
    GBP("GBP", "£", "British Pound (£)"),
    NGN("NGN", "₦", "Nigerian Naira (₦)"),
    GHS("GHS", "₵", "Ghanaian Cedi (₵)"),
    KES("KES", "KSh ", "Kenyan Shilling (KSh)"),
    ZAR("ZAR", "R", "South African Rand (R)"),
    INR("INR", "₹", "Indian Rupee (₹)")
}
