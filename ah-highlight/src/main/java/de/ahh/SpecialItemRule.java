package de.ahh;

public class SpecialItemRule {
	public String itemId;
	public String name;
	public String modelData;
	public double limit;

	public SpecialItemRule() {}

	public SpecialItemRule(String itemId, String name, String modelData, double limit) {
		this.itemId = itemId;
		this.name = name;
		this.modelData = modelData;
		this.limit = limit;
	}

	public String key() {
		return SpecialItems.key(itemId, name, modelData);
	}

	public String label() {
		return name == null || name.isBlank() ? itemId : name;
	}
}
