package com.example.ui

fun l10n(isFa: Boolean, fa: String, en: String): String = if (isFa) fa else en

fun localizeCheckpoint(isFa: Boolean, checkpointFa: String): String {
    if (isFa) return checkpointFa
    return when (checkpointFa) {
        "اتاق خواب — بیداری" -> "Bedroom — Awakening"
        "اتاق خواب — یافتن چراغ‌قوه" -> "Bedroom — Found Flashlight"
        "اتاق خواب — یافتن کلید در" -> "Bedroom — Found Door Key"
        "ورودی راهروی تاریک" -> "Dark Hallway Entrance"
        "راهرو — یافتن کلید کتابخانه" -> "Hallway — Found Library Key"
        "ورودی کتابخانه بزرگ" -> "Grand Library Entrance"
        "کتابخانه — یافتن کلید زیرزمین" -> "Library — Found Basement Key"
        "زیرزمین نمور" -> "Damp Basement"
        "زیرزمین — وصل برق و فرار از ناظر" -> "Basement — Power Restored"
        "ورودی اتاق عروسک‌ها" -> "Doll Room Entrance"
        "اتاق عروسک‌ها — کلید سرسرای خروجی" -> "Doll Room — Grand Foyer Key"
        "سرسرای بزرگ خروجی" -> "Grand Exit Foyer"
        "پایان عمارت — حقیقت نهایی" -> "Manor Ending — Final Truth"
        else -> checkpointFa
    }
}
