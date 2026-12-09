package core;

public class Player implements PlayerApi {
    private int coins;

    public Player() { this.coins = 0; }
    public Player(int coins) { this.coins = Math.max(0, coins); }

    public int getCoins() { return coins; }
    public void setCoins(int coins) { this.coins = Math.max(0, coins); }

    @Override
    public void addCoins(int amount) {
        if (amount > 0) coins = (int) Math.min(Integer.MAX_VALUE, (long) coins + amount);
    }

    public boolean deductCoins(int amount) {
        if (amount <= 0) return false;
        if (coins < amount) return false;
        coins -= amount;
        return true;
    }

    public boolean spendCoins(int amount) { return deductCoins(amount); }
}
