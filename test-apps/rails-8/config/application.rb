require_relative "boot"

require "rails"
require "action_controller/railtie"

Bundler.require(*Rails.groups)

require_relative "../engines/blog/lib/blog/engine"
require_relative "../lib/rack_app"

module RailwaysTestApp
  class Application < Rails::Application
    config.load_defaults 8.1
    config.eager_load = false
  end
end
