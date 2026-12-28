package cz.lukaskabc.minecraft.mod_loader.loading.simple_custom_early_loading.elements;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import cz.lukaskabc.minecraft.mod_loader.loading.simple_custom_early_loading.config.ElementPosition;
import cz.lukaskabc.minecraft.mod_loader.loading.simple_custom_early_loading.config.element_anchor.ElementAnchor;
import cz.lukaskabc.minecraft.mod_loader.loading.simple_custom_early_loading.reflection.CSB;
import cz.lukaskabc.minecraft.mod_loader.loading.simple_custom_early_loading.reflection.RefRenderElement;
import cz.lukaskabc.minecraft.mod_loader.loading.simple_custom_early_loading.reflection.RefSimpleFont;
import net.neoforged.fml.earlydisplay.ColourScheme;
import net.neoforged.fml.earlydisplay.RenderElement;
import net.neoforged.fml.earlydisplay.SimpleFont;
import net.neoforged.fml.loading.FMLPaths;

import java.io.IOException;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.Collections;
import java.util.function.Supplier;
import java.util.stream.Collectors;

public class Tips extends ProgressBar implements Supplier<RenderElement> {
    private static final Logger LOG = LogManager.getLogger();
    // `frameNumber` is incremented at an approximately fixed rate of 50 ms, i.e. 20 Hz.
    private static int FRAMES_PER_TIP = 20 * 8;
    private static int COLOR = 0xFF3DB0F2;

    private int lineSpacing;
    private ElementPosition position;

    private int firstFrameNumber = -1;
    private ArrayList<String> tips;
    private int currentTipIndex = -1;

    public Tips(SimpleFont font) {
        super(font);

        lineSpacing = (new RefSimpleFont(font)).lineSpacing();

        position = new ElementPosition();
        position.setSizeUnit(ElementPosition.Unit.PIXELS);
        position.setHeight(lineSpacing);
        position.setPositionAnchor(ElementAnchor.TOP_CENTER);
        position.setPositionUnit(ElementPosition.Unit.PERCENTAGE);
        position.setX(50);
        position.setY(65);

        tips = loadTips();
        Collections.shuffle(tips);
    }

    private static ArrayList<String> loadTips() {
        var tipsPath = FMLPaths.CONFIGDIR.get().resolve("tips.txt");
        try (var stream = Files.lines(tipsPath)) {
            return stream
                .filter((line) -> !line.isBlank() && !line.startsWith("#"))
                .collect(Collectors.toCollection(ArrayList::new));
        } catch (IOException e) {
            LOG.atWarn().log("Failed to read tips from {}", tipsPath, e);
            return new ArrayList<>();
        }
    }

    @Override
    public RenderElement get() {
        return RefRenderElement.constructor(this::render);
    }

    private void render(CSB csb, int frameNumber) {
        if (tips.isEmpty()) {
            return;
        }
        if (firstFrameNumber == -1) {
            firstFrameNumber = frameNumber;
        }
        if ((frameNumber - firstFrameNumber) % FRAMES_PER_TIP == 0) {
            currentTipIndex++;
            if (currentTipIndex == tips.size()) {
                Collections.shuffle(tips);
                currentTipIndex = 0;
            }
        }
        var currentTip = tips.get(currentTipIndex);
        var text = "Tip: " + currentTip;

        var ctx = csb.ctx();

        var lines = wordWrap(text, ctx.scaledWidth() / 2);
        int lineIndex = 0;
        for (var line : lines) {
            var width = font.stringWidth(line);
            position.setWidth(width);
            var coords = position.resolveBounds(width, lineSpacing, ctx.scaledWidth(), ctx.scaledHeight());
            renderText(text(coords[0], coords[3] + lineIndex * lineSpacing, line, COLOR), csb);
            lineIndex++;
        }
    }

    // Basic fair-ish word-wrapping
    private ArrayList<String> wordWrap(String text, int maxWidth) {
        var fullWidth = font.stringWidth(text);
        int nLines = 1;
        int averageLineWidth;
        while ((averageLineWidth = fullWidth / nLines) > maxWidth) {
            nLines++;
        }

        var lines = new ArrayList<String>();
        var currentLine = "";
        var currentLineWidth = 0;
        for (var word : text.split(" ")) {
            var appendedWord = (currentLineWidth == 0 ? "" : " ") + word;
            currentLine += appendedWord;
            currentLineWidth += font.stringWidth(appendedWord);
            if (currentLineWidth >= averageLineWidth) {
                lines.add(currentLine);
                currentLine = "";
                currentLineWidth = 0;
            }
        }
        if (currentLineWidth != 0) {
            lines.add(currentLine);
        }
        return lines;
    }
}
