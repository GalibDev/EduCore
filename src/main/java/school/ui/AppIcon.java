package school.ui;

import java.awt.*;
import java.awt.image.BufferedImage;
import java.util.*;
import javax.imageio.ImageIO;
import javax.swing.*;

public final class AppIcon {
  private static final BufferedImage IMAGE = load();

  private static BufferedImage load() {
    try (var input = AppIcon.class.getResourceAsStream("/school/ui/educore.png")) {
      if (input == null) throw new IllegalStateException("EduCore icon resource missing");
      return ImageIO.read(input);
    } catch (java.io.IOException e) {
      throw new ExceptionInInitializerError(e);
    }
  }

  private AppIcon() {}

  public static Icon logo(int size) {
    return new ImageIcon(IMAGE.getScaledInstance(size, size, Image.SCALE_SMOOTH));
  }

  public static void install(Window window) {
    window.setIconImages(
        java.util.List.of(
            IMAGE.getScaledInstance(16, 16, Image.SCALE_SMOOTH),
            IMAGE.getScaledInstance(32, 32, Image.SCALE_SMOOTH),
            IMAGE.getScaledInstance(48, 48, Image.SCALE_SMOOTH),
            IMAGE));
  }
}
