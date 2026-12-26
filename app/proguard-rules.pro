# Keep Jakarta/JavaMail providers and handlers
-keep class com.sun.mail.** { *; }
-keep class javax.mail.** { *; }
-keep class javax.activation.** { *; }
-keep class com.sun.activation.** { *; }
-dontwarn java.awt.**
-dontwarn javax.security.sasl.**
-dontwarn org.apache.harmony.**

# Keep CNWearOverlay compatibility bridge classes
-keep class cc.star0.wear.** { *; }
-keep class com.google.wear.** { *; }

# Keep ZXing QR code encoder so R8 minification cannot break enum lookup in release builds
-keep class com.google.zxing.** { *; }
