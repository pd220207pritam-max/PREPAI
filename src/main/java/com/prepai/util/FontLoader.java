package com.prepai.util;

import javafx.scene.text.Font;

import java.io.InputStream;
import java.util.logging.Level;
import java.util.logging.Logger;

public final class FontLoader {

    private static final Logger LOGGER = Logger.getLogger(FontLoader.class.getName());

    private static final String FONTS_DIR = "/fonts/";

    private static final String[] FONT_FILES = {
            "Newsreader-Regular.ttf",
            "Newsreader-Medium.ttf",
            "Newsreader-SemiBold.ttf",
            "Newsreader-Italic.ttf",
            "Geist-Regular.ttf",
            "Geist-Medium.ttf",
            "Geist-SemiBold.ttf",
            "JetBrainsMono-Regular.ttf",
            "JetBrainsMono-Medium.ttf"
    };

    private FontLoader() {
    }

    public static void loadFonts() {
        for (String file : FONT_FILES) {
            String path = FONTS_DIR + file;
            try (InputStream is = FontLoader.class.getResourceAsStream(path)) {
                if (is == null) {
                    LOGGER.log(Level.WARNING, "Font file not found on classpath: {0}", path);
                    continue;
                }
                Font loadedFont = Font.loadFont(is, 14.0);
                if (loadedFont != null) {
                    LOGGER.log(Level.INFO, "Loaded font: {0} -> Name: \"{1}\", Family: \"{2}\"",
                            new Object[] { file, loadedFont.getName(), loadedFont.getFamily() });
                } else {
                    LOGGER.log(Level.WARNING, "Failed to load font from resource: {0}", path);
                }
            } catch (Exception e) {
                LOGGER.log(Level.WARNING, "Exception loading font file: " + path, e);
            }
        }
    }
}
