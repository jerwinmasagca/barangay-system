# Supabase REST API Integration Guide

## ✅ Setup Complete!

Your Maven project is now ready to connect to Supabase via REST API!

---

## 📁 Files Created

1. **SupabaseClient.java** - Main utility class for database operations
   - Location: `src/main/java/com/barangay/utils/SupabaseClient.java`
   
2. **SupabaseExample.java** - Example usage and testing
   - Location: `src/main/java/com/barangay/utils/SupabaseExample.java`

---

## 🚀 How to Use

### 1. Get Client Instance (Singleton)

```java
import com.barangay.utils.SupabaseClient;
import com.google.gson.JsonArray;
import com.google.gson.JsonObject;

SupabaseClient supabase = SupabaseClient.getInstance();
```

### 2. Test Connection

```java
if (supabase.testConnection()) {
    System.out.println("Connected to Supabase!");
}
```

### 3. SELECT - Fetch Data

```java
// Get all records
JsonArray allUsers = supabase.select("users", "*", null);

// Get specific columns
JsonArray names = supabase.select("users", "id,name,email", null);

// Get with filter
JsonArray activeUsers = supabase.select("users", "*", "status=eq.active");
JsonArray userById = supabase.select("users", "*", "id=eq.1");
```

### 4. INSERT - Add New Record

```java
// Single record
JsonObject newUser = new JsonObject();
newUser.addProperty("name", "Jose Rizal");
newUser.addProperty("email", "jose@example.com");
newUser.addProperty("role", "resident");

JsonArray inserted = supabase.insert("users", newUser);
```

### 5. UPDATE - Modify Record

```java
JsonObject updateData = new JsonObject();
updateData.addProperty("status", "approved");

JsonArray updated = supabase.update("users", "id=eq.1", updateData);
```

### 6. DELETE - Remove Record

```java
boolean deleted = supabase.delete("users", "id=eq.999");
```

---

## 🎯 Filter Syntax

Supabase uses PostgREST filter syntax:

| Filter | Example | Description |
|--------|---------|-------------|
| `eq` | `id=eq.1` | Equals |
| `neq` | `status=neq.pending` | Not equals |
| `gt` | `age=gt.18` | Greater than |
| `gte` | `age=gte.18` | Greater than or equal |
| `lt` | `age=lt.65` | Less than |
| `lte` | `age=lte.65` | Less than or equal |
| `like` | `name=like.*John*` | Pattern matching |
| `ilike` | `email=ilike.*@gmail.com` | Case-insensitive pattern |
| `is` | `deleted=is.null` | Is null |
| `in` | `status=in.(active,pending)` | In list |

---

## 🧪 Testing Your Connection

### Option 1: Run the Example Class

```bash
# Compile and run the example
mvn compile exec:java -Dexec.mainClass="com.barangay.utils.SupabaseExample"
```

### Option 2: Add to Your Existing Code

In any of your page classes (e.g., `LoginPage.java`):

```java
import com.barangay.utils.SupabaseClient;

public class LoginPage extends JPanel {
    
    public LoginPage() {
        // Test Supabase connection on page load
        try {
            SupabaseClient supabase = SupabaseClient.getInstance();
            if (supabase.testConnection()) {
                System.out.println("✅ Supabase connected!");
            }
        } catch (Exception e) {
            System.err.println("❌ Supabase connection failed: " + e.getMessage());
        }
        
        // ... rest of your code
    }
}
```

---

## 📊 Example: Using in ApprovalPage

```java
import com.barangay.utils.SupabaseClient;
import com.google.gson.JsonArray;
import com.google.gson.JsonObject;

private void approveRequest(int row) {
    String name = table.getModel().getValueAt(row, 0).toString();
    
    try {
        SupabaseClient supabase = SupabaseClient.getInstance();
        
        // Update user status in Supabase
        JsonObject updateData = new JsonObject();
        updateData.addProperty("status", "approved");
        updateData.addProperty("approved_at", java.time.LocalDateTime.now().toString());
        
        JsonArray result = supabase.update("users", "name=eq." + name, updateData);
        
        if (result.size() > 0) {
            showApproveSuccessModal();
        }
    } catch (Exception e) {
        JOptionPane.showMessageDialog(null, 
            "Failed to update database: " + e.getMessage(),
            "Error", 
            JOptionPane.ERROR_MESSAGE);
    }
}
```

---

## 🔐 Security Features

✅ **Credentials in `.env`** - Not hardcoded in source code
✅ **`.gitignore` configured** - Credentials won't be committed to Git
✅ **Singleton pattern** - Only one connection instance
✅ **Timeout settings** - 30 seconds for all operations

---

## 🎓 For Your IAS Presentation

You can demonstrate:

1. **Security** - Show that credentials are in `.env` file
2. **Connection** - Run the test connection
3. **CRUD Operations** - Show SELECT, INSERT, UPDATE, DELETE
4. **Real-time Updates** - Approve/decline users and see database changes
5. **Error Handling** - Show graceful error messages

---

## 📝 Next Steps

1. ✅ Test the connection: Run `SupabaseExample.java`
2. ✅ Create tables in Supabase dashboard (if not exists)
3. ✅ Integrate into your existing pages
4. ✅ Test CRUD operations

---

## ❓ Common Issues

### "Supabase credentials not found"
- Make sure `.env` file is in the project root directory
- Check that `SUPABASE_URL` and `SUPABASE_ANON_KEY` are set

### "Table does not exist"
- Create the table in your Supabase dashboard first
- Enable Row Level Security (RLS) policies if needed

### "Request failed: 401"
- Check that your `SUPABASE_ANON_KEY` is correct
- Verify API key hasn't expired

---

**Your project is now connected to Supabase! 🎉**
