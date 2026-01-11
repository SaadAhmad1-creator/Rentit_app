==================================================
        RENTIT - MODERN GEAR RENTAL PLATFORM
==================================================

Rentit is a comprehensive Android application designed for peer-to-peer gear rental. 
Users can browse, rent, and list their own equipment (Electronics, Cameras, Tools, etc.) 
while admins manage the platform and predict revenue using AI.

--- 🚀 KEY FEATURES ---

1. USER MARKETPLACE:
   - Browse items by category (Electronics, Vehicles, Sports, etc.).
   - List your own items for rent with photos and daily pricing.
   - Professional rental dialog with duration selection.
   - Users cannot rent or chat with their own listings.

2. REAL-TIME CHAT:
   - Instant messaging between renters and owners powered by Firebase.
   - Unique chat channels for every pair of users.
   - Chat list showing latest conversations and timestamps.

3. ADMIN PORTAL:
   - Dashboard with real-time stats (Total Users, Revenue).
   - AI Revenue Prediction (using TensorFlow Lite).
   - Global Inventory Management: View and Delete any item from the marketplace.
   - Transaction logs and rental history.

4. AUTHENTICATION:
   - Email/Password login.
   - One-Tap Google Sign-In with auto-registration.
   - Profile management with custom and Google profile photos.

--- 🛠 TECHNOLOGIES USED ---

- Language: Java
- Database: 
    * Firebase Realtime Database (Marketplace & Chat)
    * Room Database (Local User Session & History)
- Image Loading: Glide
- Machine Learning: TensorFlow Lite (Revenue Predictor)
- UI: Material Design, ViewBinding, Glassmorphism elements

--- ⚙️ SETUP & CONFIGURATION ---

1. FIREBASE CONNECTION:
   - The project is linked to Firebase (rentit-db7d1).
   - google-services.json is included in the /app folder.
   - Ensure 'Realtime Database' rules are set to allow read/write during testing.

2. SHA-1 FINGERPRINT (CRITICAL):
   - If moving the project to a new PC, update the SHA-1 fingerprint in Firebase Console.
   - To find your SHA-1: 
     Open Terminal -> type '.\gradlew signingReport' 
     OR check Logcat for 'SHA1_FINGERPRINT' when the app runs.

3. JAVA VERSION:
   - Requires JDK 17+ (Set in Android Studio -> Settings -> Build -> Gradle -> Gradle JDK).

--- 📁 PROJECT STRUCTURE ---

- com.example.rentit.ui: UI Layers (Admin, Dashboard, Marketplace, Login, Profile)
- com.example.rentit.data: Room Database Entities and DAOs
- com.example.rentit.models: Shared Data Models
- com.example.rentit.ml: TensorFlow Lite Logic
- /res/layout: XML Layout files with modern UI components

==================================================
Created for Rentit - Peer-to-Peer Rental Solutions
==================================================
