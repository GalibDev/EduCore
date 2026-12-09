package school.service;

public final class Results {
  public static void summarize(java.util.Map<String, Object> row, int expected) {
    boolean complete = expected > 0 && ((Number) row.get("entered")).intValue() == expected;
    double maximum = expected * ((Number) row.get("maximum_marks")).doubleValue();
    double percentage =
        maximum == 0 ? 0 : ((Number) row.get("total")).doubleValue() / maximum * 100;
    row.put("maximum", maximum);
    row.put("percentage", percentage);
    row.put(
        "result",
        complete
            ? (((Number) row.get("lowest")).doubleValue()
                    >= ((Number) row.get("pass_marks")).doubleValue()
                ? "Pass"
                : "Fail")
            : "Incomplete");
    row.put("grade", complete ? grade(percentage) : "—");
  }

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
