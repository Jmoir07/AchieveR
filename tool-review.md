# Tool Review

# **Design and Implementation**

Android Studio provided a single environment for developing AchieveR, managing Gradle dependencies and running the Android emulator. Kotlin and Jetpack Compose made it possible to build interactive screens using reusable components rather than maintaining separate XML layouts. The wireframes documented the screen structure retrospectively. Navigation Compose simplified movement between destinations, while StateFlow allowed changes in achievement progress to update the interface. SharedPreferences was appropriate for the project's scope, although Room would be preferable for a larger structured dataset.

# **Debugging and Testing**

Android Studio's editor highlighted a package mismatch and a missing LazyColumn items import. Correcting these allowed the initial application to run. Emulator testing exposed poor landscape usability because only the list scrolled; moving the entire screen into a LazyColumn resolved this. These issues demonstrated the importance of testing individual changes rather than introducing several features simultaneously.

# **External Resources and Future Development**

As RAWG could not be registered, Steam and PSRay were used. Information within the endpoints was analysed to allow JSON to be used. Coil was implemented to allow images to be loaded asynchronously. The relevant Gradle plugin was added to fix an import issue. As these third party sources can present issues with both availability and compatibility it is also beneficial to still manually input information. References are included within the networking and image loading code. GitHub shows the progression of development and allows previous versions to be accessed. Going forward I will begin to analyse APIs at an early stage of development. I will also review plugins prior to importing them. Finally, in each development stage I will investigate the application’s behaviour when rotating the device and when the network is unavailable.