package core;
public class PlaceholderPlayer implements PlayerApi {
    private int coins = 0;
    public int getCoins() { return coins; }
    @Override public void addCoins(int amount) { if (amount > 0) coins += amount; }
}
