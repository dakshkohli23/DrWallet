<img width="100%" alt="Dr. Wallet, your personal finance doctor" src="docs/banner.svg" />

<div align="center">

  <sub>Dr. Wallet is a personal finance app for Android, made with India in mind. No account, no sign-up. Still in development, so expect some bugs!</sub>

  <br /><br />

  <a href="https://github.com/dakshkohli23/DrWallet/releases"><img src="https://shieldcn.dev/github/downloads/dakshkohli23/DrWallet.svg?mode=dark&radius=999&font=geist&split=true&height=28&fontSize=13&labelColor=1e1e2e&labelTextColor=ffffff&color=313244&valueColor=ffffff&logoColor=fab387" alt="Downloads" /></a>
  <a href="https://github.com/dakshkohli23/DrWallet/stargazers"><img src="https://shieldcn.dev/github/stars/dakshkohli23/DrWallet.svg?mode=dark&radius=999&font=geist&split=true&height=28&fontSize=13&labelColor=1e1e2e&labelTextColor=ffffff&color=313244&valueColor=ffffff&logoColor=f9e2af" alt="Stars" /></a>
  <a href="https://github.com/dakshkohli23/DrWallet/releases/latest"><img src="https://shieldcn.dev/badge/Android-7.0%2B-313244.svg?mode=dark&radius=999&font=geist&split=true&height=28&fontSize=13&labelColor=1e1e2e&labelTextColor=ffffff&color=313244&valueColor=ffffff&logo=android&logoColor=94e2d5" alt="Android 7.0 or newer" /></a>
  <a href="https://github.com/dakshkohli23/DrWallet/releases/latest"><img src="https://shieldcn.dev/github/release/dakshkohli23/DrWallet.svg?mode=dark&radius=999&font=geist&split=true&height=28&fontSize=13&labelColor=1e1e2e&labelTextColor=ffffff&color=313244&valueColor=ffffff&logoColor=cba6f7" alt="Latest release" /></a>

  <br />

  <a href="https://github.com/dakshkohli23/DrWallet/releases/latest/download/DrWallet.apk"><b>⬇️ Download the latest APK</b></a>

</div>

> [!NOTE]
> Dr. Wallet's health score and tips are simple rules applied to the numbers you enter. **They are not financial advice.**

---

## How do I install it?

