# The second application for checking projects with several modules. The expected result is described
# in test-apps/README.md. The routes are not in the alphabetical order.
Rails.application.routes.draw do
  root "products#index"

  resources :products, only: %i[index show] do
    resources :reviews, only: %i[index create]
  end
  resource :cart, only: %i[show update destroy]
  get "checkout", to: "carts#checkout"

  namespace :admin do
    resources :orders, only: %i[index show update]
  end

  # The same path, controller and action are in the first application
  get "books", to: "books#index"
  get "concern-action", to: "books#concern_action"

  # Neither a controller nor an action. The first application has this controller
  get "missing-comments", to: "comments#index"

  # Cannot be opened, but has a nested route
  get "sale", to: redirect("/products")
  get "sale/:id", to: redirect("/products/%{id}")
end
