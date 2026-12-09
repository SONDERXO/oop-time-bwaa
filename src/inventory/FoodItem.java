package inventory;

public class FoodItem extends Item {
    private final int happinessRestore;

    public FoodItem(String id, String name, String description, int price, String iconName, int happinessRestore) {
        super(id, name, description, price, ItemType.FOOD, iconName);
        this.happinessRestore = happinessRestore;
    }

    public int getHappinessRestore() { return happinessRestore; }
}
