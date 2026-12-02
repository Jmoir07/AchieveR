# **AchieveR**

## **App Overview**

**Developer:** Josh Moir \- 2409555

AchieveR allows users to manage video game achievements and PlayStation trophies. It SHOULD allow:

* Manual input of games and achievements (MUST: UI and interaction).  
* Steam and PlayStation searches and achievement imports (SHOULD: online access).  
* Searching and filtering, alongside image viewing. The screen SHOULD also show summary and detailed statistics (SHOULD: list handling).  
* Rotation state management and 3-way navigation (MUST: state; SHOULD: architecture and navigation).  
* Local data saving together with error notifications (SHOULD: error handling).

## **UI/UX Design and View Layer**

Jetpack Compose and Material 3 are utilised. This incorporates Text, OutlinedTextField, Button, Card, Checkbox, FilterChip and LinearProgressIndicator. LazyColumn is used to show each screen. Coil's AsyncImage is employed for images.

The library prioritises recently added games. Statistics are then generated for all saved games, irrespective of filters. Full screen scrolling is applied so that entire screens can be scrolled. Appropriate margins are set to allow for system toolbars and for text input.

GameProgress and GameImage are stateless. Screens (LibraryScreen, GameScreen and SearchScreen) obtain data and events from AchievementApp. Temporary screen data and filters are held within the UI via rememberSaveable.

## **MVVM Architecture and State Management**

GameViewModel contains GameUiState within a StateFlow. This includes: a games list, error notifications, search term, platform, search results, import and loading indicators. As a single activity scoped object, the ViewModel remains after device reconfigurations. Similarly, rememberSaveable manages UI temporary data. AchievementApp gathers state information and delivers it to appropriate screens.

When a check box is ticked, the GameScreen invokes the relevant callback function which in turn calls toggleAchievement on the GameViewModel. The ViewModel updates the relevant achievement and then stores the updated list of games into GameRepository. It then broadcasts this updated information. Relevant views are then re-built and the estimated achievement progression is recalculated.

GameRepository handles both local and online interactions. Games are saved locally in a JSON list allowing off-line functionality. Similarly, SteamSearch and PlayStationSearch conduct HTTPS JSON searches using Dispatchers.IO. Post-import, achievements can still be manually modified.

### **Local and online structures:**

* **Game** id, name, platform, steamId? , psrayId? , imageUrl, achievements\[\]  
* **Achievement** id, name, completed, description, type, imageUrl  
* **Steam search** items\[\] \-\> id, name, tiny\_image  
* **Steam achievements** response.achievements\[\] \-\> internal\_name, localized\_name, localized\_desc, icon  
* **PSRay search** data\[\] \-\> id, name, localized\_name, platform\[\], icon\_url  
* **PSRay trophies** data.groups\[\].trophies\[\] \-\> id, name, localized\_name, detail, localized\_detail, type, icon\_url

Room objects have not been created as SharedPreferences is used for local data saving.

## **Navigation and Resilience**

Navigation can be to library, search and game/{id} (with {id} being a device specific value for a selected game). This value is then retrieved from the navigation back stack and used to compare against the available games in the ViewModel.Navigation. Navigation can also be reversed. Users are alerted to any network, search and/or local problems. Where importing does not succeed, progress towards achievements can continue. And even where no games are available, navigation back is still possible.

## **Wireframes**

\#\#\# Home Screen

\!\[Home screen wireframe\](Homeframe.png)

\#\#\# Game Screen

\!\[Game screen wireframe\](Gameframe.png)

\#\#\# Search Screen

\!\[Search screen wireframe\](Searchframe.png)

