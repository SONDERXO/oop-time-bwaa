package core;
public interface PlayerApi {
    void addCoins(int amount);
    default int getCoins() { return 0; }
}
