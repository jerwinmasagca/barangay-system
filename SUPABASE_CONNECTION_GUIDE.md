# 🚀 Supabase Database Connection Guide

## ✅ Step 1: Environment Variables Updated

Your `.env` file has been updated with the new Supabase credentials:
- **URL**: `https://ypkbnwbxmnnptypxiaoa.supabase.co`
- **Anon Key**: Updated ✓

## 📊 Step 2: Set Up Database Tables

### Option A: Using Supabase Dashboard (Recommended)

1. **Go to your Supabase Dashboard**
   - Visit: https://app.supabase.com/project/ypkbnwbxmnnptypxiaoa

2. **Open SQL Editor**
   - Click on "SQL Editor" in the left sidebar
   - Click "New Query"

3. **Run the Setup Script**
   - Open the file: `database_setup.sql`
   - Copy ALL the contents
   - Paste into the Supabase SQL Editor
   - Click "Run" or press `Ctrl+Enter`

4. **Verify Tables Created**
   - Go to "Table Editor" in the left sidebar
   - You should see these tables:
     - ✓ users
     - ✓ reliefgoods_items
     - ✓ donations
     - ✓ residents
     - ✓ disaster_reports
     - ✓ announcements
     - ✓ resident_suggestions
     - ✓ relief_distribution
     - ✓ family_registrations

### Option B: Using Supabase CLI (Advanced)

```bash
# Install Supabase CLI
npm install -g supabase

# Login to Supabase
supabase login

# Link to your project
supabase link --project-ref ypkbnwbxmnnptypxiaoa

# Run migrations
supabase db push
```

## 🔐 Step 3: Configure Authentication

### Enable Email Authentication

1. Go to **Authentication** → **Providers** in Supabase Dashboard
2. Enable **Email** provider
3. Configure email templates (optional)

### Set Up Row Level Security (RLS)

The SQL script already includes RLS policies, but you may want to customize them:

1. Go to **Authentication** → **Policies**
2. Review the policies for each table
3. Adjust based on your security requirements

**Current RLS Setup:**
- ✓ Authenticated users can read all data
- ✓ Authenticated users can insert/update most tables
- ✓ You may want to add role-based restrictions (admin vs staff vs resident)

## 🧪 Step 4: Test the Connection

### Test from Your Application

Run your application and check the console:

```bash
# Using Maven
mvn clean compile exec:java -Dexec.mainClass="com.barangay.BarangaySystemApp"

# Or using your run script
./run.bat  # Windows
./run.sh   # Linux/Mac
```

Look for these messages in the console:
- ✅ `Supabase connected!`
- ✅ `Connection test successful`

### Test Using SupabaseClient

The application already has `SupabaseClient.java` configured. It will:
1. Load credentials from `.env`
2. Connect to your Supabase database
3. Provide CRUD operations for all tables

### Quick Test Example

You can test the connection by running:

```java
// This is already implemented in your LoginPage.java
SupabaseClient supabase = SupabaseClient.getInstance();
if (supabase.testConnection()) {
    System.out.println("✅ Connected to Supabase!");
}
```

## 📋 Step 5: Migrate Existing Data (If Any)

If you have existing data in a local database, you'll need to migrate it:

### For MySQL/Local Database:

1. **Export your current data**
   ```sql
   -- Export from your current database
   SELECT * FROM your_table INTO OUTFILE 'data.csv';
   ```

2. **Import to Supabase**
   - Go to Table Editor in Supabase
   - Click on a table → "Insert" → "Import CSV"
   - Upload your CSV file

### For Manual Migration:

Use the existing service classes:
- `ReliefGoodsService.java` - Already configured for Supabase
- Create similar services for other tables

## 🔧 Step 6: Update Your Code (Already Done!)

Your application is already configured to use Supabase:

### ✅ Files Already Set Up:
1. **SupabaseClient.java** - Main database client
2. **SupabaseAuth.java** - Authentication handler
3. **ReliefGoodsService.java** - Relief goods CRUD operations
4. **LoginPage.java** - Uses Supabase authentication

### 📝 Create Additional Service Classes:

You may want to create service classes for other tables:

```java
// Example: DonationsService.java
public class DonationsService {
    private SupabaseClient supabase = SupabaseClient.getInstance();
    
    public JsonArray getAllDonations() throws IOException {
        return supabase.select("donations", "*", null);
    }
    
    public JsonArray addDonation(String donorName, String item, int quantity) {
        JsonObject donation = new JsonObject();
        donation.addProperty("donor_name", donorName);
        donation.addProperty("item_name", item);
        donation.addProperty("quantity", quantity);
        return supabase.insert("donations", donation);
    }
}
```

## 🎯 Step 7: Common Operations

### SELECT - Fetch Data
```java
SupabaseClient supabase = SupabaseClient.getInstance();

// Get all items
JsonArray items = supabase.select("reliefgoods_items", "*", null);

// Get with filter
JsonArray lowStock = supabase.select("reliefgoods_items", "*", "quantity=lt.10");

// Get specific columns
JsonArray names = supabase.select("residents", "id,first_name,last_name", null);
```

### INSERT - Add Data
```java
JsonObject newResident = new JsonObject();
newResident.addProperty("first_name", "Juan");
newResident.addProperty("last_name", "Dela Cruz");
newResident.addProperty("address", "Purok 1, Sta. Lucia");

JsonArray result = supabase.insert("residents", newResident);
```

### UPDATE - Modify Data
```java
JsonObject updateData = new JsonObject();
updateData.addProperty("status", "approved");

JsonArray updated = supabase.update("users", "id=eq.123", updateData);
```

### DELETE - Remove Data
```java
boolean deleted = supabase.delete("donations", "id=eq.999");
```

## 🔍 Step 8: Verify Everything Works

### Checklist:
- [ ] `.env` file updated with new credentials
- [ ] Database tables created in Supabase
- [ ] Application connects successfully
- [ ] Can perform CRUD operations
- [ ] Authentication works (login/signup)
- [ ] Sample data visible in application

## 🐛 Troubleshooting

### Connection Failed
- ✓ Check `.env` file has correct URL and key
- ✓ Verify Supabase project is active
- ✓ Check internet connection

### "Table does not exist"
- ✓ Run `database_setup.sql` in Supabase SQL Editor
- ✓ Verify tables in Table Editor

### "Request failed: 401"
- ✓ Check `SUPABASE_ANON_KEY` is correct
- ✓ Verify RLS policies allow access

### "Request failed: 403"
- ✓ Check Row Level Security policies
- ✓ May need to disable RLS for testing: `ALTER TABLE table_name DISABLE ROW LEVEL SECURITY;`

## 📚 Additional Resources

- **Supabase Documentation**: https://supabase.com/docs
- **PostgREST API Reference**: https://postgrest.org/en/stable/api.html
- **Your Project Dashboard**: https://app.supabase.com/project/ypkbnwbxmnnptypxiaoa

## 🎉 Next Steps

1. **Run the SQL script** in Supabase Dashboard
2. **Test the connection** by running your application
3. **Start using the database** in your pages (ApprovalPage, InventoryPage, etc.)
4. **Create service classes** for other tables as needed

---

**Your Supabase database is now ready to use! 🚀**
