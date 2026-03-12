# 2FA Authentication - Quick Start

## ✅ Implementation Complete!

I've successfully added Two-Factor Authentication (2FA) to your barangay system login!

---

## 📋 What Was Added

### 1. **OTP Service** (`OTPService.java`)
- Generates secure 6-digit OTPs
- Stores OTPs in memory with 5-minute expiration
- Thread-safe implementation
- Automatic cleanup of expired codes

### 2. **Email Service** (`EmailService.java`)
- Sends professional HTML emails via SMTP
- Configurable through `.env` file
- Beautiful email template with your branding
- Error handling and logging

### 3. **OTP Verification Dialog** (`OTPVerificationDialog.java`)
- Modern UI matching your LoginPage design
- 6-digit input with validation
- Countdown timer (5 minutes)
- Resend OTP functionality
- Error/success messages

### 4. **Updated Login Flow** (`LoginPage.java`)
- Integrated 2FA after password authentication
- Sends OTP email automatically
- Shows verification dialog
- Denies access if OTP not verified

---

## ⚡ Quick Setup (3 Steps)

### Step 1: Configure Email in `.env`

Open `.env` file and replace these values:

```env
SMTP_USERNAME=your-email@gmail.com
SMTP_PASSWORD=your-gmail-app-password
SMTP_FROM_EMAIL=your-email@gmail.com
```

**To get Gmail App Password:**
1. Go to: https://myaccount.google.com/apppasswords
2. Create new app password
3. Copy the 16-character code
4. Paste it as `SMTP_PASSWORD`

### Step 2: Build the Project

```bash
mvn clean install
```

### Step 3: Run and Test

```bash
mvn exec:java -Dexec.mainClass="com.barangay.BarangaySystemApp"
```

Then try logging in - you'll receive an OTP email!

---

## 🎯 How It Works

```
User Login Attempt
      ↓
Password Authentication (Supabase)
      ↓
✅ Success → Generate 6-digit OTP
      ↓
📧 Send OTP to user's email
      ↓
🔐 Show OTP verification dialog
      ↓
User enters OTP
      ↓
✅ Verify OTP → Grant Access
❌ Invalid/Expired → Deny Access
```

---

## 📧 Email Preview

Your users will receive a beautiful email like this:

```
━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━
    Barangay System
    Two-Factor Authentication
━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━

Your Login Verification Code

We've sent a 6-digit code to complete
your login:

    ┌─────────────────┐
    │   1 2 3 4 5 6   │
    └─────────────────┘

⏰ This code expires in 5 minutes.

If you didn't attempt to log in,
please ignore this email.
━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━
```

---

## 🔒 Security Features

✅ **OTP Expiration** - Codes expire after 5 minutes
✅ **Single-Use** - OTPs deleted after verification
✅ **Session Protection** - User logged out if 2FA fails
✅ **Secure Storage** - Thread-safe in-memory storage
✅ **Email Encryption** - TLS/STARTTLS support

---

## 🐛 Troubleshooting

### Email not sending?
1. Check `.env` has correct email/password
2. For Gmail, use App Password (not regular password)
3. Enable 2-Step Verification on Gmail
4. Check console for error messages

### OTP not working?
1. Make sure you enter the exact 6-digit code
2. Check code hasn't expired (5 minutes)
3. Try clicking "Resend Code"

### Build errors?
1. Make sure Maven dependencies are installed
2. Run `mvn clean install`
3. Check Java version is 11 or higher

---

## 📚 Full Documentation

See `2FA_SETUP_GUIDE.md` for complete documentation including:
- Detailed configuration options
- Alternative email providers (Outlook, SendGrid)
- Testing procedures
- Security best practices
- Optional enhancements

---

## 🎉 You're Done!

Just configure your email in `.env` and you're ready to go!

**Need help?** Check the console logs - they show detailed information about each step of the 2FA process.
