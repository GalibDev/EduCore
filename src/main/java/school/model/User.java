package school.model;

public record User(long id, String username, String name, String role, Long teacherId) {
  public boolean admin() {
    return "ADMIN".equals(role);
  }

  @Override
  public String toString() {
    return name;
  }
}
