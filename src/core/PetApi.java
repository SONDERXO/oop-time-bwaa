package core;
public interface PetApi {
    void restoreHappiness(int amount);
    void applyPenalty(int amount);
    int getHappiness();
}
