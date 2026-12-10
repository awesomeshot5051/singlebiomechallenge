package com.awesomeshot5051.singlebiome.Utilities.strings;

public class PrettifyString {
    public static String prettifyName(String id) {
        if (id == null || id.isEmpty()) return "";
        String name = id.contains(":") ? id.split(":", 2)[1] : id;
        name = name.replace('_', ' ');
        StringBuilder sb = new StringBuilder();
        for (String word : name.split(" ")) {
            if (!word.isEmpty()) {
                sb.append(Character.toUpperCase(word.charAt(0)))
                        .append(word.substring(1))
                        .append(" ");
            }
        }
        return sb.toString().trim();
    }
}
