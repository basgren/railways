# Railways

[![Version](https://img.shields.io/jetbrains/plugin/v/7110-railways)](https://plugins.jetbrains.com/plugin/7110-railways)
[![Downloads](https://img.shields.io/jetbrains/plugin/d/7110-railways)](https://plugins.jetbrains.com/plugin/7110-railways)
[![License: MIT](https://img.shields.io/github/license/basgren/railways)](LICENSE)

All routes of a Ruby on Rails application in a panel of **RubyMine** and **IntelliJ IDEA**. Find a route by its
path, action or name and jump to the code that handles it.

<picture>
  <source media="(prefers-color-scheme: dark)" srcset="docs/images/list-and-tree-dark.png">
  <img src="docs/images/list-and-tree-light.png" width="828" alt="Routes panel: the list of routes and the tree of the same routes">
</picture>

## Features

* **List and tree.** The list keeps the order of `routes.rb`, the tree groups routes by parts of their paths
* **Quick navigation.** Double-click a route or press **Enter** to open its action
* **Go to route action** from anywhere: **Ctrl + Shift + G** (**Cmd + Shift + G** on macOS)
* **Search** by path, controller, action, route name and request method
* **Live check of actions.** Routes without a controller or a method are gray
* **Engines, redirects and Rack applications** are shown too. Routes of engines can be hidden
* **Automatic update** when `routes.rb` is changed, if it's switched on in the settings
* **Several applications in a project.** Each of them has its own routes and settings

### Search

Type a part of a path, an action or a route name. Start with a request method to see only its routes, for example
`POST /books`, or select several methods in the menu of the field.

<picture>
  <source media="(prefers-color-scheme: dark)" srcset="docs/images/filter-dark.png">
  <img src="docs/images/filter-light.png" width="440" alt="Routes found by POST /books">
</picture>

### Any place in the window

The panel adapts to its size: columns are shown when there is enough space for them, and details of the selected
route move to the side when the panel is at the bottom.

<picture>
  <source media="(prefers-color-scheme: dark)" srcset="docs/images/wide-dark.png">
  <img src="docs/images/wide-light.png" width="828" alt="Routes panel at the bottom of the window">
</picture>

### Request methods

| <picture><source media="(prefers-color-scheme: dark)" srcset="src/main/resources/net/bitpot/railways/icons/method_get_dark.svg"><img src="src/main/resources/net/bitpot/railways/icons/method_get.svg" width="24" alt=""></picture> | <picture><source media="(prefers-color-scheme: dark)" srcset="src/main/resources/net/bitpot/railways/icons/method_post_dark.svg"><img src="src/main/resources/net/bitpot/railways/icons/method_post.svg" width="24" alt=""></picture> | <picture><source media="(prefers-color-scheme: dark)" srcset="src/main/resources/net/bitpot/railways/icons/method_put_dark.svg"><img src="src/main/resources/net/bitpot/railways/icons/method_put.svg" width="24" alt=""></picture> | <picture><source media="(prefers-color-scheme: dark)" srcset="src/main/resources/net/bitpot/railways/icons/method_patch_dark.svg"><img src="src/main/resources/net/bitpot/railways/icons/method_patch.svg" width="24" alt=""></picture> | <picture><source media="(prefers-color-scheme: dark)" srcset="src/main/resources/net/bitpot/railways/icons/method_delete_dark.svg"><img src="src/main/resources/net/bitpot/railways/icons/method_delete.svg" width="24" alt=""></picture> | <picture><source media="(prefers-color-scheme: dark)" srcset="src/main/resources/net/bitpot/railways/icons/method_any_dark.svg"><img src="src/main/resources/net/bitpot/railways/icons/method_any.svg" width="24" alt=""></picture> | <picture><source media="(prefers-color-scheme: dark)" srcset="src/main/resources/net/bitpot/railways/icons/method_other_dark.svg"><img src="src/main/resources/net/bitpot/railways/icons/method_other.svg" width="24" alt=""></picture> |
|:---:|:---:|:---:|:---:|:---:|:---:|:---:|
| GET | POST | PUT | PATCH | DELETE | Any | Other |

PUT replaces the whole resource, so its square is full. PATCH changes only a part of it.

## Compatibility

* **RubyMine** 2026.3 and later
* **IntelliJ IDEA** 2026.3 and later, with an Ultimate subscription and the
  [Ruby plugin](https://plugins.jetbrains.com/plugin/1293-ruby) installed

> [!IMPORTANT]
> The separate "Railways for IDEA" plugin is discontinued: this plugin works in both IDEs. Uninstall
> "Railways for IDEA" before installing Railways, as they cannot be enabled at the same time.

## Installation

Open **Settings → Plugins → Marketplace**, search for
[Railways](https://plugins.jetbrains.com/plugin/7110-railways) and click **Install**.

To install it manually, download a `.zip` file from [Releases](https://github.com/basgren/railways/releases) and
select it in **Settings → Plugins → ⚙️ → Install Plugin from Disk…**

## Usage

1. Open a Ruby on Rails project
2. Open the **Routes** tool window, it's on the right side by default
3. Click the refresh button to load routes from your application

| To do this | Use |
|---|---|
| Open the action of a route | Double click or **Enter** |
| Find a route from the editor | **Ctrl + Shift + G** (**Cmd + Shift + G** on macOS) |
| Switch between the list and the tree | **List** and **Tree** buttons in the toolbar |
| Show the same route in another view | **Show in Tree** or **Show in List** in the context menu |
| Repeat a previous search | The magnifier in the search field |
| Copy a name or a path | The context menu of a route |
| Choose columns, sorting, hide routes of engines | **View Options** in the toolbar |
| Choose the rake task and the environment, switch on automatic update | The gear in the toolbar or **Settings → Languages & Frameworks → Railways** |

Rails uses the first route that matches a request, so the order of routes is important. In the tree it's shown in
the **#** column.

## Development

JDK 17 or later is required to run Gradle. JDK 25, which is used to compile the plugin, is downloaded
automatically.

```bash
git clone https://github.com/basgren/railways.git
cd railways
```

| Command | Result |
|---|---|
| `./gradlew runIde` | Starts a separate RubyMine with the plugin |
| `./gradlew test` | Runs the tests |
| `./gradlew buildPlugin` | Builds the plugin to `build/distributions/railways-*.zip` |
| `./gradlew verifyPlugin` | Checks compatibility with RubyMine and IntelliJ IDEA by JetBrains Plugin Verifier |

To verify the plugin against installed IDEs instead of downloading them, pass their paths:
`-PverifierIdePaths="<path>;<path>"`.

Rails applications for checking the plugin by hand are in [test-apps](test-apps/README.md).

## Contributing

Bug reports and suggestions are welcome in [Issues](https://github.com/basgren/railways/issues). To change the
code, fork the repository, create a branch from `develop` and open a pull request.

## Credits

Created by [Basil Gren](https://github.com/basgren).

Migration to Gradle by [Srdjan Sin Jovanovic](https://github.com/mp3063).

## Links

* [Change notes](CHANGES.md)
* [MIT License](LICENSE)
