# Preserve source file and line numbers for readable release crash stack traces.
-keepattributes SourceFile,LineNumberTable

# Preserve generic signatures, annotations, and enclosing metadata needed by reflection/serialization.
-keepattributes *Annotation*,Signature,InnerClasses,EnclosingMethod

# Firebase AI Logic and App Check bundle consumer ProGuard rules in their AARs.
# Keep reCAPTCHA App Check provider factory entry points used during release initialization.
-keep class com.google.firebase.appcheck.recaptcha.** { *; }
-keep class com.google.firebase.appcheck.AppCheckProviderFactory { *; }
