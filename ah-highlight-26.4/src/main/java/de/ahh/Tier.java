package de.ahh;

import java.util.LinkedHashMap;
import java.util.Map;

/** Zusaetzliche Preisstufe fuer ein Item: Mindest-Verzauberungen -> eigener Hoechstpreis. */
public class Tier {
	public double limit;
	/** Verzauberungs-ID -> Mindeststufe. */
	public Map<String, Integer> enchants = new LinkedHashMap<>();

	public String label() {
		if (enchants == null || enchants.isEmpty()) return "ohne Verzauberung";
		StringBuilder sb = new StringBuilder();
		for (Map.Entry<String, Integer> e : enchants.entrySet()) {
			if (sb.length() > 0) sb.append(", ");
			String id = e.getKey();
			sb.append(id.substring(id.indexOf(':') + 1).replace('_', ' ')).append(' ').append(e.getValue());
		}
		return sb.toString();
	}
}
