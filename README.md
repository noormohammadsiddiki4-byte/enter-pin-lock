# ENTER-PIN v1 — সেভ করা ভার্সন (PIN + Fingerprint)

**তারিখ:** ২০২৬-১২-১১
**অবস্থা:** ✅ কাজ করে (স্যারের মতে — PIN আর Fingerprint দুটোই ছিল)

## ফাইল
- `ENTER-PIN.apk` — ইনস্টলযোগ্য APK (৩.৩ MB, signed)
- `ENTER-PIN-v1-source.zip` — সম্পূর্ণ সোর্স কোড
- `app/` — সোর্স ফোল্ডার (Kotlin)

## বৈশিষ্ট্য
- PIN দিয়ে entry (Enter PIN / Wrong PIN / Use PIN)
- Fingerprint prompt ("Tap the eye, or enter PIN")
- Wall-E চোখের অ্যানিমেশন
- App lock + Accessibility Service
- package: `com.noor.wallelock` · versionCode 1 · androidx.biometric 1.1.0

## GitHub repo
- `github.com/AsifMahadi1/enter-pin-lock` (private)
- Release tag: build-24 → `app-signed.apk`

## ⚠️ ইনস্টল করার সময়
- Google Play Protect ব্লক করতে পারে (Accessibility Service-এর কারণে)
- সমাধান: Play Store → Play Protect → Settings → "Scan apps with Play Protect" বন্ধ → ইনস্টল → আবার চালু
- আগের ENTER/WalleLock ইনস্টল থাকলে আগে uninstall করতে হবে

## সোর্স ফাইল
- LockActivity.kt — PIN + fingerprint lock screen
- MainActivity.kt — অ্যাপ লিস্ট, lock/mask toggle
- AppLockService.kt — accessibility service
- Prefs.kt — PIN hash + locked apps storage
- WallEEyeView.kt — Wall-E চোখের ক্যানভাস
- Ui.kt — রঙ ও UI helpers
- NotifBlockService.kt — notification listener
