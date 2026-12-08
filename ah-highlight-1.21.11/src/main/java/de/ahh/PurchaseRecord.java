package de.ahh;

public class PurchaseRecord {
	public String name;
	public int count;
	public double totalPrice;
	public double unitPrice;
	public long timestamp;

	public PurchaseRecord() {}

	public PurchaseRecord(String name, int count, double totalPrice, long timestamp) {
		this.name = name;
		this.count = count;
		this.totalPrice = totalPrice;
		this.unitPrice = count > 0 ? totalPrice / count : totalPrice;
		this.timestamp = timestamp;
	}

	public double displayedTotal() {
		return totalPrice > 0 ? totalPrice : unitPrice * Math.max(1, count);
	}
}
