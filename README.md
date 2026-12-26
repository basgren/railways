# Railways

Railways is a plugin for RubyMine and IntelliJ IDEA that provides a convenient way to navigate between route actions.

## Features

* Displays routes of Ruby On Rails application/engine in a separate "Routes" panel
* Adds quick navigation to action implementation from routes panel or "Go to route action" popup available in code editor by pressing **Ctrl + Shift + G** (or **Cmd + Shift + G** on Mac)
* Shows routes as a list in the order of declaration or as a tree grouped by parts of their paths
* Provides quick routes filtering by route path, controller/action, route name or request method

## Compatibility

* **RubyMine:** 2026.3 and later
* **IntelliJ IDEA:** 2026.3 and later, with an Ultimate subscription and the
  [Ruby plugin](https://plugins.jetbrains.com/plugin/1293-ruby) installed

The separate "Railways for IDEA" plugin is discontinued: this plugin works in both IDEs. Uninstall
"Railways for IDEA" before installing Railways, as they cannot be enabled at the same time.

## Installation

### From JetBrains Marketplace

1. Open RubyMine or IntelliJ IDEA
2. Go to **Settings → Plugins → Marketplace**
3. Search for [Railways](https://plugins.jetbrains.com/plugin/7110-railways)
4. Click **Install**

### Manual Installation

1. Download the latest release from [Releases](https://github.com/basgren/railways/releases)
2. Open RubyMine or IntelliJ IDEA
3. Go to **Settings → Plugins → ⚙️ → Install Plugin from Disk...**
4. Select the downloaded `.zip` file
5. Restart the IDE if asked

## Usage

1. Open a Ruby on Rails project
2. Open the **Routes** tool window (usually on the right side panel)
3. Click the refresh button to load routes from your application
4. Use the **List** and **Tree** buttons to change the view. In the tree, the **#** column shows the order
   of routes in `routes.rb`: Rails uses the first route that matches a request. The order of the selected
   route is also shown in its details
5. Use the search field to filter routes by path, controller/action, or route name. Start with a request
   method, for example `POST /books`, or select methods in the menu of the field.
   Click the magnifier to repeat one of the previous searches
6. Double-click a route or press **Enter** to navigate to its controller action
7. Use the **View Options** menu to show or hide routes of mounted engines and any column except
   the path. Columns can also be chosen by a right click on the table header. **View Options** also
   sorts the list alphabetically and moves groups to the top of the tree
8. Use **Settings → Languages & Frameworks → Railways**, or the gear in the toolbar, to choose the rake task and
   the environment and to turn on automatic update of routes
9. Use **Ctrl + Shift + G** (or **Cmd + Shift + G** on Mac) to open the "Go to route action" popup from anywhere

## Development

### Prerequisites

* JDK 17+ to run Gradle. JDK 25, which is used to compile the plugin, is downloaded automatically
* IntelliJ IDEA

### Setup

1. Clone the repository:
   ```bash
   git clone https://github.com/basgren/railways.git
   cd railways
   ```

2. Open the project in IntelliJ IDEA

3. The project uses Gradle with the IntelliJ Platform Gradle Plugin 2.x. Dependencies will be downloaded automatically.

### Building

```bash
./gradlew buildPlugin
```

The plugin will be built to `build/distributions/railways-*.zip`

### Running/Debugging

```bash
./gradlew runIde
```

This will launch a sandboxed RubyMine instance with the plugin installed.

### Testing

```bash
./gradlew test
```

To check the plugin by hand, use the Rails application from [test-apps](test-apps/README.md).

### Verifying compatibility

```bash
./gradlew verifyPlugin
```

Runs JetBrains Plugin Verifier against RubyMine and IntelliJ IDEA. To use installed IDEs instead of
downloading them, pass their paths: `-PverifierIdePaths="<path>;<path>"`.

## Version History

See [CHANGES.md](CHANGES.md).

## Credits

Created by [Basil Gren](https://github.com/basgren/railways).

Migration to Gradle by [Srdjan Sin Jovanovic](https://github.com/mp3063).

## License

This project is licensed under the MIT License - see the [LICENSE](LICENSE) file for details.

## Contributing

Contributions are welcome! Please feel free to submit a Pull Request.

1. Fork the repository
2. Create your feature branch (`git checkout -b feature/amazing-feature`)
3. Commit your changes (`git commit -m 'Add some amazing feature'`)
4. Push to the branch (`git push origin feature/amazing-feature`)
5. Open a Pull Request
