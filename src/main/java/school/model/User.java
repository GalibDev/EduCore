package school.model;

public record User(long id, String username, String name, String role, Long teacherId) {
  public boolean admin() {
    return "ADMIN".equals(role);
  }

  public boolean teacher() {
    return "TEACHER".equals(role);
  }

  public boolean portal() {
    return "STUDENT".equals(role) || "PARENT".equals(role);
  }

  public String roleLabel() {
    return switch (role) {
      case "ADMIN" -> "Administrator";
      case "TEACHER" -> "Teacher";
      case "STUDENT" -> "Student";
      case "PARENT" -> "Parent";
      default -> "Unknown";
    };
  }

  @Override
  public String toString() {
    return name;
  }
}
