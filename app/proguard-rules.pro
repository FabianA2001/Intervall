# Navigation-Keys werden über kotlinx.serialization gespeichert.
-keepclassmembers @kotlinx.serialization.Serializable class de.fabian.intervall.** {
    *** Companion;
    kotlinx.serialization.KSerializer serializer(...);
}
