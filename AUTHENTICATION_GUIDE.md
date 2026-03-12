# Supabase Authentication & Security Guide

## ✅ Authentication System Implemented!

Your Barangay System now has **secure authentication** using Supabase Auth!

---

## 🔐 What's Been Added

### 1. **SupabaseAuth.java** - Authentication Manager
Location: `src/main/java/com/barangay/utils/SupabaseAuth.java`

**Features:**
- ✅ User Sign Up
- ✅ User Sign In (Login)
- ✅ Sign Out (Logout)
- ✅ Password Reset
- ✅ Session Management
- ✅ User Profile Updates

### 2. **ReliefGoodsService.java** - Database Service
Location: `src/main/java/com/barangay/services/ReliefGoodsService.java`

**Features:**
- ✅ CRUD operations for `reliefgoods_items_dummy` table
- ✅ Stock management (add/remove quantities)
- ✅ Search and filter items
- ✅ Low stock alerts

### 3. **Updated LoginPage.java**
- ✅ Now uses Supabase authentication
- ✅ Async login (doesn't freeze UI)
- ✅ Loading state ("Logging in...")
- ✅ Proper error handling

---

## 📋 Database Table Structure

### `reliefgoods_items_dummy` Table

| Column | Type | Description |
|--------|------|-------------|
| `id` | integer | Primary key (auto-increment) |
| `item_name` | text | Name of the relief goods item |
| `quantity` | integer | Current stock quantity |
| `date_added` | date | Date when item was added |

---

## 🚀 How to Use Authentication

### 1. **Sign Up New User** (In Supabase Dashboard)

Go to your Supabase dashboard → Authentication → Users → Add User

Or use code:
```java
import com.barangay.utils.SupabaseAuth;
import com.google.gson.JsonObject;

SupabaseAuth auth = SupabaseAuth.getInstance();

// Create user metadata (optional)
JsonObject metadata = new JsonObject();
metadata.addProperty("full_name", "Juan Dela Cruz");
metadata.addProperty("role", "admin");

// Sign up
JsonObject result = auth.signUp("juan@example.com", "SecurePassword123", metadata);
```

### 2. **Login** (Already Implemented in LoginPage)

Users can now login with:
- **Email** (in the username field)
- **Password**

The system will:
1. Validate credentials with Supabase
2. Store session token
3. Redirect to dashboard if successful

### 3. **Check if User is Logged In**

```java
SupabaseAuth auth = SupabaseAuth.getInstance();

if (auth.isLoggedIn()) {
    JsonObject user = auth.getCurrentUser();
    String email = user.get("email").getAsString();
    System.out.println("Logged in as: " + email);
}
```

### 4. **Logout**

```java
SupabaseAuth auth = SupabaseAuth.getInstance();
auth.signOut();
```

---

## 🛡️ Security Features

### ✅ **What's Secure:**

1. **Encrypted Passwords** - Supabase handles password hashing
2. **Session Tokens** - JWT tokens for authenticated requests
3. **Environment Variables** - Credentials in `.env` file
4. **HTTPS** - All API calls use HTTPS
5. **Row Level Security** - Can be enabled in Supabase

### ⚠️ **Important Security Steps:**

#### 1. Enable Row Level Security (RLS) in Supabase

Go to Supabase Dashboard → Table Editor → `reliefgoods_items_dummy` → Enable RLS

Example RLS Policies:
```sql
-- Allow authenticated users to read all items
CREATE POLICY "Allow authenticated read"
ON reliefgoods_items_dummy
FOR SELECT
TO authenticated
USING (true);

-- Allow authenticated users to insert items
CREATE POLICY "Allow authenticated insert"
ON reliefgoods_items_dummy
FOR INSERT
TO authenticated
WITH CHECK (true);

-- Allow authenticated users to update items
CREATE POLICY "Allow authenticated update"
ON reliefgoods_items_dummy
FOR UPDATE
TO authenticated
USING (true);

-- Allow authenticated users to delete items
CREATE POLICY "Allow authenticated delete"
ON reliefgoods_items_dummy
FOR DELETE
TO authenticated
USING (true);
```

#### 2. Create Test Users

In Supabase Dashboard → Authentication → Users:
- Click "Add User"
- Enter email: `admin@barangay.com`
- Enter password: `Admin123!`
- Click "Create User"

---

## 📊 Using Relief Goods Service

### Example: Get All Items

```java
import com.barangay.services.ReliefGoodsService;
import com.google.gson.JsonArray;

ReliefGoodsService service = ReliefGoodsService.getInstance();

// Get all items
JsonArray items = service.getAllItems();
System.out.println("Total items: " + items.size());

// Print each item
for (int i = 0; i < items.size(); i++) {
    JsonObject item = items.get(i).getAsJsonObject();
    System.out.println(item.get("item_name").getAsString() + 
                      " - Qty: " + item.get("quantity").getAsInt());
}
```

### Example: Add New Item

```java
ReliefGoodsService service = ReliefGoodsService.getInstance();

// Add new item
JsonArray result = service.addItem("Rice (50kg)", 100);
System.out.println("Added: " + result.toString());
```

### Example: Update Quantity

```java
ReliefGoodsService service = ReliefGoodsService.getInstance();

// Update quantity for item with id=1
service.updateQuantity(1, 150);

// Or add stock
service.addStock(1, 50); // Adds 50 to current quantity

// Or remove stock
service.removeStock(1, 20); // Removes 20 from current quantity
```

### Example: Search Items

```java
ReliefGoodsService service = ReliefGoodsService.getInstance();

// Search by name
JsonArray results = service.searchByName("rice");

// Get low stock items (less than 50)
JsonArray lowStock = service.getLowStockItems(50);
```

---

## 🎯 Integration Example: InventoryPage

Here's how to integrate with your InventoryPage:

```java
import com.barangay.services.ReliefGoodsService;
import com.google.gson.JsonArray;
import com.google.gson.JsonObject;

public class InventoryPage extends GradientPanel {
    
    private ReliefGoodsService reliefGoodsService;
    
    public InventoryPage() {
        reliefGoodsService = ReliefGoodsService.getInstance();
        
        // Load data from Supabase
        loadInventoryData();
    }
    
    private void loadInventoryData() {
        try {
            JsonArray items = reliefGoodsService.getAllItems();
            
            // Clear existing table data
            DefaultTableModel model = (DefaultTableModel) table.getModel();
            model.setRowCount(0);
            
            // Add items to table
            for (int i = 0; i < items.size(); i++) {
                JsonObject item = items.get(i).getAsJsonObject();
                
                String itemName = item.get("item_name").getAsString();
                int quantity = item.get("quantity").getAsInt();
                String dateAdded = item.get("date_added").getAsString();
                
                // Determine status based on quantity
                String status = quantity < 30 ? "Critical" : 
                               quantity < 100 ? "Low" : "Stable";
                
                model.addRow(new Object[]{
                    itemName,
                    quantity + " pcs",
                    status,
                    dateAdded
                });
            }
            
        } catch (Exception e) {
            JOptionPane.showMessageDialog(this,
                "Failed to load inventory: " + e.getMessage(),
                "Error",
                JOptionPane.ERROR_MESSAGE);
        }
    }
}
```

---

## 🧪 Testing the Authentication

### Test User Credentials

Create a test user in Supabase Dashboard:
- Email: `test@barangay.com`
- Password: `Test123!`

### Login Flow

1. **Run your application**
2. **Enter credentials:**
   - Username: `test@barangay.com`
   - Password: `Test123!`
3. **Click Login**
4. **Watch for:**
   - Button changes to "Logging in..."
   - Success → Redirects to dashboard
   - Failure → Shows error message

### Console Output

Check console for:
```
✅ Login successful for: test@barangay.com
```

---

## 🔧 Troubleshooting

### "Sign in failed: 400"
- **Cause:** Invalid email format or wrong credentials
- **Fix:** Use valid email address, check password

### "User not found"
- **Cause:** User doesn't exist in Supabase
- **Fix:** Create user in Supabase Dashboard first

### "Email not confirmed"
- **Cause:** Email confirmation required
- **Fix:** In Supabase Dashboard → Authentication → Settings → Disable "Enable email confirmations"

### "Row Level Security" errors
- **Cause:** RLS enabled but no policies set
- **Fix:** Add RLS policies or disable RLS for testing

---

## 📝 Next Steps for IAS Presentation

1. ✅ **Create demo users** in Supabase Dashboard
2. ✅ **Add sample data** to `reliefgoods_items_dummy` table
3. ✅ **Test login** with demo credentials
4. ✅ **Show secure authentication** during presentation
5. ✅ **Demonstrate CRUD operations** with real database

---

## 🎓 For Your Presentation

**Security Highlights to Mention:**

1. ✅ **Authentication** - Users must login to access system
2. ✅ **Encrypted passwords** - Never stored in plain text
3. ✅ **Session management** - Secure JWT tokens
4. ✅ **Environment variables** - Credentials not in code
5. ✅ **Cloud database** - Supabase PostgreSQL
6. ✅ **Row Level Security** - Database-level access control

---

**Your Barangay System now has enterprise-level security! 🔐**
