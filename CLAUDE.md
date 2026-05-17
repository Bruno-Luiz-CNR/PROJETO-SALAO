# CLAUDE.md

This file provides guidance to Claude Code (claude.ai/code) when working with code in this repository.

## Development Commands

### Building the App
- `./gradlew assembleDebug` - Build debug APK
- `./gradlew assembleRelease` - Build release APK
- `./gradlew build` - Build and run tests

### Running the App
- `./gradlew installDebug` - Install debug build on connected device/emulator
- `./gradlew run` - Build and run (if applicationId is set correctly)

### Testing
- `./gradlew test` - Run unit tests
- `./gradlew connectedAndroidTest` - Run instrumented tests on device/emulator
- `./gradlew testDebugUnitTest` - Run unit tests for debug variant
- To run a single test: `./gradlew test --tests "com.brutha.salao.ExampleUnitTest.testMethodName"`

### Linting
- `./gradlew lint` - Run lint checks
- `./gradlew lintDebug` - Run lint on debug variant

### Cleaning
- `./gradlew clean` - Clean build outputs
- `./gradlew cleanBuildCache` - Clean build cache

## Project Structure

### Architecture Overview
This is a native Android application following a traditional MVC/MVVM-like pattern with:
- **Activities** as controllers (MainActivity, PrincipalActivityNew, PromocoesActivity, etc.)
- **Fragments** for modular UI components (CentralFragment, AgendaFragment, PromocoesFragment, etc.)
- **Adapters** for RecyclerView/ListView data binding (AgendamentoAdapter, ServicosAdapter, etc.)
- **Model classes** representing data entities (Agendamento, Servico, Promocao, Usuario, etc.)
- **Firebase integration** for authentication, database, and cloud functions

### Key Directories
- `app/src/main/java/com/brutha/salao/` - Main application code
  - Activities: Handle UI lifecycle and user interactions
  - Fragments: Reusable UI components, often used with Navigation Drawer
  - Adapters: Bind data to list views
  - Model classes: Plain Java objects representing business entities
  - Receivers: Broadcast receivers (e.g., AgendamentoReceiver)
- `app/src/main/res/` - Resources
  - `layout/` - XML layout files for activities and fragments
  - `values/` - Strings, colors, themes, dimensions
  - `drawable/` - Images and vector assets
  - `menu/` - Menu XML files
  - `xml/` - Backup rules and other XML resources

### Navigation Pattern
- Uses a **Navigation Drawer** (DrawerLayout) in `principalactivitynew.xml`
- Main content is displayed in a `FrameLayout` with id `fragment_container`
- Fragments are swapped in/out of the container based on navigation selection
- Toolbar is customized per fragment/activity

### Data Persistence
- **Firebase Firestore** for primary data storage (agendamentos, serviços, promoções)
- **Firebase Authentication** for user login (email/password, Google Sign-In)
- **Firebase Cloud Functions** for backend logic
- Local caching may be implemented via shared preferences or room (check specific modules)

### Styling and Theming
- Uses **Material Design Components** (version 1.13.0)
- Theme defined in `themes.xml` with DayNight support
- Colors defined in `colors.xml`
- Dimensions and styles in respective XML files
- CardView used extensively for modern card-based UI

### Common Development Tasks

#### Adding a New Screen
1. Create a new Fragment or Activity in `java/com/brutha/salao/`
2. Design layout XML in `res/layout/`
3. Add navigation item in `menu/menu_drawer.xml` (if using nav drawer)
4. Handle fragment transaction in `PrincipalActivityNew.java` or relevant controller
5. Add any needed model classes or adapter updates

#### Working with Firebase
- Authentication: See `CadLogUser.java` and `MainActivity.java`
- Firestore: Check fragments/activities for collection references and listeners
- Functions: Look for `FirebaseFunctions` imports and HTTPS callable functions

#### Adding Dependencies
- Edit `gradle/libs.versions.toml` to add/update version references
- Add implementation lines in `app/build.gradle.kts` under dependencies
- Sync Gradle after changes

#### Testing Guidelines
- Unit tests go in `app/src/test/java/`
- Instrumented tests go in `app/src/androidTest/java/`
- Use JUnit 4 and Espresso for UI tests
- Mock Firebase dependencies for unit testing when possible

### Important Files to Review
- `app/build.gradle.kts` - Main Gradle configuration
- `gradle/libs.versions.toml` - Dependency versions
- `app/src/main/res/values/themes.xml` - App theming
- `app/src/main/res/values/colors.xml` - Color definitions
- `app/src/main/res/layout/principalactivitynew.xml` - Main layout with nav drawer
- `app/src/main/java/com/brutha/salao/PrincipalActivityNew.java` - Main activity controller
- `app/src/main/java/com/brutha/salao/MainActivity.java` - Login/registration flow

### Troubleshooting Build Issues
- If seeing "resource attr/on_*" errors: The project uses Material 1.13.0 which doesn't support MD3 attributes. Use `?attr/colorOnPrimary` etc. instead or upgrade Material version
- For Firebase issues: Check `google-services.json` is present in app/ directory
- For missing symbols: Ensure Gradle sync is complete and dependencies are resolved