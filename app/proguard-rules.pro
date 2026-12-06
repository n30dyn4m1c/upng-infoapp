# Navigation 3 keys are serialized with kotlinx.serialization to survive process death.
-keepclassmembers @kotlinx.serialization.Serializable class app.upnghub.navigation.** {
    *** Companion;
    kotlinx.serialization.KSerializer serializer(...);
}
