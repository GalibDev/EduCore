package school.model;

public record Choice(long id, String label) {
  @Override
  public String toString() {
    return label;
  }
}
