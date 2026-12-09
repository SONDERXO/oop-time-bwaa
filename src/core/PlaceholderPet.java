package core;
public class PlaceholderPet implements PetApi {
    private int happiness = 100;
    @Override public void restoreHappiness(int amount) { if (amount > 0) happiness = Math.min(100, happiness + amount); }
    @Override public void applyPenalty(int amount) { if (amount > 0) happiness = Math.max(0, happiness - amount); }
    @Override public int getHappiness() { return happiness; }
    public void setHappiness(int value) { happiness = Math.max(0, Math.min(100, value)); }
}
