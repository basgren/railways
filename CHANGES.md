Railways - Change Notes
=======================

### 1.0.0 (2026-12-29)

Important:

* Add support of IDE version 2026.3 and later. Earlier IDE versions are not supported by this release
* Support RubyMine and IntelliJ IDEA (with the Ruby plugin) by a single plugin. It replaces
  the separate "Railways for IDEA" plugin, which should be uninstalled

New Routes panel:

* Show routes as a tree grouped by parts of their paths (#8). The "#" column shows the order of routes in
  `routes.rb`. The selected route can be shown in another view: see "Show in Tree" / "Show in List" in the
  context menu
* Rework layout of the Routes panel: the search field is wider, columns depend on the width of the
  panel, details of the selected route are compact and can be hidden
* Filter routes by request method: select methods in the menu of the search field or type them before
  the text, ex. `POST /books`
* Add history of searches to the search field
* Open the first found route by Enter, start typing in the list to search
* Sort the list of routes alphabetically, show groups first in the tree: see "Sort" in the "View Options"
  menu
* Columns of actions, names and orders can be hidden in the "View Options" menu or in the context menu of
  the table header
* Replace "Hide Mounted Routes" button with "Engine Routes" option in the "View Options" menu
* Keep the list of routes and the selected route while routes are being refreshed, or if they cannot be
  refreshed
* Show an error instead of an empty list if routes cannot be retrieved
* Move settings from a separate dialog to "Settings | Languages & Frameworks | Railways". Every module has its
  own settings. They can also be opened by the gear at the end of the toolbar
* Add "Go to Action" to the context menu
* Show the order of the selected route in its details
* Don't show `(.:format)` in paths
* Make the table of routes less dense. Rows are lower if Compact Mode of the IDE is enabled
* New icons of the Routes panel, redirects and unknown actions
* New icons of request methods. PUT and PATCH are now different, HEAD, OPTIONS and other rare
  methods are not shown as any method anymore

Fixes:

* Fix Routes panel not being shown when Rails is detected after the project is opened, or when
  several projects are opened (#54, #55)
* Fix Environment setting being ignored in recent Rails versions
* Fix Environment setting being reset if the selected environment is missing in the application
* Fix missing routes with capital letters in the name, and with neither a name nor a request method
* Fix routes handled by a lambda being shown as a mounted engine
* Fix actions not being found if a controller includes several modules
* Fix controllers and concerns of another application being opened, if several applications in a project
  have classes with the same name
* Fix endless search of an action if a controller is inherited from itself
* Fix visibility of engine routes and selected module not being restored after IDE restart
* Fix automatic update of routes being cancelled if routes are changed during the update
* Fix outdated routes being shown after a project is opened
* Fix copy actions being enabled outside of the Routes panel
* Fix exception on copying a path of 9 characters without a format, ex. `/settings`
* Fix "Go to route action" popup being empty until the Routes panel is opened, and an error if the shortcut is
  pressed again while the popup is opened
* Fix inherited actions not being found if a parent class or a module is written without its namespace, or with
  leading `::`
* Fix controllers with acronyms in their names not being found, ex. `HTMLPagesController`
* Fix check of actions being stopped if a controller includes a constant instead of a module, ex. `Module.new`
* Fix navigation to a parent class after an inherited action is overridden in a controller
* Fix exception while `include ::` is being typed in a controller
* Fix long text shown for mounted Rack objects, ex. `ActionCable.server`
* Fix double slash in paths of an engine mounted to `/`
* Fix automatic update of routes not noticing new files in `config/routes`
* Fix colors of routes not being updated when the theme is changed
* Fix closed projects being kept in memory
* Fix exception on loading built-in icons

Under the hood:

* Replace deprecated and removed IDE and Ruby plugin API
* Migrate build from Ant to Gradle (@mp3063)


### 0.8.17 (2021-01-17)

* Fix crash on loading routes in Rails 6 application
* Make search field wider
* Enhance parsing of with redirect
* Rework usages of deprecated API


### 0.8.16 (2019-10-21)

* Fix exception in IDE version 2019.3


### 0.8.15 (2019-07-14)

* Add support of IDE version 2019.2


### 0.8.14 (2019-07-13)

* Add support of IDE version 2019.1


### 0.8.13 (2019-01-18)

* Enhance route parsing: allow route path starting with '('


### 0.8.12 (2018-11-23)

* Add support of IDE version 2018.3.1 (version 2018.3 is not supported due to issue in RubyMine)
* Update rake routes parser to avoid capturing warnings in output


### 0.8.11

* Add support of IDE version 2018.2


### 0.8.10

* Add support of IDE version 2018.1


### 0.8.9

* Add ability to filter routes using wildcard (*)


### 0.8.8

* Add support of IDE version 2017.3 (@hurricup)


### 0.8.7

* Fix plugin crash in RubyMine 2017.1


### 0.8.6

* Add plugin compatibility with RubyMine 2016.2 and (liekly) with following releases of
  Ruby plugin for IDEA

### 0.8.5 (2016-03-07)

* Fix compatibility with previous version of IDEA and RubyMine


### 0.8.4 (2016-01-30)

* Add ability to copy route path with http method
* Add ability to copy data from multiple selected rows
* Make right-click behavior more intuitive for the routes table


### 0.8.3 (2015-05-16)

* Optimize performance of route action availability check.
* Add option to disable live check of route action implementation.
* Fix NPE when non-rails project is opened.


### 0.8.2 (2015-03-09)

* New feature - autorefresh route list when routes.rb is changed (enable it in 
  the plugin settings).
* Add toggle button to hide routes from mounted engines.
* Minor UI fixes.


### 0.8.1 (2014-12-22)

* Highlight route action in list depending on its availability.
* Add setting to specify Rails environment for which routes are collected.
* Parse redirect routes.
* Fix parsing - routes with unknown action format weren't added to list.


### 0.8.0 (2014-12-06)

* Add settings dialog to customize rake task that retrieves routes.
* Live update route action status and icon (it's disabled in Power Save mode).
* Implement navigation to route action implementation from engines, parent controllers and included modules.
* Navigate to selected route action when Enter is pressed in route list.
* Navigate to controller class when route action cannot be found.
* Fix displaying of engine routes.
* Add hotkey for route list refresh.
* Change Routes tool window orientation depending on panel where it's docked to.
* Persist selected module in Routes tool window between IDE restarts.
* Minor fixes and UI improvements


### 0.7.1 (2014-03-16)

* Fix plugin crash when IDE is run using Java 1.6


### v0.7.0 (2014-02-27)
        
* Added support for projects with multiple modules.
* Added module display in Go To Route popup.
* Fixed routes parsing for Rails 4 projects.
* Syntax highlighting for route paths in Route tool window.
* Minor UI enhancements.
* Plugin now released in two versions - for RubyMine and IntelliJ IDEA due to
  issues with dependencies.


### v0.6.1 (2013-12-05)

* Plugin now compatible with RubyMine 6.0.
* Added support for PATCH method (Rails 4).


### v0.6.0 (2013-02-10)

* Added navigation popup available by pressing <strong>Ctrl+Shift+G</strong> in
  Ruby On Rails project.
* Fixed exception thrown on some versions of JRE.
* Fixed Railways panel disappearing when several Ruby On Rails projects are
  opened.
* Fixed parsing errors.


### v0.5.3 (2012-11-19)

* Fixed: any non-critical warnings in 'rake routes' output was treated as errors
  and error panel was shown after routes are updated.
* Routes are updated just after project is opened, not after Routes panel is
  activated as it was before.
* Minor fixes.


### v0.5.2 (2012-11-09)

* Added caching of route list.
* Routes are automatically updated (or loaded from cache) on IDE startup.
* Route name can be copied via context menu or keyboard shortcuts.


### v0.5.1 (2012-10-27)

* Added compatibility with RubyMine 5.
* Scrollbar is changed to IDE's native.
* Fixed bug with formatting controller name in CamelCase.


### v0.5.0b (2012-10-22)

* Initial release.