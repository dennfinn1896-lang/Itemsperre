package de.ahh;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Liest Preise wie "25", "25k", "2,5M", "25.000.000", "1 Mrd". */
public final class PriceParser {
	private static final Pattern NUM = Pattern.compile("(\\d[\\d.,]*)\\s*((?:mrd|mio|k|m|b)(?![a-zäöü]))?");

	private PriceParser() {}

	/** Zahl in dem Text oder -1, wenn keine gefunden wurde. */
	public static double parse(String text) {
		if (text == null) return -1;
		Matcher m = NUM.matcher(text.toLowerCase());
		if (!m.find()) return -1;
		String n = m.group(1).replaceAll("[.,]+$", "");
		String suffix = m.group(2);
		if (n.isEmpty()) return -1;
		if (n.matches("\\d{1,3}([.,]\\d{3})+") && (suffix == null || n.split("[.,]").length > 2)) {
			n = n.replaceAll("[.,]", "");
		} else if (n.contains(".") && n.contains(",")) {
			if (n.lastIndexOf(',') > n.lastIndexOf('.')) n = n.replace(".", "").replace(',', '.');
			else n = n.replace(",", "");
		} else {
			n = n.replace(',', '.');
		}
		double v;
		try {
			v = Double.parseDouble(n);
		} catch (NumberFormatException e) {
			return -1;
		}
		if (suffix == null) return v;
		return switch (suffix) {
			case "k" -> v * 1e3;
			case "m", "mio" -> v * 1e6;
			default -> v * 1e9;
		};
	}

	/** Preis aus einer Beschreibungszeile (Zeile muss Preis, Price, Kosten, $ oder € enthalten). */
	public static double fromLine(String line) {
		String l = line.toLowerCase();
		for (String key : new String[] {"preis", "price", "kosten", "$", "€"}) {
			int i = l.indexOf(key);
			if (i < 0) continue;
			double v = parse(l.substring(i + key.length()));
			return v >= 0 ? v : parse(l);
		}
		return -1;
	}
}
