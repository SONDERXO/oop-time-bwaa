package core;

import inventory.Inventory;

public final class Player implements PlayerApi {
    private int coins;
    private final Inventory inventory = new Inventory();

    @Override public synchronized int getCoins() { return coins; }
    public Inventory getInventory() { return inventory; }

    @Override public synchronized void addCoins(int amount) {
        if (amount <= 0) throw new IllegalArgumentException("Coin amount must be positive.");
        coins = Math.addExact(coins, amount);
    }

    public synchronized boolean deductCoins(int amount) {
        if (amount <= 0) throw new IllegalArgumentException("Coin amount must be positive.");
        if (coins < amount) return false;
        coins -= amount;
        return true;
    }
}
