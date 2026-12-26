# "api/books" is handled by API::BooksController, not by Api::BooksController.
ActiveSupport::Inflector.inflections(:en) do |inflect|
  inflect.acronym "API"
end
