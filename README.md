# MiniSocial

A mini social media Android app built with Java and Firebase for the Mobile App Development 2 final project.

## Features
- Create account, log in and log out (Firebase Authentication)
- Home: feed of text posts (Cloud Firestore)
- Add Post: publish a text post (Cloud Firestore)
- Chat: real-time chat (Firebase Realtime Database)
- Profile: name, bio and profile photo, with logout
- TabLayout + ViewPager + Fragments, RecyclerView, custom CardView design

## Firebase services
- Authentication: accounts, login and logout
- Cloud Firestore: posts and user profiles
- Realtime Database: chat messages
- Profile photos: Firebase Storage requires a billing card (Blaze plan), so photos are uploaded to Cloudinary (free) with the instructor's approval. The photo link is saved in Cloud Firestore.

## Setup
1. Open the project in Android Studio or AndroidIDE.
2. Create a Firebase project and add an Android app with package com.example.minisocial.
3. Put your google-services.json inside the app/ folder.
4. Enable Email/Password in Authentication, and create Firestore and Realtime Database.
5. Run the app.

## APK
Download: [release/MiniSocial.apk](release/MiniSocial.apk)

## Demo video
VIDEO_LINK_HERE
