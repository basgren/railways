# Railways

[![Version](https://img.shields.io/jetbrains/plugin/v/7110-railways)](https://plugins.jetbrains.com/plugin/7110-railways)
[![Downloads](https://img.shields.io/jetbrains/plugin/d/7110-railways)](https://plugins.jetbrains.com/plugin/7110-railways)
[![License: MIT](https://img.shields.io/github/license/basgren/railways)](LICENSE)

A plugin for RubyMine and IntelliJ IDEA that shows all routes of a Ruby on Rails application and takes you from a
route to its action.

<picture>
  <source media="(prefers-color-scheme: dark)" srcset="docs/images/list-and-tree-dark.png">
  <img src="docs/images/list-and-tree-light.png" width="828" alt="Routes panel: the list of routes and the tree of the same routes">
</picture>

## Features

* View routes as a list in the order of `routes.rb` or as a tree
* Jump to a controller action from the panel, or from anywhere with **Ctrl+Shift+G** (**Cmd+Shift+G** on macOS)
* Search by path, action, route name and request method, for example `POST /books`
* See at once which routes have no action
* Update the list automatically when `routes.rb` is changed (switched on in the settings)
* Work with mounted engines and several Rails applications in a project

Press **Ctrl+Shift+G** in any file to find a route by a part of its path and open its action:

<picture>
  <source media="(prefers-color-scheme: dark)" srcset="docs/images/go-to-route-dark.png">
  <img src="docs/images/go-to-route-light.png" width="672" alt="Search for routes opened over the editor">
</picture>

## Installation

Open **Settings → Plugins → Marketplace** in the IDE, search for
[Railways](https://plugins.jetbrains.com/plugin/7110-railways) and click **Install**.

Requires RubyMine 2026.3 or later, or IntelliJ IDEA 2026.3 or later with an Ultimate subscription and the
[Ruby plugin](https://plugins.jetbrains.com/plugin/1293-ruby). If you have the old "Railways for IDEA" plugin,
uninstall it first.

Then open a Rails project and the **Routes** tool window. Settings of the plugin are in
**Settings → Languages & Frameworks → Railways**.

See [CHANGES.md](CHANGES.md) for what is new in every version.

## Development

You need JDK 17 or later to run Gradle, everything else is downloaded automatically.

```bash
./gradlew runIde        # start RubyMine with the plugin
./gradlew test          # run the tests
./gradlew buildPlugin   # build a .zip file in build/distributions
./gradlew verifyPlugin  # check compatibility with the IDEs
```

There are [sample Rails applications](test-apps/README.md) for checking the plugin by hand.

## Contributing

Found a bug or have an idea? [Open an issue](https://github.com/basgren/railways/issues). Pull requests are welcome
too, please create them from the `develop` branch.

## License

[MIT](LICENSE) © [Basil Gren](https://github.com/basgren). Thanks to
[Srdjan Sin Jovanovic](https://github.com/mp3063) for the migration to Gradle.
