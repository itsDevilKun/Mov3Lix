# Keep Extension SDK & CloudStream 3 runtime interfaces/classes un-obfuscated for dynamic plugins
-keep class com.mov3lix.sdk.** { *; }
-keep interface com.mov3lix.sdk.** { *; }
-keepclassmembers class * implements com.mov3lix.sdk.Mov3LixPlugin { *; }
-keepclassmembers class * extends com.mov3lix.sdk.Mov3LixProvider { *; }

-keep class com.lagradost.** { *; }
-keep interface com.lagradost.** { *; }
-keep class org.jsoup.** { *; }
-keep class com.fasterxml.jackson.** { *; }
-keep class org.mozilla.javascript.** { *; }
