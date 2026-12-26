class BooksController < ParentController
  include ConcernActions
  include OtherConcernActions

  # The "no_method" action is missing on purpose, see config/routes.rb.

  def index
  end

  def show
  end

  def new
  end

  def edit
  end

  def create
  end

  def update
  end

  def destroy
  end

  def preview
  end

  def search
  end

  def archive
  end

  def about
  end

  def file
  end

  private

  def private_action
  end
end
