# Mini Construction Zone — Step-by-Step Supabase & Android Studio Setup

## 1. Create a Free Supabase Project
1. Open **https://supabase.com/dashboard** in your browser and click **New Project**.
2. Choose an Organization, enter Name `Mini Construction Zone`, choose a strong Database Password, and pick the **South Asia (Mumbai)** region (`ap-south-1`) for fastest latency in India.
3. Click **Create new project** and wait ~1–2 minutes for provisioning.

## 2. Run the Database Migration
1. In the left sidebar of Supabase Dashboard, click **SQL Editor**.
2. Click **New query**.
3. Copy the entire contents of `supabase/migrations/001_initial_schema.sql` from this project and paste it into the SQL Editor.
4. Click **Run** (green play button). You should see `Success. No rows returned`.

## 3. Get Your Project URL & Publishable (Anon) Key
1. In Supabase Dashboard, click **Project Settings** (gear icon) → **API**.
2. Copy **Project URL** (looks like `https://abcdefghijkl.supabase.co`).
3. Copy **anon / public** key (or **publishable** key).
   > **SECURITY WARNING**: NEVER copy the `service_role` secret key into the Android app!

## 4. Configure Credentials
- **In AI Studio**: Open the **Secrets** panel and add:
  - `SUPABASE_URL` = your Project URL
  - `SUPABASE_ANON_KEY` = your anon/publishable key
- **In Android Studio on Windows**: Copy `.env.example` to `.env` in the project root folder and replace the two placeholder values (never commit `.env` to Git).

## 5. Enable Email Confirmation Option (Optional)
- In Supabase Dashboard → **Authentication** → **Providers** → **Email**, you can toggle **Confirm email** off while testing internally so new operators can log in immediately, or keep it enabled for production security.

## 6. Build Signed APK / Release AAB in Android Studio (Windows)
1. Open this folder in **Android Studio**.
2. Click **Build → Generate Signed App Bundle / APK...**
3. Select **Android App Bundle (AAB)** for Play Store or **APK** for direct phone installation.
4. Create a new Keystore (`.jks`), save the password safely in a password manager, and select **release**.