1. On your Android phone (7.0 or newer), download the [latest APK](https://github.com/dakshkohli23/DrWallet/releases/latest/download/DrWallet.apk).
2. Open it. If Android asks, allow installs from your browser.
3. Open Dr. Wallet and add your first expense.

> [!TIP]
> Only download the APK from this repository's [Releases](https://github.com/dakshkohli23/DrWallet/releases) page.

To update, go to **Profile → App updates → Check for updates**.

## What can it do?

### 💸 Track money
- Expenses, income and transfers between accounts
- **Quick add**: type something like `chai 20` and it picks the category
- Understands Indian English, Hinglish and Hindi words, and remembers your category choices
- Calculator-style amount entry, so `450+120*2` just works
- Categories and sub-categories, with your own icons and colours

### 💳 Accounts and cards
- Cash, debit cards, credit cards and UPI or wallet apps
- A long built-in list of Indian and international banks and wallets
- Indian number grouping (₹1,00,000) and over 100 currencies to display in

### 🎯 Plan ahead
- Category budgets
- Savings goals with deadlines
- Bills, one-time or monthly
- Calendar view
- Split bills with friends and settle up

### 📊 Understand your spending
- Dashboards for expenses, income and transfers
- **Health score** from your savings rate, budgets, cash cushion and bills
- **Deep dive** with date ranges from today to last year, or custom
- Search, filter and sort
- Reports you can share, with CSV and PDF export

### 🔔 Stay on track
- Daily nudge, bill reminders, due alerts and a Sunday recap

### ✨ Make it yours
- Dark and light themes, profile avatars
- Vibration and sound when you save, each with its own switch

## Screenshots

<!-- Add your screenshots to docs/, then remove this comment's opening and closing lines.
<p align="center">
  <img width="24%" alt="Home screen with balance and cards" src="docs/home.png" />
  <img width="24%" alt="Cards and accounts" src="docs/cards.png" />
  <img width="24%" alt="Insights charts" src="docs/insights.png" />
  <img width="24%" alt="Planning: budgets and goals" src="docs/planning.png" />
</p>
-->
_Coming soon._

## Privacy

- Your entries are saved on your phone. The app has no account system and no server of its own.
- It contacts GitHub to check for and download updates.
- Android's own backup may include app data, depending on your phone's settings.
- Reports leave the app only when you share or export them.

| Permission | Why |
| --- | --- |
| Internet | Checking for and downloading updates |
| Install packages | Installing an update (Android asks you to confirm) |
| Notifications | Reminders |
| Vibrate | Feedback when you save |
| Run at startup | Restoring reminders after a restart |

## FAQ

<details>
  <summary>Q: Do I need to log in?</summary>
  <p>A: No. There is nothing to log in to.</p>
</details>

<details>
  <summary>Q: Does it connect to my bank?</summary>
  <p>A: No. You enter transactions yourself.</p>
</details>

<details>
  <summary>Q: Does changing the currency convert my amounts?</summary>
  <p>A: No. It changes how amounts are displayed.</p>
</details>

<details>
  <summary>Q: Will uninstalling delete my data?</summary>
  <p>A: It removes the data from the phone. Don't count on Android's backup to bring it back.</p>
</details>

<details>
  <summary>Q: Is there an iPhone or web version?</summary>
  <p>A: Not in this repository. It's Android only.</p>
</details>

## How do I build it myself?

You need JDK 17, the Android SDK (API 34) and Gradle 8.9.

```bash
git clone https://github.com/dakshkohli23/DrWallet.git
cd DrWallet
gradle assembleDebug
```

The APK appears in `app/build/outputs/apk/debug/`.

<details>
  <summary><b>How it's put together</b></summary>

Built with **Kotlin** and **Jetpack Compose**.

```mermaid
flowchart LR
  UI[Screens and forms] --> M[Models and calculations]
  M --> S[(On-device storage)]
  R[Reminders] --> S
  U[Updater] --> G[GitHub Releases]
```

| File | What's in it |
| --- | --- |
| `MainActivity.kt` | App shell and navigation |
| `Screens.kt` | Main screens |
| `Forms.kt` | Add and edit screens |
| `Analysis.kt` | Deep dive and reports |
| `Models.kt` | Data, storage and calculations |
| `Words.kt` | Words used to guess categories |
| `Reminders.kt` | Notifications |
| `Updater.kt` | In-app updates |
| `Theme.kt`, `CardUi.kt`, `Charts.kt` | Design system, cards and charts |

</details>

## Contributing

Found a bug? Open an [issue](https://github.com/dakshkohli23/DrWallet/issues) with your app version, Android version, phone model, what happened and a screenshot. Please hide your real amounts and card digits first.

## Credits

| Project | Why |
| --- | --- |
| [Lucide](https://lucide.dev) | Icons |
| [Nunito](https://fonts.google.com/specimen/Nunito), [Playfair Display](https://fonts.google.com/specimen/Playfair+Display), [Righteous](https://fonts.google.com/specimen/Righteous) | Fonts |
| [Jetpack Compose](https://developer.android.com/compose) | UI toolkit |

## Star History

<a href="https://www.star-history.com/?repos=dakshkohli23/DrWallet&type=date">
  <picture>
    <source media="(prefers-color-scheme: dark)" srcset="https://api.star-history.com/chart?repos=dakshkohli23/DrWallet&type=date&theme=dark" />
    <img alt="Star history chart" src="https://api.star-history.com/chart?repos=dakshkohli23/DrWallet&type=date" />
  </picture>
</a>

## Contributors

<a href="https://github.com/dakshkohli23/DrWallet/graphs/contributors">
  <img src="https://contrib.rocks/image?repo=dakshkohli23/DrWallet" alt="Contributors" />
</a>

<div align="center">
  <sub>Star the repo if Dr. Wallet helps you!</sub>
</div>
