package de.ahh;

public class PurchaseRecord {
	public String name;
	public int count;
	public double totalPrice;
	public double unitPrice;
	public long timestamp;
	public String seller;

	public PurchaseRecord() {}

	public PurchaseRecord(String name, int count, double totalPrice, long timestamp) {
		this.name = name;
		this.count = count;
		this.totalPrice = totalPrice;
		this.unitPrice = count > 0 ? totalPrice / count : totalPrice;
		this.timestamp = timestamp;
	}

	public PurchaseRecord withSeller(String s) {
		this.seller = s;
		return this;
	}

	public double displayedTotal() {
		return totalPrice > 0 ? totalPrice : unitPrice * Math.max(1, count);
	}
}
