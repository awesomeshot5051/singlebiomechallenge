package com.awesomeshot5051.singlebiome.Utilities.preset;

import com.awesomeshot5051.singlebiome.Utilities.data.*;
import com.awesomeshot5051.singlebiome.Utilities.events.*;
import com.awesomeshot5051.singlebiome.Utilities.server.Dimensions.*;

import java.util.*;

import static com.awesomeshot5051.singlebiome.Utilities.strings.PrettifyString.*;

/** The "challenge card": everything that is set up for a world, laid out as readable lines. */
public final class ChallengeSummary {

    public enum Kind {TITLE, HEADING, TEXT, ITEM, BLANK}

    public record Line(Kind kind, String text) {
    }

    private ChallengeSummary() {
    }

    public static List<Line> lines(ChallengePreset preset) {
        List<Line> lines = new ArrayList<>();
        lines.add(new Line(Kind.TITLE, "SINGLE BIOME CHALLENGE"));
        lines.add(new Line(Kind.BLANK, ""));

        lines.add(new Line(Kind.HEADING, "Biome"));
        lines.add(new Line(Kind.TEXT, preset.biome().isEmpty() ? "None (normal world generation)" : prettifyName(preset.biome())));
        if (!preset.biome().isEmpty() && preset.crossDimension()) {
            lines.add(new Line(Kind.TEXT, "Applied to every dimension"));
        }
        lines.add(new Line(Kind.BLANK, ""));

        lines.add(new Line(Kind.HEADING, "Spawn"));
        lines.add(new Line(Kind.TEXT, DimensionOption.displayFor(preset.startingDimension())));
        lines.add(new Line(Kind.BLANK, ""));

        lines.add(new Line(Kind.HEADING, "Locked"));
        if (preset.challenges().isEmpty()) {
            lines.add(new Line(Kind.TEXT, "Nothing"));
        } else {
            for (DimensionChallenge challenge : preset.challenges()) {
                lines.add(new Line(Kind.ITEM, DimensionOption.displayFor(challenge.dimensionId())));
            }
            lines.add(new Line(Kind.BLANK, ""));
            lines.add(new Line(Kind.HEADING, "Requirements"));
            boolean several = preset.challenges().size() > 1;
            for (DimensionChallenge challenge : preset.challenges()) {
                if (several) lines.add(new Line(Kind.TEXT, "To unlock " + DimensionOption.displayFor(challenge.dimensionId()) + ":"));
                for (String requirement : challenge.requirements()) {
                    lines.add(new Line(Kind.ITEM, ChallengeMessages.describe(requirement)));
                }
            }
        }
        lines.add(new Line(Kind.BLANK, ""));

        lines.add(new Line(Kind.HEADING, "Goals"));
        if (preset.goals().isEmpty()) {
            lines.add(new Line(Kind.TEXT, "None"));
        } else {
            for (ChallengeGoal goal : preset.goals()) lines.add(new Line(Kind.ITEM, goal.describe()));
        }
        return lines;
    }

    /** The card as plain text, ready to paste anywhere. */
    public static String toText(ChallengePreset preset) {
        StringBuilder text = new StringBuilder();
        for (Line line : lines(preset)) {
            switch (line.kind()) {
                case ITEM -> text.append("  - ").append(line.text());
                case TEXT -> text.append(line.text());
                case HEADING -> text.append(line.text()).append(':');
                default -> text.append(line.text());
            }
            text.append(System.lineSeparator());
        }
        return text.toString();
    }
}
