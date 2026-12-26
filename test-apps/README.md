# Test applications

Rails applications for checking Railways by hand in a running IDE. They are not included in the
plugin.

* `rails-8` - Rails 8.1 application with all kinds of routes, no database and no views.

## Setup

The steps marked with an operating system are only for that system, the rest are common.

### 1. Install Ruby 3.4

**Windows** - [RubyInstaller](https://rubyinstaller.org/) with DevKit:

```powershell
winget install RubyInstallerTeam.RubyWithDevKit.3.4
```

**macOS** - [rbenv](https://github.com/rbenv/rbenv) from Homebrew:

```bash
brew install rbenv
rbenv init
```

**Linux** - install [rbenv](https://github.com/rbenv/rbenv#installation) with
[ruby-build](https://github.com/rbenv/ruby-build#installation) and the
[build dependencies](https://github.com/rbenv/ruby-build/wiki#suggested-build-environment) of your
distribution, then run `rbenv init`.

**macOS and Linux** - open a new terminal and install the version from `.ruby-version`:

```bash
cd test-apps/rails-8
rbenv install
```

### 2. Install the gems

Open a **new** terminal in the repository root, so that `ruby` is available in `PATH`:

```
cd test-apps/rails-8
bundle install
ruby bin/rails routes
```

The last command should print the list of routes.

### 3. Start RubyMine with the plugin

Run it from the repository root. Gradle requires JDK 17 or later, set `JAVA_HOME` if it is not found.

**Windows:**

```powershell
$env:JAVA_HOME = "<path to JDK>"
.\gradlew.bat runIde
```

**macOS and Linux:**

```bash
export JAVA_HOME="<path to JDK>"
./gradlew runIde
```

### 4. Select the Ruby interpreter

In the started IDE open `test-apps/rails-8` as a project and select the interpreter in
**Settings → Languages & Frameworks**. Default paths:

* **Windows:** `C:\Ruby34-x64\bin\ruby.exe`
* **macOS and Linux:** `~/.rbenv/versions/3.4.13/bin/ruby`

The started IDE keeps its settings separately from your own RubyMine, so next time only step 3 is
needed.

## What to check

Open the **Routes** panel and refresh the list.

| Routes | Expected result |
|---|---|
| `books`, `comments`, `profile` | Double click opens the action in the controller |
| `/parent-action` | Opens the method in `ParentController` |
| `/concern-action` | Opens the method in the `ConcernActions` module |
| `/other-concern-action` | Opens the method in the `OtherConcernActions` module |
| `/private-action` | Opens the method, the icon shows that it is private |
| `/no-method` | Opens `BooksController`. The name of the method is gray, the icon is a class instead of a method, the tooltip is "Cannot find action declaration" |
| `/no-controller` | Cannot be opened. The whole action is gray, the tooltip is "Cannot find controller declaration" |
| `/up` | Opens `Rails::HealthController` from the Rails gem |
| `/my/books`, `/api/books`, `/scoped/books` | Opens the controller from the `My` or `API` module |
| `/get-or-post` | Shown twice, for GET and for POST |
| `/any-method` | Shown once, for any method |
| `/options-only` | The icon has three dots, the tooltip shows `OPTIONS` |
| `/signIn`, `/*unmatched` | Present in the list |
| `/old-books`, `/block-redirect` | Shown as redirects |
| `/blog`, `/rack` | Shown as mounted applications |
| `/lambda` | Shown as `Inline handler (Proc/Lambda)`, cannot be opened |
| `/blog/posts` | Placed after `/blog`, hidden by **Hide Mounted Routes** |

Also check that:

* every request method has its own icon in light and dark themes, and the tooltip shows its name;
* the filter works by path, action and name;
* **Ctrl+Shift+G** (**Cmd+Shift+G** on macOS) opens a popup with routes;
* the context menu copies the name and the path of a route;
* the settings dialog opens from the toolbar;
* `/test-env-only` is shown only when the `test` environment is selected in the settings;
* a wrong name of the routes task in the settings causes an error with a link to the settings, not an
  empty list;
* with automatic update enabled in the settings, changes of `config/routes.rb` appear in the list,
  even if the file is changed while the list is being updated;
* the panel is shown in both windows when a second Rails project is opened;
* the panel appears by itself in a project without the `.idea` directory. Close the project and
  delete `test-apps/rails-8/.idea` to check it.

## Changing routes

The output of `rails routes` is also stored as a sample for the parser tests, which don't need Ruby.
Update it after changing `config/routes.rb`:

**Windows** - use `cmd`, because PowerShell can change the encoding of the file:

```powershell
cd test-apps/rails-8
cmd /c "ruby bin/rails routes > ..\..\src\test\resources\data\rails_8.1_routes.txt"
```

**macOS and Linux:**

```bash
cd test-apps/rails-8
ruby bin/rails routes > ../../src/test/resources/data/rails_8.1_routes.txt
```

Then update `RailsRoutesParserTest.testParseRails81Routes` and run the `test` task of Gradle. To support another Rails version, add its output as one more sample; a separate
application is needed only if something has to be checked in the IDE.
