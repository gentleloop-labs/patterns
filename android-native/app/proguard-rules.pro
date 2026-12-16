# App-specific R8 rules. Keep this minimal; libraries ship their own consumer rules.

# play:review-ktx references this annotation without depending on the library that has it.
-dontwarn com.google.android.gms.common.annotation.NoNullnessRewrite
