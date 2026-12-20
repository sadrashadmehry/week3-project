# ExpenseSplit workshop

ExpenseSplit is a Kotlin Android app built with Jetpack Compose and Material 3. The supplied Home screen creates and opens groups. The workshop starts at `GroupScreen.kt`, where students build the Add Expense form and Receipt view.

## Implementation

- Start from `app/src/main/java/com/mse/expensesplit/ui/screens/GroupScreen.kt`. Follow the selected group ID from `MainActivity.kt` and preserve the existing Home flow.
- For screen work, open the [course community design](https://www.figma.com/community/file/1714242173389916229) (the implementation used an imported copy of the same frames) and read [DesignMapping.md](docs/DesignMapping.md) to match the Compose components and theme tokens to the designs. Reuse the supplied buttons and inputs, and use theme tokens for color, typography, and spacing.
- Use `GroupStore` for members and expenses. A newly created group starts with zero members, so the workflow must let users add members before recording an expense.
- Validate the expense title, positive whole-toman amount representable as a `Long`, payer from the current group, and at least one participant from the group. Show errors beside their fields and save only valid expenses. Validate the member name when the user tries to add a member.
- Build the receipt from the saved expenses. Show the list, total, and the transfers from `SettlementCalculator.calculateTransfers`, resolving member IDs to names. Handle empty groups and groups with no payments to settle.

The group opens its Receipt screen. Add expense opens the form for that group, and a valid Save expense returns to the updated receipt. Use the Android or toolbar Back action to leave the form without saving. The Figma frames for this workflow are Add Expense (26:2), Add Expense - Errors (26:99), and Receipt (26:71).

## Locked starter code

Keep `data/SettlementCalculator.kt`, `ui/components/Buttons.kt`, `ui/components/Inputs.kt`, and all files in `ui/theme/` unchanged. Compose the provided APIs in the screen code.

## Verification

Run these commands from the repository root using JDK 21, Gradle 9.2.1, Android Gradle Plugin 9.0.1, compile SDK 36.1 and build tools 36.1.0. The dependency mirrors in settings.gradle.kts support the network where the starter was built.

```sh
./gradlew assembleDebug
./gradlew testDebugUnitTest
./gradlew installDebug
```

Use `installDebug` when an emulator or Android device is connected. For setup or build failures, read [SETUP.md](SETUP.md).

For the end-to-end check, create a group and add Sara, Ali, and Nima. Submit an incomplete expense and verify that the relevant fields show errors and the receipt stays empty. Then save a 90,000-toman taxi expense paid by Sara and shared by all three. The receipt should list the expense, show a total of 90,000 tomans, and show Ali and Nima each paying Sara 30,000 tomans.

## Submission

The demo video is required. Have your coding agent run the end-to-end check on an emulator or Android device and record the screen with ADB. The recording should show group creation, adding members, form validation, and the saved expense and transfers on the receipt.

Fork the [starter repository](https://github.com/AmirhosseinAghighi/week3-project) on GitHub. Keep your fork public and push your finished code and `AGENTS.md` to it.

Submit `Week3_{STUDENT_NUMBER}.zip` with `transcript.md` (the Markdown export of your OpenCode conversations for this exercise), `repo.txt` (the URL of your public fork), `app-debug.apk`, and `demo.mp4`. In each relevant OpenCode terminal session, run `/export`, choose Markdown, and save the result. If you used multiple sessions, combine their exports in order in `transcript.md`.
