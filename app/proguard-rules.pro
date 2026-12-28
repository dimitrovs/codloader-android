# Keep all BlackBerry API shims and runtime helpers called by dynamically loaded DEX classes
-keep class net.rim.** { *; }
-keep class javax.microedition.** { *; }
-keep class dev.codloader.runtime.** { *; }
