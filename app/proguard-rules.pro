# gomobile and HEV resolve Java classes and methods by name from native code.
# Keep the JNI boundary even when replacing either vendored AAR.
-keep class go.** { *; }
-keep class libv2ray.** { *; }
-keep class hev.htproxy.** { *; }

# OkHttp and AndroidX Compose provide their consumer rules. App JSON uses org.json instead of Gson.
# Kotlinx Serialization, when used by AndroidX, supplies its own consumer rules.
