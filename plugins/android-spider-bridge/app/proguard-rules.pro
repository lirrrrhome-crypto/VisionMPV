# Preserve clean-room CatVod SDK & reflective Chaquopy runtime bridge
-keep class com.github.catvod.** { *; }
-keep class com.visionmpv.spiderbridge.python.** { *; }
-keep class com.visionmpv.spiderbridge.core.BridgeStore$PersistedState { *; }
-keep class com.visionmpv.spiderbridge.core.SiteEntry { *; }
-keep class com.visionmpv.spiderbridge.core.SiteTestResult { *; }
-keep class com.visionmpv.spiderbridge.core.ImportSummary { *; }
-dontwarn com.chaquo.python.**
