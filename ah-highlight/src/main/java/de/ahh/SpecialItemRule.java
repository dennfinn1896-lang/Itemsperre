package de.ahh;

public class SpecialItemRule {
	public String itemId;
	public String name;
	public String modelData;
	public double limit;
	/** Fest eingebaut (aus ahhighlight-presets.json). */
	public boolean builtin;
	/** Custom-Model-Data ignorieren, Name locker vergleichen. */
	public boolean anyModel;
	/** Normalisierte Beschreibungszeilen des Originals (ohne Spielernamen/Seriennummern). Leer = Beschreibung wird nicht geprueft. */
	public java.util.List<String> lore;
	/** Gespeichertes Aussehen des Items (JSON), damit das Menue das echte Icon zeigt. */
	public String icon;

	public SpecialItemRule() {}

	public SpecialItemRule(String itemId, String name, String modelData, double limit) {
		this.itemId = itemId;
		this.name = name;
		this.modelData = modelData;
		this.limit = limit;
	}

	public String key() {
		return SpecialItems.key(itemId, name, anyModel ? "*" : modelData);
	}

	public String label() {
		return name == null || name.isBlank() ? itemId : name;
	}
}
