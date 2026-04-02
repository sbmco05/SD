package server.Database;

public class ProductDailyAggregate { // informação agregada de um dado produto num dado dia
    private int quantity;
    private float volume;
    private float maxPrice;

    public ProductDailyAggregate(int quantity, float volume, float maxPrice) {
        this.quantity = quantity;
        this.volume = volume;
        this.maxPrice = maxPrice;
    }
    public int getQuantity() {
        return this.quantity;
    }
    
    public float getVolume() {
        return this.volume;
    }

    public float getMaxPrice() {
        return this.maxPrice;
    }
}

