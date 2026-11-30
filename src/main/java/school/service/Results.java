package school.service;

public final class Results {
  private Results() {}

  public static String grade(double percentage) {
    return percentage >= 90
        ? "A+"
        : percentage >= 80
            ? "A"
            : percentage >= 70
                ? "B+"
                : percentage >= 60 ? "B" : percentage >= 50 ? "C" : percentage >= 40 ? "D" : "F";
  }

  public static void validate(double mark, double maximum) {
    if (!Double.isFinite(mark)
        || !Double.isFinite(maximum)
        || maximum <= 0
        || mark < 0
        || mark > maximum)
      throw new IllegalArgumentException("Marks must be between 0 and the maximum marks.");
  }
}
