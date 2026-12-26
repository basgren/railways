# Every kind of route that the Railways plugin should support. The expected result of each
# group is described in test-apps/README.md.
Rails.application.routes.draw do
  root "books#index"

  # Resources
  resources :books do
    get :preview, on: :member
    get :search, on: :collection
    resources :comments, only: %i[index create destroy]
  end
  resource :profile, only: %i[show update]

  # Navigation to the action implementation
  get "parent-action", to: "books#parent_action"
  get "concern-action", to: "books#concern_action"
  get "other-concern-action", to: "books#other_concern_action"
  get "private-action", to: "books#private_action"
  get "no-method", to: "books#no_method"
  get "no-controller", to: "no_controller#no_method"
  get "up", to: "rails/health#show", as: :rails_health_check # Controller from a gem

  # Namespaces
  namespace(:my) { get "books", to: "books#index" }
  namespace(:api) { get "books", to: "books#index", defaults: { format: :json } }
  scope("/scoped", module: :my, as: :scoped) { get "books", to: "books#index" }

  # Request methods
  match "get-or-post", to: "books#search", via: %i[get post]
  match "any-method", to: "books#search", via: :all
  match "options-only", to: "books#search", via: :options

  # Paths, constraints and names
  get "archive/:year", to: "books#archive", as: :archive, constraints: { year: /\d{4}/ }
  get "admin", to: "books#index", constraints: { subdomain: "admin" }
  get "(:locale)/about", to: "books#about", as: :about, locale: /en|ru/
  get "files/*path", to: "books#file", as: :files
  get "unnamed/:id", to: "books#show"
  get "signIn", to: "books#about" # Capital letters in the name

  # Shown only if "test" environment is selected in the plugin settings
  get "test-env-only", to: "books#index" if Rails.env.test?

  # Redirects
  get "old-books", to: redirect("/books")
  get "old-books/:id", to: redirect("/books/%{id}", status: 302)
  get "block-redirect", to: redirect { |params, request| "/books" }

  # Mounted engines and Rack applications
  mount Blog::Engine => "/blog"
  mount RackApp => "/rack"
  get "lambda", to: ->(env) { [200, {}, ["OK"]] }

  # Neither a name nor a request method. It should be the last one, as it matches any path
  match "*unmatched", to: "books#file", via: :all
end
