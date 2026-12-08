package ru.javaroot.plat.txt;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.TextReplacementConfig;
import net.kyori.adventure.text.format.TextDecoration;
import net.kyori.adventure.text.serializer.legacy.LegacyComponentSerializer;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public final class Hex {

    private static final LegacyComponentSerializer AMPERSAND = LegacyComponentSerializer.builder()
            .character('&')
            .hexCharacter('#')
            .hexColors()
            .useUnusualXRepeatedCharacterHexFormat()
            .build();
    private static final PlainTextComponentSerializer PLAIN = PlainTextComponentSerializer.plainText();
    private static final Pattern SHORT_HEX = Pattern.compile("(?<!&)&([0-9a-fA-F]{6})");
    private static final Pattern HASH_HEX = Pattern.compile("(?<!&)#([0-9a-fA-F]{6})");
    private static final Pattern PALETTE_TOKEN = Pattern.compile("%([a-zA-Z0-9_-]+)%");

    private final Map<String, String> palette;

    public Hex(Map<String, String> palette) {
        this.palette = palette == null ? Map.of() : Map.copyOf(palette);
    }

    public Component parse(String raw) {
        if (raw == null || raw.isEmpty()) {
            return Component.empty();
        }
        return AMPERSAND.deserialize(toLegacy(raw));
    }

    public Component parse(String tpl, Map<String, String> vars) {
        return parse(tpl, vars, Map.of());
    }

    public Component parse(String tpl, Map<String, String> vars, Map<String, String> literalVars) {
        Component comp = AMPERSAND.deserialize(applyVars(toLegacy(tpl), toLegacyVars(vars)));
        if (literalVars == null || literalVars.isEmpty()) {
            return comp;
        }
        for (Map.Entry<String, String> entry : literalVars.entrySet()) {
            String key = entry.getKey();
            String val = entry.getValue() == null ? "" : entry.getValue();
            comp = comp.replaceText(TextReplacementConfig.builder()
                    .matchLiteral(key)
                    .replacement(Component.text(val))
                    .build());
        }
        return comp;
    }

    private Map<String, String> toLegacyVars(Map<String, String> vars) {
        if (vars == null || vars.isEmpty()) {
            return Map.of();
        }
        Map<String, String> out = new java.util.HashMap<>(vars.size());
        for (Map.Entry<String, String> entry : vars.entrySet()) {
            out.put(entry.getKey(), toLegacy(entry.getValue()));
        }
        return out;
    }

    public Component parseItem(String tpl, Map<String, String> vars) {
        return parseItem(tpl, vars, Map.of());
    }

    public Component parseItem(String tpl, Map<String, String> vars, Map<String, String> literalVars) {
        return noItalic(parse(tpl, vars, literalVars));
    }

    public List<Component> parseLore(List<String> lines, Map<String, String> vars, Map<String, String> literalVars) {
        if (lines == null || lines.isEmpty()) {
            return List.of();
        }
        List<Component> out = new ArrayList<>(lines.size());
        for (String line : lines) {
            out.add(parseItem(line, vars, literalVars));
        }
        return out;
    }

    public String strip(String raw) {
        return PLAIN.serialize(parse(raw));
    }

    public static Component noItalic(Component comp) {
        return comp.decorationIfAbsent(TextDecoration.ITALIC, TextDecoration.State.FALSE);
    }

    public static String applyVars(String tpl, Map<String, String> vars) {
        if (tpl == null || tpl.isEmpty() || vars == null || vars.isEmpty()) {
            return tpl == null ? "" : tpl;
        }
        String res = tpl;
        for (Map.Entry<String, String> entry : vars.entrySet()) {
            String val = entry.getValue() == null ? "" : entry.getValue();
            res = res.replace(entry.getKey(), val);
        }
        return res;
    }

    public String toLegacy(String raw) {
        if (raw == null || raw.isEmpty()) {
            return "";
        }
        String text = replacePalette(raw);
        text = SHORT_HEX.matcher(text).replaceAll("&#$1");
        text = HASH_HEX.matcher(text).replaceAll("&#$1");
        return text;
    }

    private String replacePalette(String input) {
        if (palette.isEmpty()) {
            return input;
        }
        Matcher m = PALETTE_TOKEN.matcher(input);
        StringBuilder out = new StringBuilder(input.length());
        while (m.find()) {
            String val = palette.get(m.group(1));
            m.appendReplacement(out, Matcher.quoteReplacement(val != null ? val : m.group(0)));
        }
        m.appendTail(out);
        return out.toString();
    }
}
