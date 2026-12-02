# Keep classes and constructors looked up from jni_bridge.cpp.
-keep class com.abberant.snugglemusix.usbaudio.model.DacFormat { <init>(...); }
-keep class com.abberant.snugglemusix.usbaudio.model.DacCapabilities { <init>(...); }

# Keep names used by the exported JNI method symbols.
-keepclasseswithmembernames class com.abberant.snugglemusix.usbaudio.UsbAudioDriver { native <methods>; }
