# 2FA Authentication Setup Guide

## ✅ Implementation Complete!

Your barangay system now has Two-Factor Authentication (2FA) with email OTP verification!

---

## 📁 Files Created/Modified

### New Files:
1. **OTPService.java** - Manages OTP generation and verification
   - Location: `src/main/java/com/barangay/utils/OTPService.java`
   
2. **EmailService.java** - Handles email sending via SMTP
   - Location: `src/main/java/com/barangay/utils/EmailService.java`
   
3. **OTPVerificationDialog.java** - UI dialog for OTP input
   - Location: `src/main/java/com/barangay/components/OTPVerificationDialog.java`

### Modified Files:
1. **pom.xml** - Added JavaMail dependencies
2. **LoginPage.java** - Integrated 2FA flow
3. **.env** - Added email configuration

---

## 🚀 How It Works

### Login Flow:
1. User enters username (email) and password
2. System authenticates with Supabase
3. **NEW:** System generates 6-digit OTP
4. **NEW:** OTP is sent to user's email
5. **NEW:** User enters OTP in verification dialog
6. **NEW:** System verifies OTP
7. User gains access to the application

### Security Features:
- ✅ OTP expires after 5 minutes
- ✅ OTP is single-use (deleted after verification)
- ✅ Session is terminated if 2FA is not completed
- ✅ Professional HTML email template
- ✅ Resend OTP functionality
- ✅ Real-time countdown timer

---

## ⚙️ Email Configuration Required

### Option 1: Gmail (Recommended for Testing)

1. **Enable 2-Step Verification** on your Gmail account:
   - Go to: https://myaccount.google.com/security
   - Enable "2-Step Verification"

2. **Create an App Password**:
   - Go to: https://myaccount.google.com/apppasswords
   - Select "Mail" and your device
   - Copy the 16-character password

3. **Update `.env` file**:
   ```env
   SMTP_HOST=smtp.gmail.com
   SMTP_PORT=587
   SMTP_USERNAME=your-email@gmail.com
   SMTP_PASSWORD=your-16-char-app-password
   SMTP_FROM_EMAIL=your-email@gmail.com
   SMTP_FROM_NAME=Barangay System
   ```

### Option 2: Outlook/Hotmail

```env
SMTP_HOST=smtp-mail.outlook.com
SMTP_PORT=587
SMTP_USERNAME=your-email@outlook.com
SMTP_PASSWORD=your-password
SMTP_FROM_EMAIL=your-email@outlook.com
SMTP_FROM_NAME=Barangay System
```

### Option 3: SendGrid (Production)

1. Sign up at: https://sendgrid.com
2. Create an API key
3. Update `.env`:
   ```env
   SMTP_HOST=smtp.sendgrid.net
   SMTP_PORT=587
   SMTP_USERNAME=apikey
   SMTP_PASSWORD=your-sendgrid-api-key
   SMTP_FROM_EMAIL=verified-sender@yourdomain.com
   SMTP_FROM_NAME=Barangay System
   ```

---

## 🧪 Testing the 2FA System

### 1. Build the Project

```bash
mvn clean install
```

### 2. Run the Application

```bash
mvn exec:java -Dexec.mainClass="com.barangay.BarangaySystemApp"
```

### 3. Test Login Flow

1. Enter your credentials (email/password)
2. Click "Login"
3. Wait for "Sending code..." message
4. Check your email for the OTP
5. Enter the 6-digit code in the dialog
6. Click "Verify Code"
7. You should be logged in!

### 4. Test Error Cases

- **Invalid OTP**: Enter wrong code → should show error
- **Expired OTP**: Wait 5+ minutes → should show expired message
- **Resend OTP**: Click "Resend Code" → should receive new email
- **Cancel**: Close dialog without entering OTP → should deny access

---

## 📧 Email Template Preview

The OTP email includes:
- Professional header with gradient background
- Clear OTP display in large monospace font
- 5-minute expiration notice
- Security warning
- Branded footer

---

## 🔧 Troubleshooting

### "Email service not configured"
- Check that all SMTP variables are set in `.env`
- Verify no typos in variable names
- Make sure `.env` is in the project root directory

### "Failed to send email: Authentication failed"
- For Gmail: Use App Password, not regular password
- Verify 2-Step Verification is enabled
- Check username/password are correct

### "Failed to send email: Connection refused"
- Check SMTP_HOST and SMTP_PORT are correct
- Verify firewall isn't blocking port 587
- Try port 465 with SSL if 587 doesn't work

### "OTP not received"
- Check spam/junk folder
- Verify email address is correct
- Check email service logs in console

### Email sends but OTP verification fails
- Make sure you're entering the exact 6-digit code
- Check OTP hasn't expired (5 minutes)
- Look at console logs for debugging info

---

## 🎨 UI Features

### OTP Verification Dialog:
- Modern, rounded design matching LoginPage
- 6-digit numeric input with validation
- Real-time countdown timer (5:00 → 0:00)
- Color-coded timer (orange → red when < 1 minute)
- "Verify Code" button (orange, matching theme)
- "Resend Code" button (gray)
- Error messages in red
- Success messages in green
- Auto-focus on input field
- Enter key support

---

## 📊 Console Output

When testing, you'll see helpful console messages:

```
🔐 Generated OTP for user@example.com: 123456 (expires in 5 minutes)
📧 Email Service initialized with SMTP host: smtp.gmail.com
📤 Sending OTP email to: user@example.com
✅ OTP email sent successfully to: user@example.com
✅ Password authentication successful for: user@example.com
📧 OTP sent to: user@example.com
✅ OTP verified successfully for: user@example.com
✅ 2FA verification successful for: user@example.com
```

---

## 🔐 Security Best Practices

1. **Never commit `.env` file** - Already in `.gitignore`
2. **Use App Passwords** - Don't use your main email password
3. **Rotate credentials** - Change SMTP password periodically
4. **Monitor logs** - Check for suspicious login attempts
5. **Use production email service** - SendGrid/AWS SES for production

---

## 📝 Next Steps

1. ✅ Configure email credentials in `.env`
2. ✅ Test the login flow
3. ✅ Verify OTP emails are received
4. ✅ Test all error scenarios
5. ✅ Consider adding rate limiting (prevent spam)
6. ✅ Add logging for security audits

---

## 🎓 For Your Presentation

You can demonstrate:

1. **Security Enhancement** - Show 2FA protecting user accounts
2. **Email Integration** - Display the professional OTP email
3. **User Experience** - Show the smooth verification dialog
4. **Error Handling** - Demonstrate invalid/expired OTP handling
5. **Resend Functionality** - Show users can request new codes

---

## 💡 Optional Enhancements

Consider adding these features later:

1. **SMS OTP** - Use Twilio for SMS-based OTP
2. **Authenticator App** - Support Google Authenticator/Authy
3. **Remember Device** - Skip 2FA for trusted devices
4. **Rate Limiting** - Prevent brute force attacks
5. **Backup Codes** - Generate one-time backup codes
6. **Admin Override** - Allow admins to disable 2FA for users

---

**Your barangay system is now secured with 2FA! 🎉**

Need help? Check the console logs for detailed debugging information.
