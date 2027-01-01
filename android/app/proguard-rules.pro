# kotlinx.serialization: keep the generated serializers of the app's own models.
-keepattributes *Annotation*, InnerClasses, Signature
-keep,includedescriptorclasses class com.jjhaonen.yemennews.**$$serializer { *; }
-keepclassmembers class com.jjhaonen.yemennews.** { *** Companion; }
-keepclasseswithmembers class com.jjhaonen.yemennews.** { kotlinx.serialization.KSerializer serializer(...); }
# Room creates the database implementation by name.
-keep class * extends androidx.room.RoomDatabase { <init>(); }
# Workers, services and the widget are created by name.
-keep class * extends androidx.work.ListenableWorker { <init>(...); }
-keep class * extends androidx.glance.appwidget.GlanceAppWidget { <init>(); }
-keep class * extends androidx.glance.appwidget.action.ActionCallback { <init>(); }
-keep class * extends com.google.firebase.messaging.FirebaseMessagingService
