# Keep Extension SDK interfaces and models un-obfuscated so dynamic plugins can bind cleanly
-keep class com.mov3lix.sdk.** { *; }
-keep interface com.mov3lix.sdk.** { *; }
-keepclassmembers class * implements com.mov3lix.sdk.Mov3LixPlugin { *; }
-keepclassmembers class * extends com.mov3lix.sdk.Mov3LixProvider { *; }
